package bi.gov.titres.controller;

import bi.gov.titres.dto.request.CroquisApercuRequest;
import bi.gov.titres.dto.response.CroquisApercuResponse;
import bi.gov.titres.service.CroquisService;
import bi.gov.titres.service.TexteTitreService;
import bi.gov.titres.util.Lettres;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Outils : croquis et lettres")
@RestController
@RequestMapping("/api/outils")
@RequiredArgsConstructor
public class CroquisController {

    private final CroquisService croquisService;

    /** Aperçu instantané du croquis pendant la saisie des coordonnées. */
    @PostMapping("/croquis/apercu")
    @PreAuthorize("hasAnyAuthority('TITRE_CREATE','TITRE_UPDATE','TITRE_VIEW','PV_VIEW','PV_MANAGE')")
    public CroquisApercuResponse apercu(@RequestBody CroquisApercuRequest req) {
        return croquisService.apercu(req);
    }

    @GetMapping("/lettres/date")
    public Map<String, String> date(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Map.of("complet", Lettres.date(date), "jourMois", Lettres.jourMois(date),
                "annee", Lettres.anneeApresDeuxMille(date));
    }

    @GetMapping("/lettres/superficie")
    public Map<String, String> superficie(@RequestParam BigDecimal m2) {
        return Map.of("lettres", Lettres.superficieEnLettres(m2), "chiffres", Lettres.superficieEnChiffres(m2));
    }

    @GetMapping("/variables-modeles")
    @PreAuthorize("hasAuthority('MODELE_VIEW')")
    public Map<String, String> variables() {
        return TexteTitreService.VARIABLES;
    }
}
