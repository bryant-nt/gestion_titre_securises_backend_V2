package bi.gov.titres.service;

import bi.gov.titres.dto.response.NotificationResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.entity.Notification;
import bi.gov.titres.entity.Utilisateur;
import bi.gov.titres.entity.enums.TypeNotification;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.NotificationRepository;
import bi.gov.titres.repository.UtilisateurRepository;
import bi.gov.titres.security.SecurityUtils;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final UtilisateurRepository utilisateurRepository;

    /** Notifie tous les utilisateurs actifs ayant la permission (sauf l'auteur de l'action). */
    @Transactional
    public void notifierPermission(String permission, String titre, String message, TypeNotification type, String lien) {
        Long auteur = SecurityUtils.userId();
        utilisateurRepository.findActifsAvecPermission(permission).stream()
                .filter(u -> !Objects.equals(u.getId(), auteur))
                .forEach(u -> creer(u, titre, message, type, lien));
    }

    @Transactional
    public void notifierUtilisateur(String username, String titre, String message, TypeNotification type, String lien) {
        if (username == null) return;
        utilisateurRepository.findByUsernameIgnoreCaseAndSupprimeFalse(username)
                .ifPresent(u -> creer(u, titre, message, type, lien));
    }

    private void creer(Utilisateur u, String titre, String message, TypeNotification type, String lien) {
        Notification n = new Notification();
        n.setDestinataire(u);
        n.setTitre(titre);
        n.setMessage(message);
        n.setType(type);
        n.setLien(lien);
        n.setCreeLe(LocalDateTime.now());
        repository.save(n);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> mesNotifications(int page, int size) {
        return PageResponse.of(repository.findByDestinataireIdOrderByCreeLeDesc(SecurityUtils.userId(),
                PageRequest.of(page, Math.min(size, 100))), this::toResponse);
    }

    @Transactional(readOnly = true)
    public long nonLues() {
        return repository.countByDestinataireIdAndLuFalse(SecurityUtils.userId());
    }

    @Transactional
    public void marquerLue(Long id) {
        Notification n = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        if (!n.getDestinataire().getId().equals(SecurityUtils.userId())) {
            throw new ResourceNotFoundException("Notification", id);
        }
        n.setLu(true);
        n.setLuLe(LocalDateTime.now());
    }

    @Transactional
    public void toutMarquerLu() {
        repository.marquerToutesLues(SecurityUtils.userId(), LocalDateTime.now());
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getTitre(), n.getMessage(), n.getType().name(), n.getLien(),
                n.isLu(), n.getCreeLe());
    }
}
