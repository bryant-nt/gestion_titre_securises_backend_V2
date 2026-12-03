package bi.gov.titres.controller;

import bi.gov.titres.dto.response.ActiviteUtilisateurResponse;
import bi.gov.titres.dto.response.JournalAuditResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.TableauDeBordResponse;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeImpression;
import bi.gov.titres.service.RapportService;
import bi.gov.titres.service.StatistiqueService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Statistiques et rapports")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RapportController {

    private final StatistiqueService statistiqueService;
    private final RapportService rapportService;

    @GetMapping("/statistiques/tableau-de-bord")
    @PreAuthorize("hasAuthority('DASHBOARD_VIEW')")
    public TableauDeBordResponse tableauDeBord() {
        return statistiqueService.tableauDeBord();
    }

    @GetMapping("/rapports/audit")
    @PreAuthorize("hasAuthority('AUDIT_VIEW')")
    public PageResponse<JournalAuditResponse> audit(@RequestParam(required = false) String username,
                                                    @RequestParam(required = false) ActionAudit action,
                                                    @RequestParam(required = false) String entite,
                                                    @RequestParam(required = false) String reference,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return rapportService.audit(username, action, entite, reference, debut, fin, page, size);
    }

    @GetMapping("/rapports/audit/export")
    @PreAuthorize("hasAuthority('AUDIT_VIEW')")
    public ResponseEntity<byte[]> exportAudit(@RequestParam(required = false) String username,
                                              @RequestParam(required = false) ActionAudit action,
                                              @RequestParam(required = false) String entite,
                                              @RequestParam(required = false) String reference,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return csv(rapportService.exportAudit(username, action, entite, reference, debut, fin), "journal-audit");
    }

    @GetMapping("/rapports/activite-utilisateurs")
    @PreAuthorize("hasAnyAuthority('RAPPORT_VIEW','AUDIT_VIEW')")
    public List<ActiviteUtilisateurResponse> activite(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return rapportService.activite(debut, fin);
    }

    @GetMapping("/rapports/impressions/export")
    @PreAuthorize("hasAnyAuthority('RAPPORT_VIEW','IMPRESSION_VIEW')")
    public ResponseEntity<byte[]> exportImpressions(@RequestParam(required = false) TypeImpression type,
                                                    @RequestParam(required = false) String q,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return csv(rapportService.exportImpressions(type, q, debut, fin), "registre-impressions");
    }

    @GetMapping("/rapports/titres/export")
    @PreAuthorize("hasAnyAuthority('RAPPORT_VIEW','TITRE_VIEW')")
    public ResponseEntity<byte[]> exportTitres(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) StatutTitre statut,
                                               @RequestParam(required = false) Long communeId) {
        return csv(rapportService.exportTitres(q, statut, communeId), "titres");
    }

    private static ResponseEntity<byte[]> csv(byte[] contenu, String nom) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8));
        h.setContentDisposition(ContentDisposition.attachment().filename(nom + "-" + LocalDate.now() + ".csv").build());
        return ResponseEntity.ok().headers(h).body(contenu);
    }
}
