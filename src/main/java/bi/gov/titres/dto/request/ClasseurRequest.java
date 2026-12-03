package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClasseurRequest(@NotNull Long etagereId, @NotBlank @Size(max = 60) String code, @Min(1) @Max(20) int niveau,
                              @Min(1) @Max(200) int rang, @Min(1) @Max(5000) int capacite, @Size(max = 120) String libelle,
                              Long divisionId, Boolean actif) {
}
