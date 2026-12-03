package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClassementRequest(@NotNull Long classeurId, @Size(max = 500) String motif) {
}
