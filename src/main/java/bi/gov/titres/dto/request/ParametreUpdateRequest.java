package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ParametreUpdateRequest(@NotBlank String cle, String valeur) {
}
