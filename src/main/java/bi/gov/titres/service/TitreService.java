package bi.gov.titres.service;

import bi.gov.titres.croquis.CroquisResultat;
import bi.gov.titres.dto.request.TitreRequest;
import bi.gov.titres.dto.response.CroquisApercuResponse;
import bi.gov.titres.dto.response.HistoriqueResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.TextesApercuResponse;
import bi.gov.titres.dto.response.TitreListItem;
import bi.gov.titres.dto.response.TitreResponse;
import bi.gov.titres.entity.Commune;
import bi.gov.titres.entity.DocumentScanne;
import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.NatureTitre;
import bi.gov.titres.entity.enums.StatutDemande;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.entity.enums.TypeNotification;
import bi.gov.titres.entity.enums.TypeTitre;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.mapper.TitreMapper;
import bi.gov.titres.repository.CommuneRepository;
import bi.gov.titres.repository.DemandeReimpressionRepository;
import bi.gov.titres.repository.DocumentScanneRepository;
import bi.gov.titres.repository.ImpressionRepository;
import bi.gov.titres.repository.TitreFoncierRepository;
import bi.gov.titres.security.SecurityUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Indexation des titres et circuit de validation : Brouillon → Soumis → Vérifié → Validé → Imprimé. */
@Service
public class TitreService implements CorbeilleHandler {

    public static final String ENTITE = "TITRE";

    private final TitreFoncierRepository repository;
    private final CommuneRepository communeRepository;
    private final DemandeReimpressionRepository demandeRepository;
    private final ImpressionRepository impressionRepository;
    private final DocumentScanneRepository documentRepository;
    private final TitreMapper mapper;
    private final CroquisService croquisService;
    private final TexteTitreService texteService;
    private final ParametreService parametreService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final CorbeilleService corbeilleService;
    private final DocumentService documentService;
    /** Module Archives (ObjectProvider : évite une dépendance circulaire). */
    private final ObjectProvider<ArchiveService> archiveService;
    private final LivreFoncierService livreFoncierService;

    public TitreService(TitreFoncierRepository repository, CommuneRepository communeRepository,
                        DemandeReimpressionRepository demandeRepository, ImpressionRepository impressionRepository,
                        DocumentScanneRepository documentRepository, TitreMapper mapper, CroquisService croquisService,
                        TexteTitreService texteService, ParametreService parametreService, AuditService auditService,
                        NotificationService notificationService, CorbeilleService corbeilleService,
                        @Lazy DocumentService documentService, ObjectProvider<ArchiveService> archiveService,
                        LivreFoncierService livreFoncierService) {
        this.repository = repository;
        this.communeRepository = communeRepository;
        this.demandeRepository = demandeRepository;
        this.impressionRepository = impressionRepository;
        this.documentRepository = documentRepository;
        this.mapper = mapper;
        this.croquisService = croquisService;
        this.texteService = texteService;
        this.parametreService = parametreService;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.corbeilleService = corbeilleService;
        this.documentService = documentService;
        this.archiveService = archiveService;
        this.livreFoncierService = livreFoncierService;
    }

