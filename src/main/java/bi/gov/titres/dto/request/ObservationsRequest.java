package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Size;

public record ObservationsRequest(@Size(max = 1000) String observations) {
}
