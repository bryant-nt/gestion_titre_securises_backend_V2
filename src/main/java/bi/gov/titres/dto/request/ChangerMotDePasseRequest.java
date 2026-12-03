package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ChangerMotDePasseRequest(
        @NotBlank(message = "L'ancien mot de passe est obligatoire") String ancienMotDePasse,
        @NotBlank(message = "Le nouveau mot de passe est obligatoire") String nouveauMotDePasse,
        @NotBlank(message = "La confirmation est obligatoire") String confirmation) {
}
