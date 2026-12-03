package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EtagereRequest(@NotNull Long magasinId, @NotBlank @Size(max = 20) String code, @Size(max = 120) String libelle,
                             @Min(1) @Max(20) int nombreNiveaux, @Size(max = 500) String description, Boolean actif) {
}
