package bi.gov.titres.dto.request;

import bi.gov.titres.entity.enums.VocationMagasin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MagasinRequest(@NotNull Long blocId, @NotBlank @Size(max = 20) String code, @Size(max = 120) String libelle,
                             VocationMagasin vocation, @Size(max = 500) String description, Boolean actif) {
}
