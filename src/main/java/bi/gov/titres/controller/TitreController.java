package bi.gov.titres.controller;

import bi.gov.titres.dto.request.MotifRequest;
import bi.gov.titres.dto.request.TitreRequest;
import bi.gov.titres.dto.response.CroquisApercuResponse;
import bi.gov.titres.dto.response.DemandeReimpressionResponse;
import bi.gov.titres.dto.response.DocumentResponse;
import bi.gov.titres.dto.response.HistoriqueResponse;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.TextesApercuResponse;
import bi.gov.titres.dto.response.TitreListItem;
import bi.gov.titres.dto.response.TitreResponse;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.service.AuditService;
import bi.gov.titres.service.CroquisImageService;
import bi.gov.titres.service.DocumentService;
import bi.gov.titres.service.ImpressionService;
import bi.gov.titres.service.TitreService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Titres fonciers")
@RestController
@RequestMapping("/api/titres")
@RequiredArgsConstructor
public class TitreController {

    private final TitreService titreService;
    private final CroquisImageService croquisImageService;
    private final ImpressionService impressionService;
    private final DocumentService documentService;
    private final AuditService auditService;
    private final bi.gov.titres.service.LivreFoncierService livreFoncierService;

    @GetMapping
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public PageResponse<TitreListItem> rechercher(@RequestParam(required = false) String q,
                                                  @RequestParam(required = false) StatutTitre statut,
                                                  @RequestParam(required = false) Long communeId,
                                                  @RequestParam(defaultValue = "false") boolean mesTitres,
                                                  @RequestParam(required = false) bi.gov.titres.entity.enums.NatureTitre nature,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return titreService.rechercher(q, statut, communeId, mesTitres, nature, page, size);
    }

    /** Volume et folio proposés pour une première délivrance (paramètres du livre foncier). */
    @GetMapping("/livre/prochain")
    @PreAuthorize("hasAnyAuthority('TITRE_CREATE','TITRE_UPDATE')")
    public bi.gov.titres.service.LivreFoncierService.Position prochainFolio() {
        return livreFoncierService.prochain();
    }

    /** Volumes du livre foncier avec le nombre de titres inscrits. */
    @GetMapping("/livre/volumes")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public List<bi.gov.titres.service.LivreFoncierService.VolumeResume> volumes() {
        return livreFoncierService.volumes();
    }

