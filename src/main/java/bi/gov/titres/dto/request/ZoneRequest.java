package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ZoneRequest(@NotNull Long communeId, @Size(max = 20) String code, @NotBlank @Size(max = 100) String nom, Boolean actif) {
}
