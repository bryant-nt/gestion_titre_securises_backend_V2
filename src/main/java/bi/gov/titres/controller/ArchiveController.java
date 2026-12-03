package bi.gov.titres.controller;

import bi.gov.titres.dto.request.AjoutPiecesRequest;
import bi.gov.titres.dto.request.BlocRequest;
import bi.gov.titres.dto.request.ClassementRequest;
import bi.gov.titres.dto.request.ClasseurRequest;
import bi.gov.titres.dto.request.DivisionRequest;
import bi.gov.titres.dto.request.ElementAjoutRequest;
import bi.gov.titres.dto.request.ElementClassementRequest;
import bi.gov.titres.dto.request.EtagereRequest;
import bi.gov.titres.dto.request.GenererClasseursRequest;
import bi.gov.titres.dto.request.MagasinRequest;
import bi.gov.titres.dto.request.MotifRequest;
import bi.gov.titres.dto.request.ObservationsRequest;
import bi.gov.titres.dto.request.RetourRequest;
import bi.gov.titres.dto.request.SortieRequest;
import bi.gov.titres.dto.request.VersementRequest;
import bi.gov.titres.dto.response.BlocNoeud;
import bi.gov.titres.dto.response.ContenuClasseur;
import bi.gov.titres.dto.response.DivisionResponse;
import bi.gov.titres.dto.response.DossierDetail;
import bi.gov.titres.dto.response.DossierItem;
import bi.gov.titres.dto.response.ElementItem;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.StatistiquesArchive;
import bi.gov.titres.entity.DocumentScanne;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutArchive;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.entity.enums.TypeElementArchive;
import bi.gov.titres.service.ArchiveEmplacementService;
import bi.gov.titres.service.ArchiveService;
import bi.gov.titres.service.AuditService;
import bi.gov.titres.service.DocumentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Module Archives : répertoire, dossiers, pièces, emplacements, sorties et retours. */
@Tag(name = "Archives")
@RestController
@RequestMapping("/api/archives")
@RequiredArgsConstructor
public class ArchiveController {

    private final ArchiveService archiveService;
    private final ArchiveEmplacementService emplacementService;
    private final DocumentService documentService;
    private final AuditService auditService;

