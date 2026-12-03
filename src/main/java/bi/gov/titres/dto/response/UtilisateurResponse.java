package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record UtilisateurResponse(Long id, String matricule, String nom, String prenom, String nomComplet,
                                  String username, String email, String telephone, String fonction,
                                  Long roleId, String roleCode, String roleLibelle, boolean actif,
                                  boolean verrouille, boolean doitChangerMdp, LocalDateTime derniereConnexion,
                                  LocalDateTime creeLe, String creePar) {
}
