package bi.gov.titres.service;

import bi.gov.titres.dto.request.TypeDocumentRequest;
import bi.gov.titres.dto.response.TypeDocumentResponse;
import bi.gov.titres.entity.TypeDocumentRef;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.DocumentScanneRepository;
import bi.gov.titres.repository.TypeDocumentRefRepository;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Types de documents scannés : la liste vient de la table type_document, plus du code. */
@Service
@RequiredArgsConstructor
public class TypeDocumentService {

    public static final String ENTITE = "TYPE_DOCUMENT";

    private final TypeDocumentRefRepository repository;
    private final DocumentScanneRepository documentRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<TypeDocumentResponse> lister() {
        Map<String, Long> nombres = new HashMap<>();
        for (Object[] o : documentRepository.compterParType()) nombres.put(String.valueOf(o[0]), (Long) o[1]);
        return repository.findAllByOrderByOrdreAscLibelleAsc().stream().map(t -> reponse(t, nombres.getOrDefault(t.getCode(), 0L))).toList();
    }

    /**
     * Contrôle le type choisi pour un scan : il doit exister et être actif.
     * @return le code tel qu'enregistré dans la table
     */
    @Transactional(readOnly = true)
    public String verifier(String code) {
        if (code == null || code.isBlank()) throw new BusinessException("Choisissez le type du document");
        TypeDocumentRef t = repository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BusinessException("Type de document inconnu : " + code));
        if (!t.isActif()) throw new BusinessException("Le type « " + t.getLibelle() + " » est désactivé");
        return t.getCode();
    }

    @Transactional
    public TypeDocumentResponse enregistrer(Long id, TypeDocumentRequest r) {
        String code = code(r.code());
        if (repository.existsByCodeIgnoreCaseAndIdNot(code, id == null ? -1L : id)) {
            throw new BusinessException("Le code « " + code + " » existe déjà", HttpStatus.CONFLICT);
        }
        TypeDocumentRef t = id == null ? new TypeDocumentRef() : charger(id);
        if (id != null && !t.getCode().equals(code)) {
            if (t.isSysteme()) throw new BusinessException("Le code d'un type système ne peut pas changer (seuls le libellé et l'icône sont modifiables)");
            if (documentRepository.countByTypeDocument(t.getCode()) > 0) {
                throw new BusinessException("Des documents utilisent déjà ce type : son code ne peut plus changer");
            }
        }
        if (id != null && t.isSysteme() && Boolean.FALSE.equals(r.actif())) {
            throw new BusinessException("Un type système ne peut pas être désactivé");
        }
        t.setCode(code);
        t.setLibelle(r.libelle().trim());
        t.setIcone(r.icone() == null || r.icone().isBlank() ? "bi-file-earmark" : r.icone().trim());
        t.setDescription(r.description() == null || r.description().isBlank() ? null : r.description().trim());
        t.setOrdre(r.ordre() == null ? 100 : r.ordre());
        t.setActif(r.actif() == null || r.actif());
        if (!"DUPLICATA_TITRE".equals(t.getCode())) t.setAjoutManuel(r.ajoutManuel() == null || r.ajoutManuel());
        repository.save(t);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, t.getId(), code,
                (id == null ? "Type de document créé : " : "Type de document modifié : ") + code + " – " + t.getLibelle());
        return reponse(t, documentRepository.countByTypeDocument(code));
    }

    @Transactional
    public void supprimer(Long id) {
        TypeDocumentRef t = charger(id);
        if (t.isSysteme()) throw new BusinessException("Ce type est utilisé par les règles du logiciel : il ne peut pas être supprimé", HttpStatus.CONFLICT);
        if (documentRepository.countByTypeDocument(t.getCode()) > 0) {
            throw new BusinessException("Des documents de ce type existent : désactivez-le plutôt", HttpStatus.CONFLICT);
        }
        repository.delete(t);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, t.getCode(), "Type de document supprimé : " + t.getCode());
    }

    private TypeDocumentRef charger(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Type de document", id));
    }

    /** « Certificat d'enregistrement » → « CERTIFICAT_D_ENREGISTREMENT » */
    static String code(String s) {
        String c = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (c.isEmpty()) throw new BusinessException("Code invalide");
        return c.length() > 40 ? c.substring(0, 40) : c;
    }

    private static TypeDocumentResponse reponse(TypeDocumentRef t, long nombre) {
        return new TypeDocumentResponse(t.getId(), t.getCode(), t.getLibelle(), t.getIcone(), t.getDescription(), t.getOrdre(), t.isActif(),
                t.isSysteme(), t.isAjoutManuel(), nombre);
    }
}
