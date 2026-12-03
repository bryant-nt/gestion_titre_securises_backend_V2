package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Versement : documentIds vide ou absent = tout le dossier. */
public record VersementRequest(@NotNull Long titreId, List<Long> documentIds) {
}
