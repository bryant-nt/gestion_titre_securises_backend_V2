package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ReinitialiserMotDePasseRequest(@NotBlank(message = "Le nouveau mot de passe est obligatoire") String nouveauMotDePasse) {
}