    // =====================================================================
    //  Consultation
    // =====================================================================
    @Transactional(readOnly = true)
    public PageResponse<TitreListItem> rechercher(String q, StatutTitre statut, Long communeId, boolean mesTitres,
                                                  NatureTitre nature, int page, int size) {
        String creePar = mesTitres ? SecurityUtils.username() : null;
        return PageResponse.of(repository.rechercher(vide(q), statut, communeId, creePar, nature,
                PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "creeLe"))), mapper::toListItem);
    }

    @Transactional(readOnly = true)
    public TitreResponse obtenir(Long id) {
        TitreFoncier t = charger(id);
        return mapper.toResponse(t, actions(t));
    }

    @Transactional(readOnly = true)
    public CroquisApercuResponse croquis(Long id) {
        return croquisService.apercu(charger(id));
    }

    @Transactional(readOnly = true)
    public TextesApercuResponse textes(Long id) {
        return texteService.apercu(charger(id));
    }

    @Transactional(readOnly = true)
    public HistoriqueResponse historique(Long id) {
        TitreFoncier t = charger(id);
        return new HistoriqueResponse(auditService.historique(ENTITE, t.getId()),
                impressionRepository.findByTitreIdOrderByImprimeLeDesc(id).stream().map(ImpressionService::toResponse).toList(),
                demandeRepository.findByTitreIdOrderByDateDemandeDesc(id).stream().map(ImpressionService::toResponse).toList());
    }

    // =====================================================================
    //  Indexation
    // =====================================================================
    @Transactional
    public TitreResponse creer(TitreRequest req) {
        controlerUnicite(req, -1L);
        TitreFoncier t = new TitreFoncier();
        mapper.appliquer(t, req, commune(req.communeId()), parametreService.get("CONSERVATEUR_NOM", ""));
        t.setNumeroDossier(nouveauNumero());
        t.setStatut(StatutTitre.BROUILLON);
        recalculerSuperficie(t);
        repository.save(t);
        if (t.getNature() == NatureTitre.PREMIERE_DELIVRANCE) {
            livreFoncierService.consommer(t.getVolume(), t.getFolio());   // le folio proposé avance au suivant
        }
        auditService.log(ActionAudit.CREATION, ENTITE, t.getId(), t.getNumeroDossier(),
                "Indexation du titre " + t.getNumeroDossier() + " (Vol. " + t.getVolume() + " folio " + t.getFolio() + ")",
                null, mapper.instantane(t));
        return mapper.toResponse(t, actions(t));
    }

    @Transactional
    public TitreResponse modifier(Long id, TitreRequest req) {
        TitreFoncier t = charger(id);
        if (!actions(t).modifier()) {
            throw new BusinessException("Ce titre ne peut plus être modifié (statut : " + t.getStatut().getLibelle() + ")", HttpStatus.CONFLICT);
        }
        if (req.version() != null && !Objects.equals(req.version(), t.getVersion())) {
            throw new BusinessException("Ce titre a été modifié par un autre utilisateur entre-temps. Rechargez la page.", HttpStatus.CONFLICT);
        }
        controlerUnicite(req, id);
        Map<String, Object> avant = mapper.instantane(t);
        mapper.appliquer(t, req, commune(req.communeId()), parametreService.get("CONSERVATEUR_NOM", ""));
        recalculerSuperficie(t);
        repository.flush();
        auditService.log(ActionAudit.MODIFICATION, ENTITE, t.getId(), t.getNumeroDossier(),
                "Modification du titre " + t.getNumeroDossier(), avant, mapper.instantane(t));
        archiveService.getObject().synchroniser(t);   // intitulé du dossier d'archive à jour
        return mapper.toResponse(t, actions(t));
    }

    @Transactional
    public void supprimer(Long id, String motif) {
        TitreFoncier t = charger(id);
        if (t.getStatut() == StatutTitre.IMPRIME) {
            throw new BusinessException("Un titre déjà imprimé ne peut pas être supprimé", HttpStatus.CONFLICT);
        }
        t.marquerSupprime(SecurityUtils.username(), motif);
        corbeilleService.envoyer(ENTITE, t.getId(), t.getNumeroDossier(),
                "Titre " + t.getNumeroDossier() + " – " + t.getProprietairePrincipal(), mapper.instantane(t), motif);
    }

    // =====================================================================
    //  Circuit de validation
    // =====================================================================
    @Transactional
    public TitreResponse soumettre(Long id) {
        TitreFoncier t = charger(id);
        if (!actions(t).soumettre()) throw transitionImpossible(t, "soumettre");
        controlerCompletude(t);
        t.setStatut(StatutTitre.SOUMIS);
        t.setSoumisPar(SecurityUtils.username());
        t.setSoumisLe(LocalDateTime.now());
        t.setMotifRejet(null);
        auditService.log(ActionAudit.SOUMISSION, ENTITE, id, t.getNumeroDossier(), "Titre soumis à la vérification");
        notificationService.notifierPermission("TITRE_VERIFY", "Titre à vérifier",
                "Le titre " + t.getNumeroDossier() + " (" + t.getProprietairePrincipal() + ") attend votre vérification.",
                TypeNotification.ACTION, "/titres/" + id);
        return mapper.toResponse(t, actions(t));
    }

    @Transactional
    public TitreResponse verifier(Long id) {
        TitreFoncier t = charger(id);
        if (!actions(t).verifier()) throw transitionImpossible(t, "vérifier");
        controlerCompletude(t);
        t.setStatut(StatutTitre.VERIFIE);
        t.setVerifiePar(SecurityUtils.username());
        t.setVerifieLe(LocalDateTime.now());
        auditService.log(ActionAudit.VERIFICATION, ENTITE, id, t.getNumeroDossier(), "Titre vérifié");
        notificationService.notifierPermission("TITRE_VALIDATE", "Titre à valider",
                "Le titre " + t.getNumeroDossier() + " a été vérifié et attend la validation du Conservateur.",
                TypeNotification.ACTION, "/titres/" + id);
        notificationService.notifierUtilisateur(t.getCreePar(), "Titre vérifié",
                "Votre titre " + t.getNumeroDossier() + " a été vérifié.", TypeNotification.SUCCES, "/titres/" + id);
        return mapper.toResponse(t, actions(t));
    }

    @Transactional
    public TitreResponse valider(Long id) {
        TitreFoncier t = charger(id);
        if (!actions(t).valider()) throw transitionImpossible(t, "valider");
        controlerCompletude(t);
        t.setStatut(StatutTitre.VALIDE);
        t.setValidePar(SecurityUtils.username());
        t.setValideLe(LocalDateTime.now());
        auditService.log(ActionAudit.VALIDATION, ENTITE, id, t.getNumeroDossier(), "Titre validé, prêt à imprimer");
        // Indexation terminée et validée : le dossier est créé dans l'archive avec tous ses documents scannés
        archiveService.getObject().versementAutomatique(t, "validation du titre");
        notificationService.notifierPermission("TITRE_PRINT", "Titre prêt à imprimer",
                "Le titre " + t.getNumeroDossier() + " est validé et prêt pour l'impression.", TypeNotification.ACTION, "/titres/" + id);
        notificationService.notifierUtilisateur(t.getCreePar(), "Titre validé",
                "Votre titre " + t.getNumeroDossier() + " a été validé par le Conservateur.", TypeNotification.SUCCES, "/titres/" + id);
        return mapper.toResponse(t, actions(t));
    }

    @Transactional
    public TitreResponse rejeter(Long id, String motif) {
        TitreFoncier t = charger(id);
        if (!actions(t).rejeter()) throw transitionImpossible(t, "rejeter");
        StatutTitre avant = t.getStatut();
        t.setStatut(StatutTitre.REJETE);
        t.setMotifRejet(motif);
        auditService.log(ActionAudit.REJET, ENTITE, id, t.getNumeroDossier(),
                "Titre rejeté (était : " + avant.getLibelle() + "). Motif : " + motif);
        notificationService.notifierUtilisateur(t.getCreePar(), "Titre rejeté",
                "Votre titre " + t.getNumeroDossier() + " a été rejeté. Motif : " + motif, TypeNotification.ALERTE, "/titres/" + id);
        return mapper.toResponse(t, actions(t));
    }

    // =====================================================================
    //  Droits et règles
    // =====================================================================
    public TitreResponse.Actions actions(TitreFoncier t) {
        StatutTitre s = t.getStatut();
        String moi = SecurityUtils.username();
        boolean superAdmin = SecurityUtils.principal().map(p -> "SUPER_ADMIN".equals(p.getRole())).orElse(false);
        boolean auteur = moi.equals(t.getCreePar()) && !superAdmin; // contrôle à 4 yeux
        boolean peutVerifier = SecurityUtils.aPermission("TITRE_VERIFY");

        boolean modifier = SecurityUtils.aPermission("TITRE_UPDATE")
                && (s == StatutTitre.BROUILLON || s == StatutTitre.REJETE || (s == StatutTitre.SOUMIS && peutVerifier));
        boolean supprimer = SecurityUtils.aPermission("TITRE_DELETE") && s != StatutTitre.IMPRIME;
        boolean soumettre = SecurityUtils.aPermission("TITRE_SUBMIT") && (s == StatutTitre.BROUILLON || s == StatutTitre.REJETE);
        boolean verifier = peutVerifier && s == StatutTitre.SOUMIS && !auteur;
        boolean valider = SecurityUtils.aPermission("TITRE_VALIDATE") && s == StatutTitre.VERIFIE && !auteur;
        boolean rejeter = (peutVerifier && s == StatutTitre.SOUMIS) || (SecurityUtils.aPermission("TITRE_VALIDATE") && s == StatutTitre.VERIFIE);

        boolean droitImprimer = SecurityUtils.aPermission("TITRE_PRINT");
        boolean droitDemander = SecurityUtils.aPermission("REIMPRESSION_REQUEST");

        // ---- ORIGINAL (papier sécurisé) : une seule impression, réimpression sur demande approuvée
        boolean approuvee = demandeApprouvee(t, TypeTitre.ORIGINAL);
        boolean enAttente = demandeEnAttente(t, TypeTitre.ORIGINAL);
        String raison = null;
        boolean imprimer = false;
        if (s == StatutTitre.VALIDE && !t.isImprime()) {
            imprimer = droitImprimer;
            if (!droitImprimer) raison = "Vous n'avez pas la permission d'imprimer.";
        } else if (s == StatutTitre.IMPRIME) {
            if (approuvee) {
                imprimer = droitImprimer;
                if (!droitImprimer) raison = "Réimpression de l'original approuvée : un agent habilité doit imprimer.";
            } else {
                raison = enAttente ? "Original déjà imprimé. Demande de réimpression en attente d'approbation."
                        : "Original déjà imprimé. Pour le réimprimer, faites une demande motivée à l'administrateur.";
            }
        } else {
            raison = "Le titre doit être validé par le Conservateur avant l'impression.";
        }
        boolean demander = droitDemander && s == StatutTitre.IMPRIME && !approuvee && !enAttente;

        // ---- DUPLICATA (papier simple, archives) : imprimé séparément, une seule fois, réimpression sur demande
        boolean validePourImpression = s == StatutTitre.VALIDE || s == StatutTitre.IMPRIME;
        boolean duplicataImprime = t.getId() != null && impressionRepository.countByTitreIdAndExemplaire(t.getId(), TypeTitre.DUPLICATA) > 0;
        boolean dupApprouvee = demandeApprouvee(t, TypeTitre.DUPLICATA);
        boolean dupEnAttente = demandeEnAttente(t, TypeTitre.DUPLICATA);
        boolean imprimerDuplicata = false;
        String raisonDup = null;
        if (!validePourImpression) {
            raisonDup = "Le titre doit être validé par le Conservateur avant l'impression.";
        } else if (!duplicataImprime || dupApprouvee) {
            imprimerDuplicata = droitImprimer;
            if (!droitImprimer) raisonDup = "Vous n'avez pas la permission d'imprimer.";
        } else {
            raisonDup = dupEnAttente ? "Duplicata déjà imprimé. Demande de réimpression en attente d'approbation."
                    : "Duplicata déjà imprimé. Pour le réimprimer, faites une demande motivée à l'administrateur.";
        }
        boolean demanderDup = droitDemander && duplicataImprime && !dupApprouvee && !dupEnAttente;

        return new TitreResponse.Actions(modifier, supprimer, soumettre, verifier, valider, rejeter, imprimer, demander,
                approuvee, enAttente, raison, imprimerDuplicata, duplicataImprime, demanderDup, dupApprouvee && duplicataImprime,
                dupEnAttente, raisonDup);
    }

    private boolean demandeApprouvee(TitreFoncier t, TypeTitre exemplaire) {
        return t.getId() != null && demandeRepository
                .findFirstByTitreIdAndExemplaireAndStatutOrderByDateDemandeAsc(t.getId(), exemplaire, StatutDemande.APPROUVEE).isPresent();
    }

    private boolean demandeEnAttente(TitreFoncier t, TypeTitre exemplaire) {
        return t.getId() != null
                && demandeRepository.existsByTitreIdAndExemplaireAndStatutIn(t.getId(), exemplaire, List.of(StatutDemande.EN_ATTENTE));
    }

    /** Champs obligatoires avant de quitter l'état brouillon. */
    private void controlerCompletude(TitreFoncier t) {
        List<String> manque = new ArrayList<>();
        switch (t.getTypeActe()) {
            case "ACTE_ATTESTATION" -> {
                if (t.getActeDate() == null) manque.add("date de l'attestation");
                if (vide(t.getActeAutorite()) == null) manque.add("autorité ayant délivré l'attestation");
            }
            case "ACTE_VENTE" -> {
                if (vide(t.getAncienTitreVolume()) == null || vide(t.getAncienTitreFolio()) == null) manque.add("volume et folio de l'ancien titre");
                if (t.getActeDate() == null) manque.add("date du contrat de vente");
                if (vide(t.getNotaireLieu()) == null) manque.add("lieu du notaire");
            }
            case "ACTE_LIBRE" -> {
                if (vide(t.getTexteActeLibre()) == null) manque.add("texte de l'acte");
            }
            default -> { }
        }
        if (!"ACTE_LIBRE".equals(t.getTypeActe())) {
            if (t.getDateReception() == null) manque.add("date de réception au Registre-Journal");
            if (vide(t.getOrdreGeneral()) == null || vide(t.getOrdreSpecial()) == null) manque.add("numéros d'ordre général et spécial");
        }
        if (t.isInclureAnnotation() && (vide(t.getQuittanceNumero()) == null || t.getQuittanceDate() == null)) {
            manque.add("numéro et date de la quittance (annotation du verso)");
        }
        if (vide(t.getConservateurNom()) == null) manque.add("nom du Conservateur");
        if (t.getNature() == NatureTitre.REMPLACEMENT) {
            if (vide(t.getRemplaceVolume()) == null || vide(t.getRemplaceFolio()) == null) manque.add("volume et folio de l'ancien titre remplacé");
            if (t.getRemplaceEtat() == null) manque.add("état de l'ancien titre (remis, détérioré ou perdu)");
        }
        if (!manque.isEmpty()) throw new BusinessException("Informations manquantes : " + String.join(", ", manque));
        // Documents scannés obligatoires selon la nature du dossier
        Set<String> presents = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(t.getId()).stream()
                .map(DocumentScanne::getTypeDocument).collect(Collectors.toSet());
        List<String> pieces = PiecesDossier.manquantes(t, presents);
        if (!pieces.isEmpty()) {
            throw new BusinessException("Documents scannés manquants : " + String.join(", ", pieces)
                    + ". Ajoutez-les dans « Documents scannés »."
                    + (presents.isEmpty() ? "" : " (Documents trouvés pour le titre " + t.getId() + " : " + String.join(", ", new java.util.TreeSet<>(presents)) + ")"));
        }

        if (t.getCroquisImage() == null) {
            throw new BusinessException("Image du croquis manquante : choisissez-la dans l'onglet « Bornes & croquis ».");
        }
        CroquisResultat c = croquisService.calculer(t, CroquisService.CADRE_L, CroquisService.CADRE_H);
        if (!c.valide()) throw new BusinessException("Coordonnées des bornes invalides : " + String.join(" ", c.erreurs()));
    }

    private void controlerUnicite(TitreRequest req, Long id) {
        if (repository.existsByVolumeAndFolioAndSupprimeFalseAndIdNot(req.volume().trim().toUpperCase(), req.folio().trim(), id)) {
            throw new BusinessException("Un titre existe déjà au Volume " + req.volume() + " folio " + req.folio(), HttpStatus.CONFLICT);
        }
        if (req.nature() == NatureTitre.REMPLACEMENT && vide(req.remplaceVolume()) != null && vide(req.remplaceFolio()) != null
                && repository.existsByNatureAndRemplaceVolumeAndRemplaceFolioAndSupprimeFalseAndIdNot(NatureTitre.REMPLACEMENT,
                req.remplaceVolume().trim().toUpperCase(), req.remplaceFolio().trim(), id)) {
            throw new BusinessException("L'ancien titre Vol. " + req.remplaceVolume() + " folio " + req.remplaceFolio()
                    + " est déjà remplacé par un autre titre sécurisé", HttpStatus.CONFLICT);
        }
        if (vide(req.numeroCadastral()) != null
                && repository.existsByNumeroCadastralAndSupprimeFalseAndIdNot(req.numeroCadastral().trim(), id)) {
            throw new BusinessException("Le numéro cadastral " + req.numeroCadastral() + " est déjà utilisé", HttpStatus.CONFLICT);
        }
    }

    private void recalculerSuperficie(TitreFoncier t) {
        CroquisResultat c = croquisService.calculer(t, CroquisService.CADRE_L, CroquisService.CADRE_H);
        t.setSuperficieCalculeeM2(BigDecimal.valueOf(c.superficieM2()).setScale(2, RoundingMode.HALF_UP));
    }

    private String nouveauNumero() {
        Long max = repository.maxId();
        return String.format("TF-%d-%06d", Year.now().getValue(), (max == null ? 0 : max) + 1);
    }

    private Commune commune(Long id) {
        return communeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Commune", id));
    }

    public TitreFoncier charger(Long id) {
        TitreFoncier t = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Titre", id));
        if (t.isSupprime()) throw new ResourceNotFoundException("Titre", id);
        return t;
    }

    private BusinessException transitionImpossible(TitreFoncier t, String action) {
        String detail = t.getCreePar() != null && t.getCreePar().equals(SecurityUtils.username())
                && (t.getStatut() == StatutTitre.SOUMIS || t.getStatut() == StatutTitre.VERIFIE)
                ? " Vous ne pouvez pas contrôler votre propre indexation." : "";
        return new BusinessException("Impossible de " + action + " ce titre (statut : " + t.getStatut().getLibelle() + ")." + detail,
                HttpStatus.CONFLICT);
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    // =====================================================================
    //  Corbeille
    // =====================================================================
    @Override
    public String entite() {
        return ENTITE;
    }

    @Override
    @Transactional
    public void restaurer(Long id) {
        TitreFoncier t = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Titre", id));
        if (repository.existsByVolumeAndFolioAndSupprimeFalseAndIdNot(t.getVolume(), t.getFolio(), id)) {
            throw new BusinessException("Restauration impossible : un autre titre occupe déjà ce volume / folio");
        }
        t.restaurer();
    }

    @Override
    @Transactional
    public void purger(Long id) {
        TitreFoncier t = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Titre", id));
        if (!impressionRepository.findByTitreIdOrderByImprimeLeDesc(id).isEmpty()) {
            throw new BusinessException("Un titre ayant été imprimé ne peut pas être supprimé définitivement");
        }
        for (DocumentScanne d : documentRepository.findAll().stream().filter(d -> d.getTitre().getId().equals(id)).toList()) {
            documentService.supprimerFichier(d);
            documentRepository.delete(d);
        }
        demandeRepository.deleteAll(demandeRepository.findByTitreIdOrderByDateDemandeDesc(id));
        repository.delete(t);
    }
}
