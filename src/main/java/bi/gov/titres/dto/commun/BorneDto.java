package bi.gov.titres.dto.commun;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Sommet : le côté (longueur, voisin) va de ce sommet au suivant. */
public record BorneDto(
        Long id,
        @NotBlank(message = "Le numéro de la borne est obligatoire") @Size(max = 10) String numero,
        @NotNull(message = "La coordonnée X est obligatoire") BigDecimal x,
        @NotNull(message = "La coordonnée Y est obligatoire") BigDecimal y,
        String typeBorne,
        BigDecimal longueurDeclaree,
        BigDecimal angleDeclareGrades,
        @Size(max = 150) String voisin) {
}
