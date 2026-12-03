package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record ModeleTexteResponse(Long id, String code, String libelle, String categorie, String contenu,
                                  String description, boolean actif, int versionModele, LocalDateTime modifieLe,
                                  String modifiePar, boolean systeme) {
}
