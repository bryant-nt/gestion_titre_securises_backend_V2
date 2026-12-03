package bi.gov.titres.dto.response;

import java.util.Map;

/** Rapport « qui a fait quoi » : nombre d'actions par type pour chaque utilisateur. */
public record ActiviteUtilisateurResponse(String username, long total, Map<String, Long> actions) {
}
