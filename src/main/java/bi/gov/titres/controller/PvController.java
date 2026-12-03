package bi.gov.titres.controller;

import bi.gov.titres.dto.request.LocaliteRequest;
import bi.gov.titres.dto.request.MotifRequest;
import bi.gov.titres.dto.request.NumeroCadastralRequest;
import bi.gov.titres.dto.request.PvRequest;
import bi.gov.titres.dto.request.SecteurRequest;
import bi.gov.titres.dto.request.SerieSecteursRequest;
import bi.gov.titres.dto.response.CommuneResume;
import bi.gov.titres.dto.response.CroquisApercuResponse;
import bi.gov.titres.dto.response.LocaliteResponse;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.PvListItem;
import bi.gov.titres.dto.response.PvResponse;
import bi.gov.titres.dto.response.SecteurResponse;
import bi.gov.titres.dto.response.StatistiquesPv;
import bi.gov.titres.entity.PvBornage;
import bi.gov.titres.entity.enums.MilieuCadastral;
import bi.gov.titres.service.PvConfigService;
import bi.gov.titres.service.PvService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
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

/** Module « Archives cadastrales » : PV d'arpentage et de bornage classés par localisation géographique. */
@Tag(name = "Archives cadastrales (PV d'arpentage et de bornage)")
@RestController
@RequestMapping("/api/pv")
@RequiredArgsConstructor
public class PvController {

    private final PvService pvService;
    private final PvConfigService configService;

    // ---- Consultation : province › commune › milieu › division / code / centre
    @GetMapping("/statistiques")
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public StatistiquesPv statistiques() {
        return configService.statistiques();
    }

    @GetMapping("/provinces/{provinceId}/communes")
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public List<CommuneResume> communes(@PathVariable Long provinceId) {
        return configService.communes(provinceId);
    }

    @PutMapping("/communes/{communeId}/numero-cadastral")
    @PreAuthorize("hasAuthority('PV_CONFIG')")
    public CommuneResume numeroCadastral(@PathVariable Long communeId, @Valid @RequestBody NumeroCadastralRequest req) {
        return configService.numeroCadastral(communeId, req);
    }

    // ---- Divisions / codes / centres
    @GetMapping("/secteurs")
    @PreAuthorize("hasAnyAuthority('PV_VIEW','PV_MANAGE','PV_CONFIG')")
    public List<SecteurResponse> secteurs(@RequestParam Long communeId, @RequestParam(required = false) MilieuCadastral milieu) {
        return configService.secteurs(communeId, milieu);
    }

    @PostMapping("/secteurs")
    @PreAuthorize("hasAuthority('PV_CONFIG')")
    public SecteurResponse creerSecteur(@Valid @RequestBody SecteurRequest req) {
        return configService.creerSecteur(req);
    }

    @PostMapping("/secteurs/serie")
    @PreAuthorize("hasAuthority('PV_CONFIG')")
    public List<SecteurResponse> creerSerie(@Valid @RequestBody SerieSecteursRequest req) {
        return configService.creerSerie(req);
    }

    @PutMapping("/secteurs/{id}")
    @PreAuthorize("hasAuthority('PV_CONFIG')")
    public SecteurResponse modifierSecteur(@PathVariable Long id, @Valid @RequestBody SecteurRequest req) {
        return configService.modifierSecteur(id, req);
    }

    @DeleteMapping("/secteurs/{id}")
    @PreAuthorize("hasAuthority('PV_CONFIG')")
    public MessageResponse supprimerSecteur(@PathVariable Long id) {
        configService.supprimerSecteur(id);
        return MessageResponse.of("Classement supprimé");
    }

    // ---- Localités
    @GetMapping("/localites")
    @PreAuthorize("hasAnyAuthority('PV_VIEW','PV_MANAGE','PV_CONFIG')")
    public List<LocaliteResponse> localites(@RequestParam Long communeId) {
        return configService.localites(communeId);
    }

