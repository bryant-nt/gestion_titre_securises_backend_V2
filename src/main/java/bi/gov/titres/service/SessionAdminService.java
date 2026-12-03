package bi.gov.titres.service;

import bi.gov.titres.dto.response.JournalConnexionResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.SessionResponse;
import bi.gov.titres.entity.JournalConnexion;
import bi.gov.titres.entity.UserSession;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.JournalConnexionRepository;
import bi.gov.titres.repository.UserSessionRepository;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.RequestUtils;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sessions actives et journal des connexions. */
@Service
@RequiredArgsConstructor
public class SessionAdminService {

    private final UserSessionRepository sessionRepository;
    private final JournalConnexionRepository journalRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<SessionResponse> sessionsActives() {
        String courante = SecurityUtils.principal().map(p -> p.getSessionId()).orElse("");
        return sessionRepository.findActives(LocalDateTime.now()).stream()
                .map(s -> new SessionResponse(s.getId(), s.getUtilisateur().getId(), s.getUtilisateur().getUsername(),
                        s.getUtilisateur().getNomComplet(), s.getAdresseIp(), s.getUserAgent(), s.getCreeLe(),
                        s.getDerniereActivite(), s.getExpireLe(), s.getId().equals(courante)))
                .toList();
    }

    @Transactional
    public void revoquer(String sessionId) {
        UserSession s = sessionRepository.findById(sessionId).orElseThrow(() -> new ResourceNotFoundException("Session", sessionId));
        if (s.getId().equals(SecurityUtils.principal().map(p -> p.getSessionId()).orElse(""))) {
            throw new BusinessException("Utilisez « Déconnexion » pour fermer votre propre session");
        }
        s.revoquer("Révoquée par " + SecurityUtils.username());
        JournalConnexion j = new JournalConnexion();
        j.setUtilisateurId(s.getUtilisateur().getId());
        j.setUsername(s.getUtilisateur().getUsername());
        j.setTypeEvenement(TypeEvenementConnexion.REVOCATION);
        j.setSucces(true);
        j.setMotif("Session révoquée par l'administrateur " + SecurityUtils.username());
        j.setSessionId(s.getId());
        j.setAdresseIp(RequestUtils.ipCourante());
        journalRepository.save(j);
        auditService.log(ActionAudit.REVOCATION_SESSION, "SESSION", null, s.getUtilisateur().getUsername(),
                "Session de " + s.getUtilisateur().getNomComplet() + " révoquée");
    }

    @Transactional(readOnly = true)
    public PageResponse<JournalConnexionResponse> journal(String username, TypeEvenementConnexion type,
                                                           LocalDateTime debut, LocalDateTime fin, int page, int size) {
        return PageResponse.of(journalRepository.rechercher(username == null || username.isBlank() ? null : username.trim(),
                        type, debut, fin, PageRequest.of(page, Math.min(size, 500), Sort.by(Sort.Direction.DESC, "dateEvenement"))),
                j -> new JournalConnexionResponse(j.getId(), j.getUsername(), j.getTypeEvenement().name(), j.isSucces(),
                        j.getMotif(), j.getAdresseIp(), j.getUserAgent(), j.getDateEvenement()));
    }
}
