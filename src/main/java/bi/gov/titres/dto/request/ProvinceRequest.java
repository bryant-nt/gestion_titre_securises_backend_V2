package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ProvinceRequest(@NotBlank String code, @NotBlank String nom) {
}
