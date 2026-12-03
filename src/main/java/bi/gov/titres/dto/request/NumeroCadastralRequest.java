package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Size;

public record NumeroCadastralRequest(@Size(max = 10) String numeroCadastral) {
}
