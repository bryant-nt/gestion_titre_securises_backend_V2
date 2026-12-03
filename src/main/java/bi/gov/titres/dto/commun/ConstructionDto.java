package bi.gov.titres.dto.commun;

import bi.gov.titres.entity.enums.Remplissage;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Construction dessinée dans le croquis : liste de points [x, y]. */
public record ConstructionDto(
        Long id,
        @Size(max = 150) String libelle,
        Remplissage remplissage,
        @NotNull @Size(min = 3, message = "Une construction doit avoir au moins 3 points") List<List<Double>> points) {
}