    /** Titres inscrits dans un volume, rangés par folio. */
    @GetMapping("/livre/volume")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public bi.gov.titres.service.LivreFoncierService.VolumeDetail volume(@RequestParam String volume) {
        return livreFoncierService.volume(volume);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public TitreResponse obtenir(@PathVariable Long id) {
        return titreService.obtenir(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('TITRE_CREATE')")
    public TitreResponse creer(@Valid @RequestBody TitreRequest req) {
        return titreService.creer(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('TITRE_UPDATE')")
    public TitreResponse modifier(@PathVariable Long id, @Valid @RequestBody TitreRequest req) {
        return titreService.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('TITRE_DELETE')")
    public MessageResponse supprimer(@PathVariable Long id, @Valid @RequestBody MotifRequest req) {
        titreService.supprimer(id, req.motif());
        return MessageResponse.of("Titre envoyé à la corbeille");
    }

    // ---- Circuit de validation
    @PostMapping("/{id}/soumettre")
    @PreAuthorize("hasAuthority('TITRE_SUBMIT')")
    public TitreResponse soumettre(@PathVariable Long id) {
        return titreService.soumettre(id);
    }

    @PostMapping("/{id}/verifier")
    @PreAuthorize("hasAuthority('TITRE_VERIFY')")
    public TitreResponse verifier(@PathVariable Long id) {
        return titreService.verifier(id);
    }

    @PostMapping("/{id}/valider")
    @PreAuthorize("hasAuthority('TITRE_VALIDATE')")
    public TitreResponse valider(@PathVariable Long id) {
        return titreService.valider(id);
    }

    @PostMapping("/{id}/rejeter")
    @PreAuthorize("hasAnyAuthority('TITRE_VERIFY','TITRE_VALIDATE')")
    public TitreResponse rejeter(@PathVariable Long id, @Valid @RequestBody MotifRequest req) {
        return titreService.rejeter(id, req.motif());
    }

    // ---- Croquis, textes, historique
    @GetMapping("/{id}/croquis")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public CroquisApercuResponse croquis(@PathVariable Long id) {
        return titreService.croquis(id);
    }

    /** Image du croquis choisie dans le répertoire de l'utilisateur (JPEG, PNG, TIFF ou PDF). */
    @PostMapping(value = "/{id}/croquis-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('TITRE_UPDATE')")
    public TitreResponse televerserCroquis(@PathVariable Long id, @RequestParam("fichier") MultipartFile fichier) {
        return croquisImageService.televerser(id, fichier);
    }

    @GetMapping("/{id}/croquis-image")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public ResponseEntity<byte[]> imageCroquis(@PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(croquisImageService.image(id));
    }

    @DeleteMapping("/{id}/croquis-image")
    @PreAuthorize("hasAuthority('TITRE_UPDATE')")
    public TitreResponse retirerCroquis(@PathVariable Long id) {
        return croquisImageService.retirer(id);
    }

    @GetMapping("/{id}/textes")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public TextesApercuResponse textes(@PathVariable Long id) {
        return titreService.textes(id);
    }

    @GetMapping("/{id}/historique")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public HistoriqueResponse historique(@PathVariable Long id) {
        return titreService.historique(id);
    }

    // ---- Aperçu et impression
    @GetMapping("/{id}/apercu")
    @PreAuthorize("hasAuthority('TITRE_VIEW')")
    public ResponseEntity<byte[]> apercu(@PathVariable Long id,
                                         @RequestParam(defaultValue = "ORIGINAL") bi.gov.titres.entity.enums.TypeTitre exemplaire) {
        ImpressionService.PdfGenere pdf = impressionService.apercu(id, exemplaire);
        auditService.log(ActionAudit.APERCU, TitreService.ENTITE, id, null, "Aperçu PDF du titre consulté");
        return pdf(pdf, true);
    }

    @PostMapping("/{id}/imprimer")
    @PreAuthorize("hasAuthority('TITRE_PRINT')")
    public ResponseEntity<byte[]> imprimer(@PathVariable Long id,
                                           @RequestParam(defaultValue = "ORIGINAL") bi.gov.titres.entity.enums.TypeTitre exemplaire) {
        return pdf(impressionService.imprimer(id, exemplaire), true);
    }

    @PostMapping("/{id}/demandes-reimpression")
    @PreAuthorize("hasAuthority('REIMPRESSION_REQUEST')")
    public DemandeReimpressionResponse demanderReimpression(@PathVariable Long id, @Valid @RequestBody MotifRequest req,
                                                            @RequestParam(defaultValue = "ORIGINAL") bi.gov.titres.entity.enums.TypeTitre exemplaire) {
        return impressionService.demander(id, req.motif(), exemplaire);
    }

    // ---- Documents scannés
    @GetMapping("/{id}/documents")
    @PreAuthorize("hasAuthority('DOCUMENT_VIEW')")
    public List<DocumentResponse> documents(@PathVariable Long id) {
        return documentService.lister(id);
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('DOCUMENT_UPLOAD')")
    public DocumentResponse televerser(@PathVariable Long id, @RequestParam String type,
                                       @RequestParam("fichier") MultipartFile fichier) {
        return documentService.televerser(id, type, fichier);
    }

    private static ResponseEntity<byte[]> pdf(ImpressionService.PdfGenere pdf, boolean inline) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_PDF);
        h.setContentDisposition((inline ? ContentDisposition.inline() : ContentDisposition.attachment()).filename(pdf.nomFichier()).build());
        h.setCacheControl("no-store");
        if (pdf.numeroSerie() != null) h.add("X-Numero-Serie", pdf.numeroSerie());
        return ResponseEntity.ok().headers(h).body(pdf.contenu());
    }
}
