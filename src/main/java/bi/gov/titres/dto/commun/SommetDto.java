package bi.gov.titres.dto.commun;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// =====================================================================
//  PV d'arpentage et de bornage
// =====================================================================
public record SommetDto(Long id, @NotBlank @Size(max = 10) String numero, @Size(max = 100) String description,
                        BigDecimal longueur, BigDecimal angle, BigDecimal x, BigDecimal y,
                        @Size(max = 150) String voisin) {
}
