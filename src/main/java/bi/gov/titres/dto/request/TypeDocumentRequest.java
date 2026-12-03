package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TypeDocumentRequest(
        @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Za-z0-9_ -]+", message = "Code : lettres, chiffres et _ uniquement") String code,
        @NotBlank @Size(max = 120) String libelle,
        @Size(max = 40) String icone,
        @Size(max = 500) String description,
        @Min(0) @Max(9999) Integer ordre,
        Boolean actif,
        Boolean ajoutManuel) {
}
