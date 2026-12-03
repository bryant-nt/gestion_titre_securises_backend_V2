package bi.gov.titres.service;

import bi.gov.titres.dto.request.ChangerMotDePasseRequest;
import bi.gov.titres.dto.request.LoginRequest;
import bi.gov.titres.dto.response.AuthResponse;
import bi.gov.titres.dto.response.ProfilResponse;
import bi.gov.titres.entity.JournalConnexion;
import bi.gov.titres.entity.Permission;
import bi.gov.titres.entity.UserSession;
import bi.gov.titres.entity.Utilisateur;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.repository.JournalConnexionRepository;
import bi.gov.titres.repository.UserSessionRepository;
import bi.gov.titres.repository.UtilisateurRepository;
import bi.gov.titres.security.JwtService;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.HashUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import static bi.gov.titres.util.RequestUtils.ip;
import static bi.gov.titres.util.RequestUtils.userAgent;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String MSG_IDENTIFIANTS = "Nom d'utilisateur ou mot de passe incorrect";

    private final UtilisateurRepository utilisateurRepository;
    private final UserSessionRepository sessionRepository;
    private final JournalConnexionRepository journalRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ParametreService parametreService;
    private final AuditService auditService;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.jwt.refresh-token-hours}")
    private long refreshHours;

    /**
     * Connexion. Les échecs sont journalisés dans une transaction séparée
     * pour être conservés même quand une erreur est renvoyée.
     */
    public AuthResponse login(LoginRequest req, HttpServletRequest http) {
        String username = req.username().trim();
        Optional<Utilisateur> opt = utilisateurRepository.findByUsernameIgnoreCaseAndSupprimeFalse(username);
        if (opt.isEmpty()) {
            journaliserHorsTransaction(null, username, TypeEvenementConnexion.ECHEC, false, "Utilisateur inconnu", null, http);
            throw new BusinessException(MSG_IDENTIFIANTS, HttpStatus.UNAUTHORIZED);
        }
        Utilisateur u = opt.get();
        if (!u.isActif()) {
            journaliserHorsTransaction(u.getId(), username, TypeEvenementConnexion.ECHEC, false, "Compte désactivé", null, http);
            throw new BusinessException("Votre compte est désactivé. Contactez l'administrateur.", HttpStatus.UNAUTHORIZED);
        }
        if (u.estVerrouille()) {
            journaliserHorsTransaction(u.getId(), username, TypeEvenementConnexion.ECHEC, false, "Compte verrouillé", null, http);
            throw new BusinessException("Compte verrouillé suite à plusieurs échecs. Réessayez après "
                    + u.getVerrouilleJusqua().toLocalTime().withNano(0) + ".", HttpStatus.UNAUTHORIZED);
        }
        if (!passwordEncoder.matches(req.password(), u.getPasswordHash())) {
            enregistrerEchec(u.getId(), http);
            throw new BusinessException(MSG_IDENTIFIANTS, HttpStatus.UNAUTHORIZED);
        }
        return transactionTemplate.execute(status -> ouvrirSession(u.getId(), http));
    }

    private AuthResponse ouvrirSession(Long userId, HttpServletRequest http) {
        Utilisateur u = utilisateurRepository.findById(userId).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        u.setTentativesEchouees(0);
        u.setVerrouilleJusqua(null);
        u.setDerniereConnexion(now);

        String secret = HashUtils.aleatoire(32);
        UserSession s = new UserSession();
        s.setId(UUID.randomUUID().toString());
        s.setUtilisateur(u);
        s.setRefreshTokenHash(HashUtils.sha256(secret));
        s.setAdresseIp(ip(http));
        s.setUserAgent(userAgent(http));
        s.setCreeLe(now);
        s.setDerniereActivite(now);
        s.setExpireLe(now.plusHours(refreshHours));
        sessionRepository.save(s);

        journaliser(u.getId(), u.getUsername(), TypeEvenementConnexion.CONNEXION, true, "Connexion réussie", s.getId(), http);
        String access = jwtService.genererAccessToken(u.getId(), u.getUsername(), u.getRole().getCode(), s.getId());
        return new AuthResponse(access, s.getId() + "." + secret, jwtService.getAccessSeconds(), profil(u));
    }

    private void enregistrerEchec(Long userId, HttpServletRequest http) {
        transactionTemplate.executeWithoutResult(status -> {
            Utilisateur u = utilisateurRepository.findById(userId).orElseThrow();
            int max = parametreService.getInt("MAX_TENTATIVES_CONNEXION", 5);
            u.setTentativesEchouees(u.getTentativesEchouees() + 1);
            if (u.getTentativesEchouees() >= max) {
                int duree = parametreService.getInt("DUREE_VERROUILLAGE_MIN", 15);
                u.setVerrouilleJusqua(LocalDateTime.now().plusMinutes(duree));
                u.setTentativesEchouees(0);
                journaliser(u.getId(), u.getUsername(), TypeEvenementConnexion.VERROUILLAGE, false,
                        "Compte verrouillé " + duree + " min après " + max + " échecs", null, http);
            } else {
                journaliser(u.getId(), u.getUsername(), TypeEvenementConnexion.ECHEC, false,
                        "Mot de passe incorrect (" + u.getTentativesEchouees() + "/" + max + ")", null, http);
            }
        });
    }

    /** Renouvelle le jeton d'accès (rotation du refresh token). */
    @Transactional
    public AuthResponse rafraichir(String refreshToken, HttpServletRequest http) {
        String[] parts = refreshToken == null ? new String[0] : refreshToken.split("\\.", 2);
        if (parts.length != 2) throw new BusinessException("Jeton de renouvellement invalide", HttpStatus.UNAUTHORIZED);
        UserSession s = sessionRepository.findById(parts[0])
                .orElseThrow(() -> new BusinessException("Session inconnue", HttpStatus.UNAUTHORIZED));
        LocalDateTime now = LocalDateTime.now();
        int inactivite = parametreService.getInt("SESSION_INACTIVITE_MIN", 30);
        if (s.isRevoque() || s.getExpireLe().isBefore(now) || s.getDerniereActivite().plusMinutes(inactivite).isBefore(now)) {
            if (!s.isRevoque()) {
                s.revoquer("Expiration / inactivité");
                journaliser(s.getUtilisateur().getId(), s.getUtilisateur().getUsername(), TypeEvenementConnexion.EXPIRATION,
                        true, "Session expirée", s.getId(), http);
            }
            throw new BusinessException("SESSION_EXPIREE", HttpStatus.UNAUTHORIZED);
        }
        if (!HashUtils.sha256(parts[1]).equals(s.getRefreshTokenHash())) {
            // Réutilisation d'un ancien jeton : possible vol, on coupe la session
            s.revoquer("Réutilisation suspecte du jeton de renouvellement");
            journaliser(s.getUtilisateur().getId(), s.getUtilisateur().getUsername(), TypeEvenementConnexion.REVOCATION,
                    false, "Jeton de renouvellement réutilisé : session révoquée", s.getId(), http);
            throw new BusinessException("SESSION_REVOQUEE", HttpStatus.UNAUTHORIZED);
        }
        Utilisateur u = s.getUtilisateur();
        if (!u.isActif() || u.isSupprime()) throw new BusinessException("Compte désactivé", HttpStatus.UNAUTHORIZED);
        String secret = HashUtils.aleatoire(32);
        s.setRefreshTokenHash(HashUtils.sha256(secret));
        s.setDerniereActivite(now);
        String access = jwtService.genererAccessToken(u.getId(), u.getUsername(), u.getRole().getCode(), s.getId());
        return new AuthResponse(access, s.getId() + "." + secret, jwtService.getAccessSeconds(), profil(u));
    }

    @Transactional
    public void logout(HttpServletRequest http) {
        SecurityUtils.principal().ifPresent(p -> sessionRepository.findById(p.getSessionId()).ifPresent(s -> {
            s.revoquer("Déconnexion");
            journaliser(p.getId(), p.getUsername(), TypeEvenementConnexion.DECONNEXION, true, "Déconnexion", s.getId(), http);
        }));
    }

    @Transactional(readOnly = true)
    public ProfilResponse moi() {
        Long id = SecurityUtils.userId();
        return profil(utilisateurRepository.findById(id).orElseThrow());
    }

    @Transactional
    public void changerMotDePasse(ChangerMotDePasseRequest req) {
        Utilisateur u = utilisateurRepository.findById(SecurityUtils.userId()).orElseThrow();
        if (!passwordEncoder.matches(req.ancienMotDePasse(), u.getPasswordHash())) {
            throw new BusinessException("L'ancien mot de passe est incorrect");
        }
        if (!req.nouveauMotDePasse().equals(req.confirmation())) {
            throw new BusinessException("La confirmation ne correspond pas au nouveau mot de passe");
        }
        if (passwordEncoder.matches(req.nouveauMotDePasse(), u.getPasswordHash())) {
            throw new BusinessException("Le nouveau mot de passe doit être différent de l'ancien");
        }
        MotDePasseValidator.valider(req.nouveauMotDePasse());
        u.setPasswordHash(passwordEncoder.encode(req.nouveauMotDePasse()));
        u.setDoitChangerMdp(false);
        u.setMdpModifieLe(LocalDateTime.now());
        auditService.log(ActionAudit.CHANGEMENT_MOT_DE_PASSE, "UTILISATEUR", u.getId(), u.getUsername(),
                "Mot de passe changé par l'utilisateur");
    }

    public ProfilResponse profil(Utilisateur u) {
        return new ProfilResponse(u.getId(), u.getUsername(), u.getNom(), u.getPrenom(), u.getNomComplet(), u.getEmail(),
                u.getFonction(), u.getRole().getCode(), u.getRole().getLibelle(),
                u.getRole().getPermissions().stream().map(Permission::getCode).collect(Collectors.toSet()),
                u.isDoitChangerMdp(), u.getDerniereConnexion());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void journaliserHorsTransaction(Long uid, String username, TypeEvenementConnexion type, boolean succes,
                                           String motif, String sid, HttpServletRequest http) {
        journaliser(uid, username, type, succes, motif, sid, http);
    }

    private void journaliser(Long uid, String username, TypeEvenementConnexion type, boolean succes, String motif,
                             String sid, HttpServletRequest http) {
        JournalConnexion j = new JournalConnexion();
        j.setUtilisateurId(uid);
        j.setUsername(username.length() > 60 ? username.substring(0, 60) : username);
        j.setTypeEvenement(type);
        j.setSucces(succes);
        j.setMotif(motif);
        j.setSessionId(sid);
        j.setAdresseIp(ip(http));
        j.setUserAgent(userAgent(http));
        j.setDateEvenement(LocalDateTime.now());
        journalRepository.save(j);
    }
}
