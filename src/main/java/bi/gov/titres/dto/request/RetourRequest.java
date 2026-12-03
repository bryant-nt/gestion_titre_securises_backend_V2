package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Size;

public record RetourRequest(@Size(max = 500) String observations) {
}
