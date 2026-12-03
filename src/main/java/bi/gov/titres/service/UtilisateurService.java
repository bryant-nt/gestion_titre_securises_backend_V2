package bi.gov.titres.service;

import bi.gov.titres.common.dto.PageResponse;
import bi.gov.titres.dto.utilisateur.UtilisateurRequest;
import bi.gov.titres.dto.utilisateur.UtilisateurResponse;
import bi.gov.titres.entity.Role;
import bi.gov.titres.entity.Utilisateur;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.RoleRepository;
import bi.gov.titres.repository.UserSessionRepository;
import bi.gov.titres.repository.UtilisateurRepository;
import bi.gov.titres.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UtilisateurService implements CorbeilleHandler {

    private final UtilisateurRepository repository;
    private final RoleRepository roleRepository;
    private final UserSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final CorbeilleService corbeilleService;

    @Transactional(readOnly = true)
    public PageResponse<UtilisateurResponse> rechercher(String q, Long roleId, int page, int size) {
        return PageResponse.of(repository.rechercher(vide(q), roleId,
                PageRequest.of(page, Math.min(size, 100), Sort.by("nom", "prenom"))), this::toResponse);
    }

    @Transactional(readOnly = true)
    public UtilisateurResponse obtenir(Long id) {
        return toResponse(charger(id));
    }

    @Transactional
    public UtilisateurResponse creer(UtilisateurRequest req) {
        if (repository.existsByUsernameIgnoreCase(req.username())) throw new BusinessException("Ce nom d'utilisateur existe déjà");
        if (req.email() != null && !req.email().isBlank() && repository.existsByEmailIgnoreCase(req.email())) {
            throw new BusinessException("Cet email est déjà utilisé");
        }
        MotDePasseValidator.valider(req.motDePasse());
        Utilisateur u = new Utilisateur();
        appliquer(u, req);
        u.setUsername(req.username().trim());
        u.setPasswordHash(passwordEncoder.encode(req.motDePasse()));
        u.setDoitChangerMdp(true);
        repository.save(u);
        auditService.log(ActionAudit.CREATION, "UTILISATEUR", u.getId(), u.getUsername(),
                "Création de l'utilisateur " + u.getNomComplet() + " (" + u.getRole().getLibelle() + ")", null, instantane(u));
        return toResponse(u);
    }

    @Transactional
    public UtilisateurResponse modifier(Long id, UtilisateurRequest req) {
        Utilisateur u = charger(id);
        if (req.email() != null && !req.email().isBlank() && repository.existsByEmailIgnoreCaseAndIdNot(req.email(), id)) {
            throw new BusinessException("Cet email est déjà utilisé");
        }
        if (Objects.equals(id, SecurityUtils.userId()) && !u.getRole().getId().equals(req.roleId())) {
            throw new BusinessException("Vous ne pouvez pas modifier votre propre rôle");
        }
        Map<String, Object> avant = instantane(u);
        appliquer(u, req);
        auditService.log(ActionAudit.MODIFICATION, "UTILISATEUR", u.getId(), u.getUsername(),
                "Modification de l'utilisateur " + u.getNomComplet(), avant, instantane(u));
        return toResponse(u);
    }

    @Transactional
    public UtilisateurResponse changerStatut(Long id, boolean actif) {
        Utilisateur u = charger(id);
        if (Objects.equals(id, SecurityUtils.userId())) throw new BusinessException("Vous ne pouvez pas désactiver votre propre compte");
        u.setActif(actif);
        if (!actif) {
            sessionRepository.findActivesByUtilisateur(id).forEach(s -> s.revoquer("Compte désactivé"));
        } else {
            u.setVerrouilleJusqua(null);
            u.setTentativesEchouees(0);
        }
        auditService.log(actif ? ActionAudit.ACTIVATION : ActionAudit.DESACTIVATION, "UTILISATEUR", id, u.getUsername(),
                (actif ? "Activation" : "Désactivation") + " du compte " + u.getNomComplet());
        return toResponse(u);
    }

    @Transactional
    public void reinitialiserMotDePasse(Long id, String nouveau) {
        Utilisateur u = charger(id);
        MotDePasseValidator.valider(nouveau);
        u.setPasswordHash(passwordEncoder.encode(nouveau));
        u.setDoitChangerMdp(true);
        u.setVerrouilleJusqua(null);
        u.setTentativesEchouees(0);
        sessionRepository.findActivesByUtilisateur(id).forEach(s -> s.revoquer("Mot de passe réinitialisé"));
        auditService.log(ActionAudit.REINITIALISATION_MOT_DE_PASSE, "UTILISATEUR", id, u.getUsername(),
                "Mot de passe réinitialisé par l'administrateur");
    }

    @Transactional
    public void supprimer(Long id, String motif) {
        Utilisateur u = charger(id);
        if (Objects.equals(id, SecurityUtils.userId())) throw new BusinessException("Vous ne pouvez pas supprimer votre propre compte");
        if ("admin".equals(u.getUsername())) throw new BusinessException("Le compte administrateur principal ne peut pas être supprimé");
        u.marquerSupprime(SecurityUtils.username(), motif);
        u.setActif(false);
        sessionRepository.findActivesByUtilisateur(id).forEach(s -> s.revoquer("Compte supprimé"));
        corbeilleService.envoyer(entite(), id, u.getUsername(), "Utilisateur " + u.getNomComplet(), instantane(u), motif);
    }

    // ---- Corbeille
    @Override
    public String entite() {
        return "UTILISATEUR";
    }

    @Override
    @Transactional
    public void restaurer(Long id) {
        Utilisateur u = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
        u.restaurer();
        u.setActif(true);
    }

    @Override
    @Transactional
    public void purger(Long id) {
        Utilisateur u = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
        sessionRepository.deleteAll(sessionRepository.findAll().stream()
                .filter(s -> s.getUtilisateur().getId().equals(id)).toList());
        repository.delete(u);
    }

    // ---- Interne
    private void appliquer(Utilisateur u, UtilisateurRequest req) {
        Role role = roleRepository.findById(req.roleId()).orElseThrow(() -> new ResourceNotFoundException("Rôle", req.roleId()));
        if ("SUPER_ADMIN".equals(role.getCode()) && !"SUPER_ADMIN".equals(SecurityUtils.principal().map(p -> p.getRole()).orElse(""))) {
            throw new BusinessException("Seul un super administrateur peut attribuer ce rôle");
        }
        u.setMatricule(req.matricule());
        u.setNom(req.nom().trim().toUpperCase());
        u.setPrenom(req.prenom().trim());
        u.setEmail(req.email() == null || req.email().isBlank() ? null : req.email().trim());
        u.setTelephone(req.telephone());
        u.setFonction(req.fonction());
        u.setRole(role);
        if (req.actif() != null) u.setActif(req.actif());
    }

    private Utilisateur charger(Long id) {
        Utilisateur u = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
        if (u.isSupprime()) throw new ResourceNotFoundException("Utilisateur", id);
        return u;
    }

    private Map<String, Object> instantane(Utilisateur u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("matricule", u.getMatricule());
        m.put("nom", u.getNom());
        m.put("prenom", u.getPrenom());
        m.put("username", u.getUsername());
        m.put("email", u.getEmail());
        m.put("telephone", u.getTelephone());
        m.put("fonction", u.getFonction());
        m.put("role", u.getRole().getCode());
        m.put("actif", u.isActif());
        return m;
    }

    public UtilisateurResponse toResponse(Utilisateur u) {
        return new UtilisateurResponse(u.getId(), u.getMatricule(), u.getNom(), u.getPrenom(), u.getNomComplet(),
                u.getUsername(), u.getEmail(), u.getTelephone(), u.getFonction(), u.getRole().getId(),
                u.getRole().getCode(), u.getRole().getLibelle(), u.isActif(), u.estVerrouille(), u.isDoitChangerMdp(),
                u.getDerniereConnexion(), u.getCreeLe(), u.getCreePar());
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
