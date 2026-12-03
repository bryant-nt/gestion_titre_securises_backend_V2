package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motif obligatoire (suppression, rejet, réimpression...). */
public record MotifRequest(
        @NotBlank(message = "Le motif est obligatoire")
        @Size(min = 5, max = 1000, message = "Le motif doit contenir entre 5 et 1000 caractères")
        String motif) {
}
