package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LocaliteRequest(@NotNull Long communeId, Long zoneId, @NotBlank @Size(max = 150) String nom, Boolean actif) {
}
