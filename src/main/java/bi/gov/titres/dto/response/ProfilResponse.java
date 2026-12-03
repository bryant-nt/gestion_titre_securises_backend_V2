package bi.gov.titres.dto.response;

import java.time.LocalDateTime;
import java.util.Set;

public record ProfilResponse(Long id, String username, String nom, String prenom, String nomComplet,
                             String email, String fonction, String role, String roleLibelle,
                             Set<String> permissions, boolean doitChangerMdp, LocalDateTime derniereConnexion) {
}
