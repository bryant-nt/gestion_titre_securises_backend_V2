package bi.gov.titres.service;

import bi.gov.titres.dto.request.ModeleTexteRequest;
import bi.gov.titres.dto.response.ModeleTexteResponse;
import bi.gov.titres.entity.ModeleTexte;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.ModeleTexteRepository;
import bi.gov.titres.security.SecurityUtils;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Textes fixes du titre : modifiables par l'admin, appliqués automatiquement à tous les titres. */
@Service
@RequiredArgsConstructor
public class ModeleTexteService implements CorbeilleHandler {

    /** Modèles indispensables à la génération : ils ne peuvent pas être supprimés. */
    public static final Set<String> SYSTEME = Set.of("RECTO_PROPRIETAIRE", "RECTO_PROPRIETAIRE_LIGNE", "ACTE_ATTESTATION",
            "ACTE_VENTE", "ACTE_LIBRE", "RECTO_IMMEUBLE", "RECTO_CADASTRE", "RECTO_PV", "RECTO_CROQUIS",
            "RECTO_CHARGES", "VERSO_TITRE", "VERSO_ANNOTATION");

    private final ModeleTexteRepository repository;
    private final AuditService auditService;
    private final CorbeilleService corbeilleService;

    @Transactional(readOnly = true)
    public List<ModeleTexteResponse> lister() {
        return repository.findBySupprimeFalseOrderByCategorieAscIdAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ModeleTexteResponse> actesOrigine() {
        return repository.findByCategorieAndSupprimeFalseAndActifTrueOrderByIdAsc("ACTE_ORIGINE").stream().map(this::toResponse).toList();
    }

    /** Contenu actif d'un modèle (utilisé lors de la génération du titre). */
    @Transactional(readOnly = true)
    public String contenu(String code) {
        return repository.findByCodeAndSupprimeFalse(code).filter(ModeleTexte::isActif).map(ModeleTexte::getContenu)
                .orElseThrow(() -> new BusinessException("Modèle de texte « " + code + " » introuvable ou inactif"));
    }

    /** Contenu du modèle, ou le texte par défaut si le modèle n'existe pas encore en base. */
    public String contenuOu(String code, String defaut) {
        return repository.findByCodeAndSupprimeFalse(code).filter(ModeleTexte::isActif).map(ModeleTexte::getContenu).orElse(defaut);
    }

    @Transactional
    public ModeleTexteResponse creer(ModeleTexteRequest req) {
        if (repository.existsByCode(req.code())) throw new BusinessException("Ce code de modèle existe déjà");
        ModeleTexte m = new ModeleTexte();
        m.setCode(req.code());
        appliquer(m, req);
        repository.save(m);
        auditService.log(ActionAudit.CREATION, "MODELE_TEXTE", m.getId(), m.getCode(), "Création du modèle " + m.getLibelle(),
                null, m.getContenu());
        return toResponse(m);
    }

    @Transactional
    public ModeleTexteResponse modifier(Long id, ModeleTexteRequest req) {
        ModeleTexte m = charger(id);
        if (!m.getCode().equals(req.code())) throw new BusinessException("Le code d'un modèle ne peut pas être modifié");
        if (SYSTEME.contains(m.getCode()) && Boolean.FALSE.equals(req.actif())) {
            throw new BusinessException("Ce modèle est indispensable et ne peut pas être désactivé");
        }
        String avant = m.getContenu();
        appliquer(m, req);
        if (!avant.equals(m.getContenu())) m.setVersionModele(m.getVersionModele() + 1);
        auditService.log(ActionAudit.MODIFICATION, "MODELE_TEXTE", m.getId(), m.getCode(),
                "Modification du modèle « " + m.getLibelle() + " » (version " + m.getVersionModele() + ")", avant, m.getContenu());
        return toResponse(m);
    }

    @Transactional
    public void supprimer(Long id, String motif) {
        ModeleTexte m = charger(id);
        if (SYSTEME.contains(m.getCode())) throw new BusinessException("Ce modèle est indispensable à la génération du titre");
        m.marquerSupprime(SecurityUtils.username(), motif);
        corbeilleService.envoyer(entite(), id, m.getCode(), "Modèle " + m.getLibelle(), toResponse(m), motif);
    }

    @Override
    public String entite() {
        return "MODELE_TEXTE";
    }

    @Override
    @Transactional
    public void restaurer(Long id) {
        repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Modèle", id)).restaurer();
    }

    @Override
    @Transactional
    public void purger(Long id) {
        repository.deleteById(id);
    }

    private void appliquer(ModeleTexte m, ModeleTexteRequest req) {
        m.setLibelle(req.libelle());
        m.setCategorie(req.categorie());
        m.setContenu(req.contenu().trim());
        m.setDescription(req.description());
        m.setActif(req.actif() == null || req.actif());
    }

    private ModeleTexte charger(Long id) {
        ModeleTexte m = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Modèle", id));
        if (m.isSupprime()) throw new ResourceNotFoundException("Modèle", id);
        return m;
    }

    private ModeleTexteResponse toResponse(ModeleTexte m) {
        return new ModeleTexteResponse(m.getId(), m.getCode(), m.getLibelle(), m.getCategorie(), m.getContenu(),
                m.getDescription(), m.isActif(), m.getVersionModele(), m.getModifieLe(), m.getModifiePar(),
                SYSTEME.contains(m.getCode()));
    }
}
