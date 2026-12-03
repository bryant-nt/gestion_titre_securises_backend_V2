package bi.gov.titres.service;

import bi.gov.titres.dto.response.CorbeilleResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.entity.Corbeille;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutCorbeille;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.CorbeilleRepository;
import bi.gov.titres.security.SecurityUtils;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Corbeille : conserve tout élément supprimé avec son motif, restaurable ou purgeable. */
@Service
@RequiredArgsConstructor
public class CorbeilleService {

    private final CorbeilleRepository repository;
    private final AuditService auditService;
    private final ObjectProvider<CorbeilleHandler> handlers;

    @Transactional
    public void envoyer(String entite, Long entiteId, String reference, String libelle, Object instantane, String motif) {
        Corbeille c = new Corbeille();
        c.setEntite(entite);
        c.setEntiteId(entiteId);
        c.setReference(reference);
        c.setLibelle(libelle != null && libelle.length() > 255 ? libelle.substring(0, 255) : libelle);
        c.setDonnees(AuditService.versJson(instantane));
        c.setMotif(motif);
        c.setSupprimePar(SecurityUtils.username());
        c.setSupprimeLe(LocalDateTime.now());
        repository.save(c);
        auditService.log(ActionAudit.SUPPRESSION, entite, entiteId, reference, "Envoyé à la corbeille. Motif : " + motif,
                instantane, null);
    }

    @Transactional(readOnly = true)
    public PageResponse<CorbeilleResponse> rechercher(StatutCorbeille statut, String entite, String q, int page, int size) {
        return PageResponse.of(repository.rechercher(statut, vide(entite), vide(q),
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "supprimeLe"))), this::toResponse);
    }

    @Transactional
    public void restaurer(Long id) {
        Corbeille c = enCorbeille(id);
        handler(c.getEntite()).restaurer(c.getEntiteId());
        c.setStatut(StatutCorbeille.RESTAURE);
        c.setTraitePar(SecurityUtils.username());
        c.setTraiteLe(LocalDateTime.now());
        auditService.log(ActionAudit.RESTAURATION, c.getEntite(), c.getEntiteId(), c.getReference(), "Restauré depuis la corbeille");
    }

    @Transactional
    public void purger(Long id) {
        Corbeille c = enCorbeille(id);
        handler(c.getEntite()).purger(c.getEntiteId());
        c.setStatut(StatutCorbeille.PURGE);
        c.setTraitePar(SecurityUtils.username());
        c.setTraiteLe(LocalDateTime.now());
        auditService.log(ActionAudit.SUPPRESSION_DEFINITIVE, c.getEntite(), c.getEntiteId(), c.getReference(),
                "Supprimé définitivement de la corbeille");
    }

    private Corbeille enCorbeille(Long id) {
        Corbeille c = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Élément de corbeille", id));
        if (c.getStatut() != StatutCorbeille.EN_CORBEILLE) {
            throw new BusinessException("Cet élément a déjà été traité (" + c.getStatut() + ")");
        }
        return c;
    }

    private CorbeilleHandler handler(String entite) {
        return handlers.orderedStream().filter(h -> h.entite().equals(entite)).findFirst()
                .orElseThrow(() -> new BusinessException("Type d'élément non géré : " + entite));
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private CorbeilleResponse toResponse(Corbeille c) {
        return new CorbeilleResponse(c.getId(), c.getEntite(), c.getEntiteId(), c.getReference(), c.getLibelle(),
                c.getDonnees(), c.getMotif(), c.getSupprimePar(), c.getSupprimeLe(), c.getStatut().name(),
                c.getTraitePar(), c.getTraiteLe());
    }
}
