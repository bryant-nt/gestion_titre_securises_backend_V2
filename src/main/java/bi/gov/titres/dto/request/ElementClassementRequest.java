package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ElementClassementRequest(@NotNull Long classeurId, Long divisionId, @Size(max = 500) String motif) {
}
