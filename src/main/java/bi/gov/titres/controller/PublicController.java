package bi.gov.titres.controller;

import bi.gov.titres.dto.response.VerificationResponse;
import bi.gov.titres.service.ImpressionService;
import bi.gov.titres.service.ParametreService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Routes sans authentification : vérification d'un titre par QR code, informations d'affichage. */
@Tag(name = "Public")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final ImpressionService impressionService;
    private final ParametreService parametreService;

    @GetMapping("/verification/{code}")
    public VerificationResponse verifier(@PathVariable String code) {
        return impressionService.verifier(code);
    }

    @GetMapping("/infos")
    public Map<String, String> infos() {
        return Map.of(
                "application", parametreService.get("NOM_APPLICATION", "SITFS"),
                "institution", parametreService.get("NOM_INSTITUTION", ""),
                "equipeProjet", parametreService.get("EQUIPE_PROJET", ""),
                "version", "1.0.0");
    }
}
