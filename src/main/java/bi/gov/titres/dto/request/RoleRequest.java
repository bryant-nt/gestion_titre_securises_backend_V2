package bi.gov.titres.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record RoleRequest(
        @NotBlank @Pattern(regexp = "^[A-Z_]{3,40}$", message = "Code : majuscules et _ (3 à 40)") String code,
        @NotBlank(message = "Le libellé est obligatoire") @Size(max = 100) String libelle,
        @Size(max = 255) String description,
        Set<Long> permissionIds) {
}