    // ---------------------------------------------------------------- Répertoire et recherche
    @GetMapping("/dossiers")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public PageResponse<DossierItem> rechercher(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) StatutArchive statut,
                                                @RequestParam(required = false) Long blocId,
                                                @RequestParam(required = false) Long magasinId,
                                                @RequestParam(required = false) Long etagereId,
                                                @RequestParam(required = false) Long classeurId,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "24") int size) {
        return archiveService.rechercher(q, statut, blocId, magasinId, etagereId, classeurId, page, size);
    }

    /** Duplicatas ou fiches d'un type (ordre de rangement : alphabétique, ou division pour les fiches parcellaires). */
    @GetMapping("/elements")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public PageResponse<ElementItem> elements(@RequestParam TypeElementArchive type,
                                              @RequestParam(required = false) String q,
                                              @RequestParam(required = false) StatutArchive statut,
                                              @RequestParam(required = false) Long divisionId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "24") int size) {
        return archiveService.rechercherElements(type, q, statut, divisionId, page, size);
    }

    @GetMapping("/statistiques")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public StatistiquesArchive statistiques() {
        List<BlocNoeud> a = emplacementService.arborescence();
        long magasins = a.stream().mapToLong(b -> b.magasins().size()).sum();
        long etageres = a.stream().flatMap(b -> b.magasins().stream()).mapToLong(m -> m.etageres().size()).sum();
        long classeurs = a.stream().flatMap(b -> b.magasins().stream()).flatMap(m -> m.etageres().stream())
                .mapToLong(e -> e.classeurs().size()).sum();
        long capacite = a.stream().mapToLong(BlocNoeud::capacite).sum();
        return archiveService.statistiques(a.size(), magasins, etageres, classeurs, capacite);
    }

    @GetMapping("/dossiers/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public DossierDetail detail(@PathVariable Long id) {
        return archiveService.detail(id);
    }

    /** Dossier d'archive d'un titre (204 s'il n'est pas encore archivé). */
    @GetMapping("/titres/{titreId}")
    @PreAuthorize("hasAnyAuthority('ARCHIVE_VIEW','ARCHIVE_VERSER')")
    public ResponseEntity<DossierItem> parTitre(@PathVariable Long titreId) {
        return archiveService.parTitre(titreId).map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/dossiers/{id}/croquis")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public ResponseEntity<byte[]> croquis(@PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(archiveService.croquis(id));
    }

    // ---------------------------------------------------------------- Versement et pièces
    @PostMapping("/verser")
    @PreAuthorize("hasAuthority('ARCHIVE_VERSER')")
    public DossierDetail verser(@Valid @RequestBody VersementRequest r) {
        return archiveService.verser(r.titreId(), r.documentIds());
    }

    @PostMapping("/dossiers/{id}/pieces")
    @PreAuthorize("hasAuthority('ARCHIVE_DOCUMENT_ADD')")
    public DossierDetail ajouterPieces(@PathVariable Long id, @Valid @RequestBody AjoutPiecesRequest r) {
        return archiveService.ajouterPieces(id, r.documentIds());
    }

    @PostMapping(value = "/dossiers/{id}/pieces/televerser", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ARCHIVE_DOCUMENT_ADD')")
    public DossierDetail televerser(@PathVariable Long id, @RequestParam String type, @RequestParam("fichier") MultipartFile fichier) {
        return archiveService.televerserPiece(id, type, fichier);
    }

    @DeleteMapping("/pieces/{pieceId}")
    @PreAuthorize("hasAuthority('ARCHIVE_DOCUMENT_REMOVE')")
    public DossierDetail retirerPiece(@PathVariable Long pieceId, @Valid @RequestBody MotifRequest r) {
        return archiveService.retirerPiece(pieceId, r.motif());
    }

    @GetMapping("/pieces/{pieceId}/pages/{n}")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public ResponseEntity<byte[]> page(@PathVariable Long pieceId, @PathVariable int n) {
        DocumentScanne d = archiveService.documentDePiece(pieceId);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePrivate())
                .body(documentService.page(d, n));
    }

    @GetMapping("/pieces/{pieceId}/fichier")
    @PreAuthorize("hasAuthority('ARCHIVE_DOWNLOAD')")
    public ResponseEntity<byte[]> fichier(@PathVariable Long pieceId) {
        DocumentScanne d = archiveService.documentDePiece(pieceId);
        auditService.log(ActionAudit.APERCU, ArchiveService.ENTITE, pieceId, d.getNomOriginal(),
                "Téléchargement du document archivé « " + d.getNomOriginal() + " »");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.getContentType() == null ? "application/octet-stream" : d.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(d.getNomOriginal()).build().toString())
                .body(documentService.fichier(d));
    }

    // ---------------------------------------------------------------- Emplacement physique
    @PutMapping("/dossiers/{id}/classement")
    @PreAuthorize("hasAuthority('ARCHIVE_CLASSER')")
    public DossierDetail classer(@PathVariable Long id, @Valid @RequestBody ClassementRequest r) {
        return archiveService.classer(id, r.classeurId(), r.motif());
    }

    // ---------------------------------------------------------------- Duplicata et fiches rangés à part
    @PutMapping("/elements/{elementId}/classement")
    @PreAuthorize("hasAuthority('ARCHIVE_CLASSER')")
    public DossierDetail classerElement(@PathVariable Long elementId, @Valid @RequestBody ElementClassementRequest r) {
        return archiveService.classerElement(elementId, r.classeurId(), r.divisionId(), r.motif());
    }

    @PostMapping("/dossiers/{id}/elements")
    @PreAuthorize("hasAuthority('ARCHIVE_CLASSER')")
    public DossierDetail ajouterElement(@PathVariable Long id, @Valid @RequestBody ElementAjoutRequest r) {
        return archiveService.ajouterElement(id, r.type());
    }

    @DeleteMapping("/elements/{elementId}")
    @PreAuthorize("hasAuthority('ARCHIVE_CLASSER')")
    public DossierDetail retirerElement(@PathVariable Long elementId, @Valid @RequestBody MotifRequest r) {
        return archiveService.retirerElement(elementId, r.motif());
    }

    @PostMapping("/dossiers/{id}/classement-automatique")
    @PreAuthorize("hasAuthority('ARCHIVE_CLASSER')")
    public DossierDetail classerAutomatiquement(@PathVariable Long id) {
        return archiveService.classerAutomatiquement(id);
    }

    @PostMapping("/dossiers/{id}/sortie")
    @PreAuthorize("hasAuthority('ARCHIVE_MOUVEMENT')")
    public DossierDetail sortie(@PathVariable Long id, @Valid @RequestBody SortieRequest r) {
        return archiveService.sortie(id, r);
    }

    @PostMapping("/dossiers/{id}/retour")
    @PreAuthorize("hasAuthority('ARCHIVE_MOUVEMENT')")
    public DossierDetail retour(@PathVariable Long id, @Valid @RequestBody RetourRequest r) {
        return archiveService.retour(id, r.observations());
    }

    @PutMapping("/dossiers/{id}/observations")
    @PreAuthorize("hasAuthority('ARCHIVE_UPDATE')")
    public DossierDetail observations(@PathVariable Long id, @Valid @RequestBody ObservationsRequest r) {
        return archiveService.observations(id, r.observations());
    }

    @DeleteMapping("/dossiers/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_DELETE')")
    public MessageResponse supprimer(@PathVariable Long id, @Valid @RequestBody MotifRequest r) {
        archiveService.supprimer(id, r.motif());
        return new MessageResponse("Dossier d'archive envoyé à la corbeille");
    }

    // ---------------------------------------------------------------- Configuration des emplacements
    @GetMapping("/emplacements")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public List<BlocNoeud> arborescence() {
        return emplacementService.arborescence();
    }

    @GetMapping("/classeurs/{id}/contenu")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public List<ContenuClasseur> contenuClasseur(@PathVariable Long id) {
        return archiveService.contenuClasseur(id);
    }

    @PostMapping("/blocs")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerBloc(@Valid @RequestBody BlocRequest r) {
        emplacementService.enregistrerBloc(null, r);
        return new MessageResponse("Bloc créé");
    }

    @PutMapping("/blocs/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierBloc(@PathVariable Long id, @Valid @RequestBody BlocRequest r) {
        emplacementService.enregistrerBloc(id, r);
        return new MessageResponse("Bloc modifié");
    }

    @DeleteMapping("/blocs/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerBloc(@PathVariable Long id) {
        emplacementService.supprimerBloc(id);
        return new MessageResponse("Bloc supprimé");
    }

    @PostMapping("/magasins")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerMagasin(@Valid @RequestBody MagasinRequest r) {
        emplacementService.enregistrerMagasin(null, r);
        return new MessageResponse("Magasin créé");
    }

    @PutMapping("/magasins/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierMagasin(@PathVariable Long id, @Valid @RequestBody MagasinRequest r) {
        emplacementService.enregistrerMagasin(id, r);
        return new MessageResponse("Magasin modifié");
    }

    @DeleteMapping("/magasins/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerMagasin(@PathVariable Long id) {
        emplacementService.supprimerMagasin(id);
        return new MessageResponse("Magasin supprimé");
    }

    @PostMapping("/etageres")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerEtagere(@Valid @RequestBody EtagereRequest r) {
        emplacementService.enregistrerEtagere(null, r);
        return new MessageResponse("Étagère créée");
    }

    @PutMapping("/etageres/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierEtagere(@PathVariable Long id, @Valid @RequestBody EtagereRequest r) {
        emplacementService.enregistrerEtagere(id, r);
        return new MessageResponse("Étagère modifiée");
    }

    @DeleteMapping("/etageres/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerEtagere(@PathVariable Long id) {
        emplacementService.supprimerEtagere(id);
        return new MessageResponse("Étagère supprimée");
    }

    @PostMapping("/etageres/{id}/generer-classeurs")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse genererClasseurs(@PathVariable Long id, @Valid @RequestBody GenererClasseursRequest r) {
        int n = emplacementService.genererClasseurs(id, r);
        return new MessageResponse(n + " classeur(s) créé(s)");
    }

    @PostMapping("/classeurs")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerClasseur(@Valid @RequestBody ClasseurRequest r) {
        emplacementService.enregistrerClasseur(null, r);
        return new MessageResponse("Classeur créé");
    }

    @PutMapping("/classeurs/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierClasseur(@PathVariable Long id, @Valid @RequestBody ClasseurRequest r) {
        emplacementService.enregistrerClasseur(id, r);
        return new MessageResponse("Classeur modifié");
    }

    @DeleteMapping("/classeurs/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerClasseur(@PathVariable Long id) {
        emplacementService.supprimerClasseur(id);
        return new MessageResponse("Classeur supprimé");
    }

    // ---------------------------------------------------------------- Divisions (fiches parcellaires)
    @GetMapping("/divisions")
    @PreAuthorize("hasAuthority('ARCHIVE_VIEW')")
    public List<DivisionResponse> divisions() {
        return emplacementService.divisions();
    }

    @PostMapping("/divisions")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse creerDivision(@Valid @RequestBody DivisionRequest r) {
        emplacementService.enregistrerDivision(null, r);
        return new MessageResponse("Division créée");
    }

    @PutMapping("/divisions/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse modifierDivision(@PathVariable Long id, @Valid @RequestBody DivisionRequest r) {
        emplacementService.enregistrerDivision(id, r);
        return new MessageResponse("Division modifiée");
    }

    @DeleteMapping("/divisions/{id}")
    @PreAuthorize("hasAuthority('ARCHIVE_EMPLACEMENT_MANAGE')")
    public MessageResponse supprimerDivision(@PathVariable Long id) {
        emplacementService.supprimerDivision(id);
        return new MessageResponse("Division supprimée");
    }
}
