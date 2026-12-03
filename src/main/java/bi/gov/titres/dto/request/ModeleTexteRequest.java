package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ModeleTexteRequest(
        @NotBlank @Pattern(regexp = "^[A-Z0-9_]{3,60}$", message = "Code : majuscules, chiffres et _") String code,
        @NotBlank(message = "Le libellé est obligatoire") @Size(max = 150) String libelle,
        @NotBlank @Pattern(regexp = "RECTO|VERSO|ACTE_ORIGINE", message = "Catégorie : RECTO, VERSO ou ACTE_ORIGINE") String categorie,
        @NotBlank(message = "Le contenu est obligatoire") String contenu,
        @Size(max = 500) String description,
        Boolean actif) {
}
