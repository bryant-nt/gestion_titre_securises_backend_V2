package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UtilisateurRequest(
        @Size(max = 40) String matricule,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 100) String nom,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 100) String prenom,
        @NotBlank(message = "Le nom d'utilisateur est obligatoire")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{3,60}$", message = "Nom d'utilisateur : 3 à 60 caractères (lettres, chiffres, . _ -)")
        String username,
        @Email(message = "Email invalide") @Size(max = 150) String email,
        @Size(max = 30) String telephone,
        @Size(max = 120) String fonction,
        @NotNull(message = "Le rôle est obligatoire") Long roleId,
        /** Obligatoire à la création, ignoré en modification */
        String motDePasse,
        Boolean actif) {
}
