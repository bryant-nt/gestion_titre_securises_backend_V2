package bi.gov.titres.service;

import bi.gov.titres.dto.response.JournalAuditResponse;
import bi.gov.titres.entity.JournalAudit;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.repository.JournalAuditRepository;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.RequestUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Journal d'audit : qui a créé, modifié, supprimé, imprimé... et quand. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final JournalAuditRepository repository;

    @Transactional(propagation = Propagation.REQUIRED)
    public void log(ActionAudit action, String entite, Long entiteId, String reference, String description,
                    Object anciennes, Object nouvelles) {
        JournalAudit a = new JournalAudit();
        a.setUtilisateurId(SecurityUtils.userId());
        a.setUsername(SecurityUtils.username());
        a.setAction(action);
        a.setEntite(entite);
        a.setEntiteId(entiteId);
        a.setReference(tronquer(reference, 120));
        a.setDescription(tronquer(description, 1000));
        a.setAnciennesValeurs(versJson(anciennes));
        a.setNouvellesValeurs(versJson(nouvelles));
        a.setAdresseIp(RequestUtils.ipCourante());
        a.setDateAction(LocalDateTime.now());
        repository.save(a);
    }

    public void log(ActionAudit action, String entite, Long entiteId, String reference, String description) {
        log(action, entite, entiteId, reference, description, null, null);
    }

    @Transactional(readOnly = true)
    public List<JournalAuditResponse> historique(String entite, Long entiteId) {
        return repository.findByEntiteAndEntiteIdOrderByDateActionDesc(entite, entiteId).stream()
                .map(AuditService::toResponse).toList();
    }

    public static JournalAuditResponse toResponse(JournalAudit a) {
        return new JournalAuditResponse(a.getId(), a.getUsername(), a.getAction().name(), a.getEntite(),
                a.getEntiteId(), a.getReference(), a.getDescription(), a.getAnciennesValeurs(),
                a.getNouvellesValeurs(), a.getAdresseIp(), a.getDateAction());
    }

    public static String versJson(Object o) {
        if (o == null) return null;
        if (o instanceof String s) return s;
        try {
            return JSON.writeValueAsString(o);
        } catch (Exception e) {
            log.warn("Sérialisation audit impossible : {}", e.getMessage());
            return String.valueOf(o);
        }
    }

    private static String tronquer(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
