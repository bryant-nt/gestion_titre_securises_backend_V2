package bi.gov.titres.controller;

import bi.gov.titres.dto.request.CommentaireRequest;
import bi.gov.titres.dto.request.MotifRequest;
import bi.gov.titres.dto.response.DemandeReimpressionResponse;
import bi.gov.titres.dto.response.ImpressionResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.entity.enums.StatutDemande;
import bi.gov.titres.entity.enums.TypeImpression;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.service.ImpressionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Impressions et réimpressions")
@RestController
@RequestMapping("/api/impressions")
@RequiredArgsConstructor
public class ImpressionController {

    private final ImpressionService impressionService;

    @GetMapping
    @PreAuthorize("hasAuthority('IMPRESSION_VIEW')")
    public PageResponse<ImpressionResponse> registre(@RequestParam(required = false) TypeImpression type,
                                                     @RequestParam(required = false) String q,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return impressionService.registre(type, q, debut, fin, page, size);
    }

    /** Les approbateurs voient toutes les demandes, les autres uniquement les leurs. */
    @GetMapping("/demandes")
    @PreAuthorize("hasAnyAuthority('REIMPRESSION_APPROVE','REIMPRESSION_REQUEST')")
    public PageResponse<DemandeReimpressionResponse> demandes(@RequestParam(required = false) StatutDemande statut,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        boolean miennes = !SecurityUtils.aPermission("REIMPRESSION_APPROVE");
        return impressionService.demandes(statut, miennes, page, size);
    }

    @PostMapping("/demandes/{id}/approuver")
    @PreAuthorize("hasAuthority('REIMPRESSION_APPROVE')")
    public DemandeReimpressionResponse approuver(@PathVariable Long id, @Valid @RequestBody(required = false) CommentaireRequest req) {
        return impressionService.approuver(id, req == null ? null : req.commentaire());
    }

    @PostMapping("/demandes/{id}/rejeter")
    @PreAuthorize("hasAuthority('REIMPRESSION_APPROVE')")
    public DemandeReimpressionResponse rejeter(@PathVariable Long id, @Valid @RequestBody MotifRequest req) {
        return impressionService.rejeter(id, req.motif());
    }
}
