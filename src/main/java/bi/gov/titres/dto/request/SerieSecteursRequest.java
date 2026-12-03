package bi.gov.titres.dto.request;

import bi.gov.titres.entity.enums.MilieuCadastral;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Crée d'un coup les divisions A, B, C… (milieu urbain) ou une série de codes. */
public record SerieSecteursRequest(@NotNull Long communeId, @NotNull MilieuCadastral milieu,
                                   @NotNull List<@NotBlank @Size(max = 30) String> codes) {
}
