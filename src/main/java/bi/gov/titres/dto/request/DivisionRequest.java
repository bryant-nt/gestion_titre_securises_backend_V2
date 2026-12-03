package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DivisionRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String libelle,
                              @Size(max = 500) String description, Boolean actif) {
}
