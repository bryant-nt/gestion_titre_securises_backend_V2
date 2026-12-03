package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record SortieRequest(@NotBlank @Size(max = 150) String emprunteur, @Size(max = 150) String service,
                            @NotBlank @Size(max = 500) String motif, LocalDate retourPrevu) {
}
