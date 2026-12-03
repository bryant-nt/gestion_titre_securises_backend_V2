package bi.gov.titres.dto.commun;

import bi.gov.titres.entity.enums.Civilite;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProprietaireDto(
        Long id,
        @NotNull(message = "La civilité est obligatoire") Civilite civilite,
        @NotBlank(message = "Le nom du propriétaire est obligatoire") @Size(max = 100) String nom,
        @Size(max = 100) String prenom,
        @Size(max = 150) String nomPere,
        @Size(max = 150) String nomMere,
        @Size(max = 20) String typePiece,
        @Size(max = 60) String numeroPiece,
        @Size(max = 100) String lieuDelivrancePiece) {
}
