package bi.gov.titres.dto.response;

import java.util.List;

public record RoleResponse(Long id, String code, String libelle, String description, boolean systeme,
                           long nombreUtilisateurs, List<PermissionResponse> permissions) {
}
