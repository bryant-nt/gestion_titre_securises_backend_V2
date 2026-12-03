package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** numeroCadastral : numéro de la commune utilisé dans le classement cadastral (ex. « 01 » → 01/Kayanza). */
public record CommuneRequest(@NotNull Long provinceId, @NotBlank String code, @NotBlank String nom, Boolean actif,
                             @Size(max = 10) String numeroCadastral) {
}
