package bi.gov.titres.service;

import bi.gov.titres.dto.request.SortieRequest;
import bi.gov.titres.dto.response.ContenuClasseur;
import bi.gov.titres.dto.response.DocumentResponse;
import bi.gov.titres.dto.response.DossierDetail;
import bi.gov.titres.dto.response.DossierItem;
import bi.gov.titres.dto.response.ElementItem;
import bi.gov.titres.dto.response.ElementResponse;
import bi.gov.titres.dto.response.ElementResume;
import bi.gov.titres.dto.response.Emplacement;
import bi.gov.titres.dto.response.MouvementResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.PieceResponse;
import bi.gov.titres.dto.response.StatistiquesArchive;
import bi.gov.titres.entity.*;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutArchive;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.entity.enums.TypeElementArchive;
import bi.gov.titres.entity.enums.TypeMouvementArchive;
import bi.gov.titres.entity.enums.TypeNotification;
import bi.gov.titres.entity.enums.VocationMagasin;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.mapper.TitreMapper;
import bi.gov.titres.repository.*;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.Recherche;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Module Archives : dossiers d'archive des titres fonciers (« NOM Prénom / n° cadastral »),
 * pièces versées, emplacement physique (bloc › magasin › étagère › niveau › classeur, rangé par folio), sorties et retours.
 * Le duplicata et les fiches (parcellaire, propriété, facturier) restent dans le dossier numérique mais sont
 * rangés physiquement à part, dans le classeur choisi par l'archiviste (éléments « classés à part »).
 * <p>
 * Un dossier est créé automatiquement à la validation du titre et à l'impression (s'il n'existe pas encore),
 * ou manuellement par un versement où l'agent choisit les documents (ou tout le dossier).
 * Les fichiers restent dans documents-scannes/ : les pièces pointent vers eux (lien en base).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArchiveService implements CorbeilleHandler {

    public static final String ENTITE = "ARCHIVE_DOSSIER";

    private final ArchiveDossierRepository dossierRepository;
    private final ArchivePieceRepository pieceRepository;
    private final ArchiveMouvementRepository mouvementRepository;
    private final ArchiveClasseurRepository classeurRepository;
    private final ArchiveElementRepository elementRepository;
    private final ArchiveDivisionRepository divisionRepository;
    private final ArchiveEmplacementService emplacementService;
    private final DocumentScanneRepository documentRepository;
    private final TitreFoncierRepository titreRepository;
    private final DocumentService documentService;
    private final TitreMapper titreMapper;
    private final ObjectProvider<TitreService> titreService;
    private final AuditService auditService;
    private final CorbeilleService corbeilleService;
    private final NotificationService notificationService;
    private final CroquisImageStockage croquisImageStockage;

    // =====================================================================
    //  Recherche et consultation
    // =====================================================================
    @Transactional(readOnly = true)
    public PageResponse<DossierItem> rechercher(String q, StatutArchive statut, Long blocId, Long magasinId, Long etagereId,
                                                Long classeurId, int page, int size) {
        String[] m = Recherche.motifs(q);
        Page<ArchiveDossier> p = dossierRepository.rechercher(m[0], m[1], m[2], m[3], m[4], m[5], statut, blocId, magasinId, etagereId,
                classeurId, PageRequest.of(page, Math.min(size, 200), Sort.by("intitule").ascending().and(Sort.by("cote"))));
        Map<Long, Long> pieces = compterPieces(p.getContent());
        Map<Long, List<ElementResume>> elements = resumes(p.getContent());
        return PageResponse.of(p, d -> item(d, pieces.getOrDefault(d.getId(), 0L), elements.getOrDefault(d.getId(), List.of())));
    }

    /**
     * Contenu d'un classeur dans l'ordre où l'archiviste le range : les dossiers par volume puis folio,
     * puis duplicatas et fiches (ordre alphabétique des noms, ou division puis n° cadastral pour les fiches parcellaires).
     */
    @Transactional(readOnly = true)
    public List<ContenuClasseur> contenuClasseur(Long classeurId) {
        List<ContenuClasseur> r = new ArrayList<>();
        List<ArchiveDossier> dossiers = new ArrayList<>(dossierRepository.parClasseur(classeurId));
        dossiers.sort(ORDRE_FOLIO);
        int ordre = 1;
        for (ArchiveDossier d : dossiers) {
            r.add(new ContenuClasseur(ordre++, "DOSSIER", "Dossier", d.getId(), null, d.getCote(), d.getProprietaire(),
                    d.getNumeroCadastral(), d.getVolume(), d.getFolio(), null, d.getStatut().name()));
        }
        List<ArchiveElement> elements = new ArrayList<>(elementRepository.parClasseur(classeurId));
        elements.sort(Comparator.comparing((ArchiveElement x) -> x.getType().ordinal())
                .thenComparing(x -> x.getCleTri() == null ? "" : x.getCleTri()));
        for (ArchiveElement x : elements) {
            ArchiveDossier d = x.getDossier();
            r.add(new ContenuClasseur(ordre++, x.getType().name(), x.getType().getLibelle(), d.getId(), x.getId(), d.getCote(),
                    d.getProprietaire(), d.getNumeroCadastral(), d.getVolume(), d.getFolio(),
                    x.getDivision() == null ? null : x.getDivision().getCode(), x.getStatut().name()));
        }
        return r;
    }

    @Transactional(readOnly = true)
    public StatistiquesArchive statistiques(long blocs, long magasins, long etageres, long classeurs, long capacite) {
        Map<String, Long> aRanger = new LinkedHashMap<>();
        for (TypeElementArchive t : TypeElementArchive.values()) aRanger.put(t.name(), 0L);
        for (Object[] o : elementRepository.nonClassesParType()) aRanger.put(((TypeElementArchive) o[0]).name(), (Long) o[1]);
        return new StatistiquesArchive(dossierRepository.countBySupprimeFalse(),
                dossierRepository.countByStatutAndSupprimeFalse(StatutArchive.EN_PLACE),
                dossierRepository.countByStatutAndSupprimeFalse(StatutArchive.NON_CLASSE),
                dossierRepository.countByStatutAndSupprimeFalse(StatutArchive.SORTI),
                dossierRepository.enRetard(), pieceRepository.totalActives(), blocs, magasins, etageres, classeurs, capacite, aRanger);
    }

    /** Liste des duplicatas ou d'un type de fiche (recherche par nom, n° cadastral, n° de dossier...). */
    @Transactional(readOnly = true)
    public PageResponse<ElementItem> rechercherElements(TypeElementArchive type, String q, StatutArchive statut, Long divisionId,
                                                        int page, int size) {
        String[] m = Recherche.motifs(q);
        Page<ArchiveElement> p = elementRepository.rechercher(type, m[0], m[1], m[2], m[3], m[4], m[5], statut, divisionId,
                PageRequest.of(page, Math.min(size, 200)));
        return PageResponse.of(p, x -> {
            ArchiveDossier d = x.getDossier();
            return new ElementItem(x.getId(), x.getType().name(), x.getType().getLibelle(), x.getStatut().name(),
                    x.getStatut().getLibelle(), d.getId(), d.getCote(), d.getProprietaire(), d.getNumeroCadastral(), d.getVolume(),
                    d.getFolio(), d.getNumeroDossierTitre(), x.getDivision() == null ? null : x.getDivision().getCode(),
                    emplacementCourt(x.getClasseur()), x.getClasseur() == null ? null : x.getClasseur().getId());
        });
    }

    @Transactional(readOnly = true)
    public DossierDetail detail(Long id) {
        return detail(dossier(id));
    }

    @Transactional(readOnly = true)
    public Optional<DossierItem> parTitre(Long titreId) {
        return dossierRepository.findByTitreIdAndSupprimeFalse(titreId)
                .map(d -> item(d, compterPieces(List.of(d)).getOrDefault(d.getId(), 0L), resumes(List.of(d)).getOrDefault(d.getId(), List.of())));
    }

    // =====================================================================
    //  Versement (manuel ou automatique)
    // =====================================================================

    /** Versement manuel : l'agent choisit les documents à archiver (liste vide = tout le dossier). */
    @Transactional
    public DossierDetail verser(Long titreId, List<Long> documentIds) {
        TitreFoncier t = titreRepository.findById(titreId).filter(x -> !x.isSupprime())
                .orElseThrow(() -> new ResourceNotFoundException("Titre", titreId));
        ArchiveDossier d = dossierPour(t, "versement manuel");
        List<DocumentScanne> docs = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(titreId);
        if (documentIds != null && !documentIds.isEmpty()) {
            Set<Long> choix = new HashSet<>(documentIds);
            docs = docs.stream().filter(x -> choix.contains(x.getId())).toList();
        }
        int n = ajouter(d, docs, true);
        if (n > 0) {
            mouvement(d, TypeMouvementArchive.VERSEMENT, n + " document(s) versé(s) : " + noms(docs, d), null, null);
        }
        return detail(d);
    }

    /**
     * Appelé à la validation du titre et à chaque impression : crée le dossier s'il n'existe pas
     * et y verse les documents scannés qui n'y sont pas encore (« tout le dossier »).
     * Un document retiré volontairement de l'archive n'est pas reversé.
     */
    @Transactional
    public void versementAutomatique(TitreFoncier t, String declencheur) {
        try {
            boolean nouveau = dossierRepository.findByTitreIdAndSupprimeFalse(t.getId()).isEmpty();
            ArchiveDossier d = dossierPour(t, declencheur);
            List<DocumentScanne> docs = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(t.getId());
            int n = ajouter(d, docs, false);
            if (n > 0) {
                mouvement(d, TypeMouvementArchive.VERSEMENT, "Versement automatique (" + declencheur + ") : " + n + " document(s)", null, null);
            }
            if (nouveau) {
                notificationService.notifierPermission("ARCHIVE_CLASSER", "Nouveau dossier à classer",
                        "Le dossier « " + d.getIntitule() + " » (" + d.getCote() + ") a été créé dans l'archive ; il attend son classement.",
                        TypeNotification.ACTION, "/archives/dossiers/" + d.getId());
            }
        } catch (RuntimeException e) {
            // L'archivage ne doit jamais bloquer la validation ou l'impression du titre
            log.error("Versement automatique à l'archive impossible pour le titre {} : {}", t.getNumeroDossier(), e.getMessage());
        }
    }

    /** Archive un document produit par le logiciel (ex. PDF du duplicata imprimé). */
    @Transactional
    public void archiverDocument(TitreFoncier t, DocumentScanne doc, String description) {
        try {
            ArchiveDossier d = dossierPour(t, "impression");
            if (ajouter(d, List.of(doc), true) > 0) {
                mouvement(d, TypeMouvementArchive.VERSEMENT, description, null, null);
            }
            if (TypeDocument.DUPLICATA_TITRE.name().equals(doc.getTypeDocument())) {
                notificationService.notifierPermission("ARCHIVE_CLASSER", "Duplicata à ranger",
                        "Le duplicata du dossier « " + d.getIntitule() + " » a été imprimé : rangez-le dans un magasin des duplicatas.",
                        TypeNotification.ACTION, "/archives/dossiers/" + d.getId());
            }
        } catch (RuntimeException e) {
            log.error("Archivage du document {} impossible : {}", doc.getNomOriginal(), e.getMessage());
        }
    }

    @Transactional
    public DossierDetail ajouterPieces(Long dossierId, List<Long> documentIds) {
        ArchiveDossier d = dossier(dossierId);
        Set<Long> choix = new HashSet<>(documentIds);
        List<DocumentScanne> docs = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(d.getTitre().getId())
                .stream().filter(x -> choix.contains(x.getId())).toList();
        if (docs.isEmpty()) throw new BusinessException("Choisissez au moins un document du titre");
        int n = ajouter(d, docs, true);
        mouvement(d, TypeMouvementArchive.VERSEMENT, n + " document(s) versé(s) : " + noms(docs, d), null, null);
        return detail(d);
    }

    /** Nouveau scan ajouté directement depuis l'archive : il rejoint aussi les documents du titre. */
    @Transactional
    public DossierDetail televerserPiece(Long dossierId, String type, MultipartFile fichier) {
        ArchiveDossier d = dossier(dossierId);
        DocumentResponse r = documentService.televerser(d.getTitre().getId(), type, fichier);
        DocumentScanne doc = documentService.charger(r.id());
        ajouter(d, List.of(doc), true);
        mouvement(d, TypeMouvementArchive.VERSEMENT, "Document scanné ajouté depuis l'archive : « " + doc.getNomOriginal() + " »", null, null);
        return detail(d);
    }

    @Transactional
    public DossierDetail retirerPiece(Long pieceId, String motif) {
        ArchivePiece p = pieceRepository.findById(pieceId).filter(x -> !x.isRetire())
                .orElseThrow(() -> new ResourceNotFoundException("Pièce d'archive", pieceId));
        ArchiveDossier d = p.getDossier();
        p.setRetire(true);
        p.setRetireLe(LocalDateTime.now());
        p.setRetirePar(SecurityUtils.username());
        p.setMotifRetrait(motif);
        mouvement(d, TypeMouvementArchive.RETRAIT_PIECE, "Document « " + p.getDocument().getNomOriginal()
                + " » retiré du dossier d'archive. Motif : " + motif, null, null);
        return detail(d);
    }

    /** Le fichier d'une pièce (page PNG ou original) — contrôlé par les permissions de l'archive. */
    @Transactional(readOnly = true)
    public DocumentScanne documentDePiece(Long pieceId) {
        ArchivePiece p = pieceRepository.findById(pieceId).filter(x -> !x.isRetire() && !x.getDocument().isSupprime())
                .orElseThrow(() -> new ResourceNotFoundException("Pièce d'archive", pieceId));
        return p.getDocument();
    }

    /** Image du croquis du titre, affichée avec l'indexation dans le dossier d'archive. */
    @Transactional(readOnly = true)
    public byte[] croquis(Long dossierId) {
        byte[] b = croquisImageStockage.lire(dossier(dossierId).getTitre().getCroquisImage());
        if (b == null) throw new ResourceNotFoundException("Image du croquis", dossierId);
        return b;
    }

    // =====================================================================
    //  Emplacement physique, sorties et retours
    // =====================================================================
    /** Range le dossier dans un classeur ; il y prend sa place selon son folio. */
    @Transactional
    public DossierDetail classer(Long dossierId, Long classeurId, String motif) {
        ArchiveDossier d = dossier(dossierId);
        ArchiveClasseur c = classeurActif(classeurId);
        boolean meme = d.getClasseur() != null && d.getClasseur().getId().equals(c.getId());
        if (!meme) controlerPlace(c);
        String avant = d.getClasseur() == null ? null : texteEmplacement(d);
        d.setClasseur(c);
        d.setPosition(null);
        if (d.getStatut() == StatutArchive.NON_CLASSE) d.setStatut(StatutArchive.EN_PLACE);
        majRecherche(d);
        String apres = texteEmplacement(d);
        mouvement(d, avant == null ? TypeMouvementArchive.CLASSEMENT : TypeMouvementArchive.DEPLACEMENT,
                (avant == null ? "Dossier classé : " : "Dossier déplacé : ") + apres
                        + (motif == null || motif.isBlank() ? "" : ". Motif : " + motif), avant, apres);
        return detail(d);
    }

    /** Range le dossier dans le premier classeur qui a de la place, en priorité dans les magasins « Dossiers ». */
    @Transactional
    public DossierDetail classerAutomatiquement(Long dossierId) {
        Map<Long, Long> occ = emplacementService.occupation();
        ArchiveClasseur libre = classeurRepository.tous().stream()
                .filter(c -> c.isActif() && c.getEtagere().isActif() && c.getEtagere().getMagasin().isActif()
                        && c.getEtagere().getMagasin().getBloc().isActif())
                .filter(c -> occ.getOrDefault(c.getId(), 0L) < c.getCapacite())
                .filter(c -> c.getEtagere().getMagasin().getVocation() == VocationMagasin.DOSSIERS
                        || c.getEtagere().getMagasin().getVocation() == VocationMagasin.MIXTE)
                .min(Comparator.comparing((ArchiveClasseur c) -> c.getEtagere().getMagasin().getVocation() == VocationMagasin.DOSSIERS ? 0 : 1))
                .orElseThrow(() -> new BusinessException("Aucun classeur libre dans un magasin « Dossiers » ou « Mixte » : ajoutez des classeurs dans « Emplacements »"));
        return classer(dossierId, libre.getId(), "classement automatique");
    }

    // =====================================================================
    //  Duplicata et fiches rangés à part
    // =====================================================================

    /** Range un duplicata ou une fiche dans le classeur choisi (division obligatoire pour une fiche parcellaire). */
    @Transactional
    public DossierDetail classerElement(Long elementId, Long classeurId, Long divisionId, String motif) {
        ArchiveElement x = element(elementId);
        ArchiveDossier d = dossier(x.getDossier().getId());
        ArchiveClasseur c = classeurActif(classeurId);
        ArchiveDivision division = divisionId == null ? null
                : divisionRepository.findById(divisionId).orElseThrow(() -> new ResourceNotFoundException("Division", divisionId));
        if (x.getType() == TypeElementArchive.FICHE_PARCELLAIRE) {
            if (division == null && c.getDivision() != null) division = c.getDivision();
            if (division == null) {
                throw new BusinessException("Choisissez la division de la fiche parcellaire (créez-les dans Emplacements › Divisions)");
            }
        }
        boolean meme = x.getClasseur() != null && x.getClasseur().getId().equals(c.getId());
        if (!meme) controlerPlace(c);
        String avant = x.getClasseur() == null ? null : texteEmplacement(x.getClasseur(), null);
        x.setClasseur(c);
        x.setDivision(division);
        x.setStatut(StatutArchive.EN_PLACE);
        x.setClasseLe(LocalDateTime.now());
        x.setClassePar(SecurityUtils.username());
        x.setCleTri(cleTri(x));
        majRecherche(d);
        String apres = texteEmplacement(c, null);
        mouvement(d, avant == null ? TypeMouvementArchive.CLASSEMENT : TypeMouvementArchive.DEPLACEMENT,
                x.getType().getLibelle() + (division == null ? "" : " (division " + division.getCode() + ")")
                        + (avant == null ? " rangé à part : " : " déplacé : ") + apres
                        + (motif == null || motif.isBlank() ? "" : ". Motif : " + motif), avant, apres);
        return detail(d);
    }

    /** Ajoute au dossier un duplicata ou une fiche à ranger (ex. duplicata d'un ancien titre). */
    @Transactional
    public DossierDetail ajouterElement(Long dossierId, TypeElementArchive type) {
        ArchiveDossier d = dossier(dossierId);
        if (elementRepository.findByDossierIdAndType(d.getId(), type).isPresent()) {
            throw new BusinessException("Le dossier a déjà sa ligne « " + type.getLibelle() + " »");
        }
        assurerElement(d, type);
        mouvement(d, TypeMouvementArchive.MODIFICATION, type.getLibelle() + " ajouté(e) au dossier : à ranger", null, null);
        return detail(d);
    }

    /** Retire une ligne « à part » (la fiche n'existe pas pour ce dossier). */
    @Transactional
    public DossierDetail retirerElement(Long elementId, String motif) {
        ArchiveElement x = element(elementId);
        ArchiveDossier d = dossier(x.getDossier().getId());
        String ou = x.getClasseur() == null ? null : texteEmplacement(x.getClasseur(), null);
        elementRepository.delete(x);
        elementRepository.flush();
        majRecherche(d);
        mouvement(d, TypeMouvementArchive.MODIFICATION, x.getType().getLibelle() + " retiré(e) du dossier"
                + (ou == null ? "" : " (était : " + ou + ")") + ". Motif : " + motif, ou, null);
        return detail(d);
    }

        @Transactional
    public DossierDetail sortie(Long dossierId, SortieRequest r) {
        ArchiveDossier d = dossier(dossierId);
        if (d.getStatut() == StatutArchive.SORTI) throw new BusinessException("Ce dossier est déjà sorti (chez " + d.getEmprunteur() + ")");
        if (d.getClasseur() == null) throw new BusinessException("Classez d'abord le dossier dans un classeur");
        d.setStatut(StatutArchive.SORTI);
        d.setEmprunteur(r.emprunteur().trim());
        d.setServiceEmprunteur(r.service() == null ? null : r.service().trim());
        d.setMotifSortie(r.motif().trim());
        d.setDateSortie(LocalDateTime.now());
        d.setRetourPrevu(r.retourPrevu());
        majRecherche(d);
        mouvement(d, TypeMouvementArchive.SORTIE, "Sorti pour " + d.getEmprunteur()
                + (d.getServiceEmprunteur() == null ? "" : " (" + d.getServiceEmprunteur() + ")") + ". Motif : " + d.getMotifSortie()
                + (r.retourPrevu() == null ? "" : ". Retour prévu le " + r.retourPrevu()), texteEmplacement(d), null);
        return detail(d);
    }

    @Transactional
    public DossierDetail retour(Long dossierId, String observations) {
        ArchiveDossier d = dossier(dossierId);
        if (d.getStatut() != StatutArchive.SORTI) throw new BusinessException("Ce dossier n'est pas sorti");
        String qui = d.getEmprunteur();
        d.setStatut(d.getClasseur() == null ? StatutArchive.NON_CLASSE : StatutArchive.EN_PLACE);
        d.setEmprunteur(null);
        d.setServiceEmprunteur(null);
        d.setMotifSortie(null);
        d.setDateSortie(null);
        d.setRetourPrevu(null);
        majRecherche(d);
        mouvement(d, TypeMouvementArchive.RETOUR, "Retour du dossier (était chez " + qui + "), remis à sa place : " + texteEmplacement(d)
                + (observations == null || observations.isBlank() ? "" : ". Observations : " + observations), null, texteEmplacement(d));
        return detail(d);
    }

    @Transactional
    public DossierDetail observations(Long dossierId, String observations) {
        ArchiveDossier d = dossier(dossierId);
        d.setObservations(observations == null || observations.isBlank() ? null : observations.trim());
        mouvement(d, TypeMouvementArchive.MODIFICATION, "Observations mises à jour", null, null);
        return detail(d);
    }

    /** Met à jour l'intitulé et les informations de recherche quand le titre est corrigé. */
    @Transactional
    public void synchroniser(TitreFoncier t) {
        dossierRepository.findByTitreIdAndSupprimeFalse(t.getId()).ifPresent(d -> {
            remplir(d, t);
            elementRepository.parDossiers(List.of(d.getId())).forEach(x -> x.setCleTri(cleTri(x)));
            majRecherche(d);
        });
    }

    // =====================================================================
    //  Corbeille
    // =====================================================================
    @Transactional
    public void supprimer(Long id, String motif) {
        ArchiveDossier d = dossier(id);
        if (d.getStatut() == StatutArchive.SORTI) throw new BusinessException("Le dossier est sorti : enregistrez d'abord son retour");
        d.marquerSupprime(SecurityUtils.username(), motif);
        corbeilleService.envoyer(ENTITE, d.getId(), d.getCote(), "Dossier d'archive " + d.getIntitule(),
                Map.of("cote", d.getCote(), "intitule", d.getIntitule(), "emplacement", texteEmplacement(d)), motif);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, d.getCote(), "Dossier d'archive envoyé à la corbeille. Motif : " + motif);
    }

    @Override
    public String entite() {
        return ENTITE;
    }

    @Override
    @Transactional
    public void restaurer(Long entiteId) {
        ArchiveDossier d = dossierRepository.findById(entiteId).orElseThrow(() -> new ResourceNotFoundException("Dossier d'archive", entiteId));
        if (dossierRepository.findByTitreIdAndSupprimeFalse(d.getTitre().getId()).isPresent()) {
            throw new BusinessException("Un autre dossier d'archive existe déjà pour ce titre");
        }
        d.restaurer();
        mouvement(d, TypeMouvementArchive.MODIFICATION, "Dossier restauré depuis la corbeille", null, null);
    }

    @Override
    @Transactional
    public void purger(Long entiteId) {
        dossierRepository.findById(entiteId).ifPresent(d -> {
            pieceRepository.deleteAll(pieceRepository.actives(d.getId()));
            elementRepository.deleteAll(elementRepository.parDossiers(List.of(d.getId())));
            mouvementRepository.deleteAll(mouvementRepository.findByDossierIdOrderByEffectueLeDesc(d.getId()));
            dossierRepository.delete(d);
        });
    }

    // =====================================================================
    //  Outils internes
    // =====================================================================
    public ArchiveDossier dossier(Long id) {
        return dossierRepository.findById(id).filter(d -> !d.isSupprime())
                .orElseThrow(() -> new ResourceNotFoundException("Dossier d'archive", id));
    }

    /** Dossier du titre ; il est créé s'il n'existe pas (cote ARC-AAAA-NNNNNN). */
    private ArchiveDossier dossierPour(TitreFoncier t, String declencheur) {
        Optional<ArchiveDossier> existant = dossierRepository.findByTitreIdAndSupprimeFalse(t.getId());
        if (existant.isPresent()) {
            ArchiveDossier d = existant.get();
            remplir(d, t);
            majRecherche(d);
            return d;
        }
        if (dossierRepository.findByTitreId(t.getId()).isPresent()) {
            throw new BusinessException("Le dossier d'archive de ce titre est dans la corbeille : restaurez-le d'abord");
        }
        ArchiveDossier d = new ArchiveDossier();
        Long max = dossierRepository.maxId();
        d.setCote(String.format("ARC-%d-%06d", Year.now().getValue(), (max == null ? 0 : max) + 1));
        d.setTitre(t);
        d.setStatut(StatutArchive.NON_CLASSE);
        remplir(d, t);
        majRecherche(d);
        dossierRepository.save(d);
        for (TypeElementArchive type : List.of(TypeElementArchive.FICHE_PARCELLAIRE, TypeElementArchive.FICHE_PROPRIETE,
                TypeElementArchive.FICHE_FACTURIER)) {
            assurerElement(d, type);
        }
        mouvement(d, TypeMouvementArchive.CREATION, "Dossier créé dans l'archive (" + declencheur + ") pour le titre " + t.getNumeroDossier(), null, null);
        auditService.log(ActionAudit.CREATION, ENTITE, d.getId(), d.getCote(),
                "Dossier d'archive " + d.getCote() + " « " + d.getIntitule() + " » créé (" + declencheur + ")");
        return d;
    }

    /** Copie du titre les informations d'identification du dossier. */
    private void remplir(ArchiveDossier d, TitreFoncier t) {
        List<Proprietaire> props = t.getProprietaires().stream().sorted(Comparator.comparingInt(Proprietaire::getOrdre)).toList();
        String proprietaire = props.isEmpty() ? "Propriétaire non renseigné"
                : (nomComplet(props.get(0)) + (props.size() > 1 ? " et " + (props.size() - 1) + " autre(s)" : ""));
        String cadastral = t.getNumeroCadastral() == null || t.getNumeroCadastral().isBlank() ? null : t.getNumeroCadastral().trim();
        d.setProprietaire(couper(proprietaire, 255));
        d.setNumeroCadastral(cadastral);
        d.setIntitule(couper(proprietaire + " / " + (cadastral != null ? cadastral : "Vol. " + t.getVolume() + " folio " + t.getFolio()), 255));
        d.setCommuneNom(t.getCommune() == null ? null : t.getCommune().getNom());
        d.setLocalite(t.getLocalite());
        d.setVolume(t.getVolume());
        d.setFolio(t.getFolio());
        d.setNumeroDossierTitre(t.getNumeroDossier());
    }

    /** Texte de recherche : noms de tous les propriétaires, n° cadastral, cote, Vol./folio, lieu, emplacement... */
    private void majRecherche(ArchiveDossier d) {
        TitreFoncier t = d.getTitre();
        String noms = t.getProprietaires().stream().map(p -> nomComplet(p) + " " + (p.getPrenom() == null ? "" : p.getPrenom() + " " + p.getNom()))
                .collect(Collectors.joining(" "));
        String cad = d.getNumeroCadastral();
        d.setTexteRecherche(Recherche.texte(d.getCote(), d.getIntitule(), noms, cad, cad == null ? null : cad.replaceAll("[^A-Za-z0-9]", ""),
                "vol " + d.getVolume() + " folio " + d.getFolio(), d.getVolume() + "/" + d.getFolio(),
                d.getCommuneNom(), d.getLocalite(), d.getNumeroDossierTitre(),
                t.getRemplaceVolume() == null ? null : "ancien vol " + t.getRemplaceVolume() + " folio " + t.getRemplaceFolio(),
                d.getClasseur() == null ? "non classe" : codes(d.getClasseur()),
                elementsRecherche(d),
                d.getEmprunteur(), d.getStatut().getLibelle()));
    }

    private int ajouter(ArchiveDossier d, List<DocumentScanne> docs, boolean reverserRetires) {
        int n = 0;
        for (DocumentScanne doc : docs) {
            TypeElementArchive aPart = TypeElementArchive.pourDocument(doc.getTypeDocument());
            if (aPart != null) assurerElement(d, aPart);
            Optional<ArchivePiece> existante = pieceRepository.findByDossierIdAndDocumentId(d.getId(), doc.getId());
            if (existante.isPresent()) {
                ArchivePiece p = existante.get();
                if (p.isRetire() && reverserRetires) {
                    p.setRetire(false);
                    p.setRetireLe(null);
                    p.setRetirePar(null);
                    p.setMotifRetrait(null);
                    p.setVerseLe(LocalDateTime.now());
                    p.setVersePar(SecurityUtils.username());
                    n++;
                }
                continue;
            }
            ArchivePiece p = new ArchivePiece();
            p.setDossier(d);
            p.setDocument(doc);
            p.setVersePar(SecurityUtils.username());
            p.setVerseLe(LocalDateTime.now());
            pieceRepository.save(p);
            n++;
        }
        return n;
    }

    private void mouvement(ArchiveDossier d, TypeMouvementArchive type, String description, String avant, String apres) {
        ArchiveMouvement m = new ArchiveMouvement();
        m.setDossier(d);
        m.setType(type);
        m.setDescription(couper(description, 1000));
        m.setEmplacementAvant(couper(avant, 255));
        m.setEmplacementApres(couper(apres, 255));
        m.setEffectuePar(SecurityUtils.username());
        m.setEffectueLe(LocalDateTime.now());
        mouvementRepository.save(m);
        if (type != TypeMouvementArchive.CREATION) {
            auditService.log(ActionAudit.MODIFICATION, ENTITE, d.getId(), d.getCote(), type.getLibelle() + " – " + m.getDescription());
        }
    }

    private DossierDetail detail(ArchiveDossier d) {
        List<ArchivePiece> pieces = pieceRepository.actives(d.getId());
        Set<Long> archives = pieces.stream().map(p -> p.getDocument().getId()).collect(Collectors.toSet());
        List<DocumentResponse> nonArchives = documentRepository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(d.getTitre().getId())
                .stream().filter(x -> !archives.contains(x.getId())).map(documentService::toResponse).toList();
        TitreFoncier t = d.getTitre();
        return new DossierDetail(item(d, pieces.size(), resumes(List.of(d)).getOrDefault(d.getId(), List.of())), emplacement(d), d.getServiceEmprunteur(), d.getMotifSortie(), d.getDateSortie(),
                d.getObservations(), d.getCreePar(),
                pieces.stream().map(this::piece).toList(),
                mouvementRepository.findByDossierIdOrderByEffectueLeDesc(d.getId()).stream().map(ArchiveService::mouvement).toList(),
                titreMapper.toResponse(t, titreService.getObject().actions(t)),
                nonArchives,
                elementRepository.parDossiers(List.of(d.getId())).stream().map(x -> elementResponse(x, pieces)).toList());
    }

    private DossierItem item(ArchiveDossier d, long nombrePieces, List<ElementResume> elements) {
        boolean retard = d.getStatut() == StatutArchive.SORTI && d.getRetourPrevu() != null && d.getRetourPrevu().isBefore(LocalDate.now());
        return new DossierItem(d.getId(), d.getCote(), d.getIntitule(), d.getProprietaire(), d.getNumeroCadastral(), d.getCommuneNom(),
                d.getLocalite(), d.getVolume(), d.getFolio(), d.getNumeroDossierTitre(), d.getTitre().getId(), d.getStatut().name(),
                d.getStatut().getLibelle(), emplacementCourt(d), d.getClasseur() == null ? null : d.getClasseur().getId(), nombrePieces,
                d.getCreeLe(), d.getEmprunteur(), d.getRetourPrevu(), retard, elements);
    }

    private PieceResponse piece(ArchivePiece p) {
        DocumentScanne doc = p.getDocument();
        int pages;
        try {
            pages = documentService.nombrePages(doc);
        } catch (RuntimeException e) {
            pages = 1;
        }
        return new PieceResponse(p.getId(), doc.getId(), doc.getTypeDocument(), doc.getNomOriginal(), doc.getContentType(),
                doc.getTaille(), pages, doc.getNomStockage(), doc.getChecksumSha256(), doc.getCreeLe(), doc.getCreePar(),
                p.getVerseLe(), p.getVersePar());
    }

    private static MouvementResponse mouvement(ArchiveMouvement m) {
        return new MouvementResponse(m.getId(), m.getType().name(), m.getType().getLibelle(), m.getDescription(),
                m.getEmplacementAvant(), m.getEmplacementApres(), m.getEffectuePar(), m.getEffectueLe());
    }

    private static Emplacement emplacement(ArchiveDossier d) {
        return d.getClasseur() == null ? null : emplacement(d.getClasseur(), texteEmplacement(d));
    }

    private static Emplacement emplacement(ArchiveClasseur c, String texte) {
        ArchiveEtagere e = c.getEtagere();
        ArchiveMagasin m = e.getMagasin();
        ArchiveBloc b = m.getBloc();
        return new Emplacement(b.getId(), b.getCode(), b.getLibelle(), b.getLocalisation(), m.getId(), m.getCode(), m.getLibelle(),
                e.getId(), e.getCode(), e.getLibelle(), e.getNombreNiveaux(), c.getNiveau(), c.getId(), c.getCode(), c.getLibelle(),
                c.getRang(), texte);
    }

    /** « Bloc 1 › Magasin 2 › Étagère E03 › Niveau 2 › Classeur 1-2-E03-N2-C04 · folio 176 » */
    static String texteEmplacement(ArchiveDossier d) {
        if (d.getClasseur() == null) return "Non classé";
        return texteEmplacement(d.getClasseur(), d.getFolio() == null ? null : "Vol. " + d.getVolume() + " folio " + d.getFolio());
    }

    static String texteEmplacement(ArchiveClasseur c, String repere) {
        ArchiveEtagere e = c.getEtagere();
        ArchiveMagasin m = e.getMagasin();
        ArchiveBloc b = m.getBloc();
        return "Bloc " + b.getCode() + (b.getLocalisation() == null ? "" : " (" + b.getLocalisation() + ")")
                + " › Magasin " + m.getCode() + " › Étagère " + e.getCode() + " › Niveau " + c.getNiveau() + " › Classeur " + c.getCode()
                + (repere == null ? "" : " · " + repere);
    }

    private static String emplacementCourt(ArchiveDossier d) {
        String s = emplacementCourt(d.getClasseur());
        return s == null ? null : s + (d.getFolio() == null ? "" : " · f° " + d.getFolio());
    }

    /** « B1 › M2 › E03 › N2 › C04 » */
    private static String emplacementCourt(ArchiveClasseur c) {
        if (c == null) return null;
        ArchiveEtagere e = c.getEtagere();
        ArchiveMagasin m = e.getMagasin();
        return "B" + m.getBloc().getCode() + " › M" + m.getCode() + " › " + e.getCode() + " › N" + c.getNiveau() + " › " + codeCourt(c.getCode());
    }

    /** « 1-2-E03-N2-C04 » → « C04 » */
    private static String codeCourt(String code) {
        java.util.regex.Matcher mt = java.util.regex.Pattern.compile("[CB]\\d+$").matcher(code);
        return mt.find() ? mt.group() : code;
    }

    private static String codes(ArchiveClasseur c) {
        ArchiveEtagere e = c.getEtagere();
        ArchiveMagasin m = e.getMagasin();
        return "bloc " + m.getBloc().getCode() + " magasin " + m.getCode() + " " + e.getCode() + " " + c.getCode();
    }

    /** Ordre des dossiers dans un classeur : volume, puis folio (numérique). */
    static final Comparator<ArchiveDossier> ORDRE_FOLIO = Comparator
            .comparing((ArchiveDossier d) -> d.getVolume() == null ? "" : d.getVolume())
            .thenComparingLong(d -> nombre(d.getFolio()))
            .thenComparing(d -> d.getFolio() == null ? "" : d.getFolio());

    private static long nombre(String s) {
        if (s == null) return Long.MAX_VALUE;
        String chiffres = s.replaceAll("\\D", "");
        if (chiffres.isEmpty()) return Long.MAX_VALUE;
        try {
            return Long.parseLong(chiffres.length() > 15 ? chiffres.substring(0, 15) : chiffres);
        } catch (NumberFormatException e) {
            return Long.MAX_VALUE;
        }
    }

    // ---------------------------------------------------------------- éléments rangés à part
    private ArchiveElement element(Long id) {
        return elementRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Duplicata / fiche", id));
    }

    private void assurerElement(ArchiveDossier d, TypeElementArchive type) {
        if (d.getId() != null && elementRepository.findByDossierIdAndType(d.getId(), type).isPresent()) return;
        ArchiveElement x = new ArchiveElement();
        x.setDossier(d);
        x.setType(type);
        x.setStatut(StatutArchive.NON_CLASSE);
        x.setCleTri(cleTri(x));
        elementRepository.save(x);
    }

    /** Clé d'ordre : division + n° cadastral (fiche parcellaire), sinon nom du propriétaire normalisé. */
    private static String cleTri(ArchiveElement x) {
        ArchiveDossier d = x.getDossier();
        String nom = Recherche.normaliser(d.getProprietaire() == null ? "" : d.getProprietaire());
        String r = x.getType() == TypeElementArchive.FICHE_PARCELLAIRE
                ? (x.getDivision() == null ? "~" : Recherche.normaliser(x.getDivision().getCode())) + " "
                + (d.getNumeroCadastral() == null ? "~" : d.getNumeroCadastral()) + " " + nom
                : nom;
        return couper(r, 255);
    }

    private ArchiveClasseur classeurActif(Long id) {
        ArchiveClasseur c = classeurRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Classeur", id));
        if (!c.isActif()) throw new BusinessException("Le classeur " + c.getCode() + " est désactivé");
        return c;
    }

    private void controlerPlace(ArchiveClasseur c) {
        long occupes = emplacementService.occupation().getOrDefault(c.getId(), 0L);
        if (occupes >= c.getCapacite()) {
            throw new BusinessException("Le classeur " + c.getCode() + " est plein (" + c.getCapacite() + ")", HttpStatus.CONFLICT);
        }
    }

    private String elementsRecherche(ArchiveDossier d) {
        if (d.getId() == null) return null;
        return elementRepository.parDossiers(List.of(d.getId())).stream()
                .map(x -> x.getType().getLibelle() + (x.getDivision() == null ? "" : " division " + x.getDivision().getCode())
                        + (x.getClasseur() == null ? "" : " " + codes(x.getClasseur())))
                .collect(Collectors.joining(" "));
    }

    private Map<Long, List<ElementResume>> resumes(List<ArchiveDossier> dossiers) {
        Map<Long, List<ElementResume>> r = new HashMap<>();
        if (dossiers.isEmpty()) return r;
        for (ArchiveElement x : elementRepository.parDossiers(dossiers.stream().map(ArchiveDossier::getId).toList())) {
            r.computeIfAbsent(x.getDossier().getId(), k -> new ArrayList<>())
                    .add(new ElementResume(x.getId(), x.getType().name(), x.getType().getLibelle(), x.getStatut().name(),
                            emplacementCourt(x.getClasseur()), x.getClasseur() == null ? null : x.getClasseur().getId(),
                            x.getDivision() == null ? null : x.getDivision().getCode()));
        }
        return r;
    }

    private ElementResponse elementResponse(ArchiveElement x, List<ArchivePiece> pieces) {
        Long pieceId = pieces.stream().filter(p -> x.getType().getTypeDocument().name().equals(p.getDocument().getTypeDocument()))
                .map(ArchivePiece::getId).reduce((a, b) -> b).orElse(null);
        ArchiveDivision dv = x.getDivision();
        return new ElementResponse(x.getId(), x.getType().name(), x.getType().getLibelle(), x.getType().getVocation().name(),
                x.getType().getRegleTri(), x.getStatut().name(), x.getStatut().getLibelle(),
                dv == null ? null : dv.getId(), dv == null ? null : dv.getCode(), dv == null ? null : dv.getLibelle(),
                x.getClasseur() == null ? null : emplacement(x.getClasseur(), texteEmplacement(x.getClasseur(), null)),
                emplacementCourt(x.getClasseur()), x.getClasseLe(), x.getClassePar(), x.getObservations(), pieceId);
    }

    private Map<Long, Long> compterPieces(List<ArchiveDossier> dossiers) {
        Map<Long, Long> r = new HashMap<>();
        if (dossiers.isEmpty()) return r;
        for (Object[] o : pieceRepository.compter(dossiers.stream().map(ArchiveDossier::getId).toList())) r.put((Long) o[0], (Long) o[1]);
        return r;
    }

    private static String noms(List<DocumentScanne> docs, ArchiveDossier d) {
        String s = docs.stream().map(DocumentScanne::getNomOriginal).collect(Collectors.joining(", "));
        return couper(s, 600);
    }

    private static String nomComplet(Proprietaire p) {
        return ((p.getNom() == null ? "" : p.getNom().toUpperCase(Locale.ROOT)) + " " + (p.getPrenom() == null ? "" : p.getPrenom())).trim();
    }

    private static String couper(String s, int max) {
        return s == null ? null : (s.length() > max ? s.substring(0, max) : s);
    }
}