    @PostMapping("/localites")
    @PreAuthorize("hasAnyAuthority('PV_CONFIG','PV_MANAGE')")
    public LocaliteResponse creerLocalite(@Valid @RequestBody LocaliteRequest req) {
        return configService.creerLocalite(req);
    }

    @PutMapping("/localites/{id}")
    @PreAuthorize("hasAuthority('PV_CONFIG')")
    public LocaliteResponse modifierLocalite(@PathVariable Long id, @Valid @RequestBody LocaliteRequest req) {
        return configService.modifierLocalite(id, req);
    }

    @DeleteMapping("/localites/{id}")
    @PreAuthorize("hasAuthority('PV_CONFIG')")
    public MessageResponse supprimerLocalite(@PathVariable Long id) {
        configService.supprimerLocalite(id);
        return MessageResponse.of("Localité supprimée");
    }

    // ---- PV
    @GetMapping
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public PageResponse<PvListItem> rechercher(@RequestParam(required = false) Long provinceId,
                                               @RequestParam(required = false) Long communeId,
                                               @RequestParam(required = false) MilieuCadastral milieu,
                                               @RequestParam(required = false) Long secteurId,
                                               @RequestParam(required = false) Long localiteId,
                                               @RequestParam(required = false) String q,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "24") int size) {
        return pvService.rechercher(provinceId, communeId, milieu, secteurId, localiteId, q, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public PvResponse detail(@PathVariable Long id) {
        return pvService.detail(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PV_MANAGE')")
    public PvResponse creer(@Valid @RequestBody PvRequest req) {
        return pvService.creer(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PV_MANAGE')")
    public PvResponse modifier(@PathVariable Long id, @Valid @RequestBody PvRequest req) {
        return pvService.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PV_MANAGE')")
    public MessageResponse supprimer(@PathVariable Long id, @Valid @RequestBody MotifRequest req) {
        pvService.supprimer(id, req.motif());
        return MessageResponse.of("PV supprimé");
    }

    // ---- PV numérisé
    @PostMapping(value = "/{id}/document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('PV_MANAGE')")
    public PvResponse televerserDocument(@PathVariable Long id, @RequestParam("fichier") MultipartFile fichier) {
        return pvService.televerserDocument(id, fichier);
    }

    @DeleteMapping("/{id}/document")
    @PreAuthorize("hasAuthority('PV_MANAGE')")
    public PvResponse retirerDocument(@PathVariable Long id) {
        return pvService.retirerDocument(id);
    }

    @GetMapping("/{id}/document")
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public ResponseEntity<byte[]> document(@PathVariable Long id) {
        PvBornage p = pvService.avecDocument(id);
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.parseMediaType(p.getDocumentType() == null ? "application/octet-stream" : p.getDocumentType()));
        h.setContentDisposition(ContentDisposition.inline().filename(p.getDocumentNom(), StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(h).body(pvService.fichierDocument(p));
    }

    @GetMapping("/{id}/document/pages/{n}")
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public ResponseEntity<byte[]> page(@PathVariable Long id, @PathVariable int n) {
        PvBornage p = pvService.avecDocument(id);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePrivate())
                .body(pvService.pageDocument(p, n));
    }

    // ---- Croquis
    @PostMapping(value = "/{id}/croquis-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('PV_MANAGE')")
    public PvResponse televerserCroquis(@PathVariable Long id, @RequestParam("fichier") MultipartFile fichier) {
        return pvService.televerserCroquis(id, fichier);
    }

    @DeleteMapping("/{id}/croquis-image")
    @PreAuthorize("hasAuthority('PV_MANAGE')")
    public PvResponse retirerCroquis(@PathVariable Long id) {
        return pvService.retirerCroquis(id);
    }

    @GetMapping("/{id}/croquis-image")
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public ResponseEntity<byte[]> imageCroquis(@PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noCache())
                .body(pvService.imageCroquis(id));
    }

    @GetMapping("/{id}/croquis")
    @PreAuthorize("hasAuthority('PV_VIEW')")
    public CroquisApercuResponse croquis(@PathVariable Long id) {
        return pvService.croquis(id);
    }
}
