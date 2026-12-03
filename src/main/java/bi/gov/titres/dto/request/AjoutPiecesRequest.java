package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AjoutPiecesRequest(@NotNull List<Long> documentIds) {
}
