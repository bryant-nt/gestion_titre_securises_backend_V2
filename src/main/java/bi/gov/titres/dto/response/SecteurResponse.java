package bi.gov.titres.dto.response;

import bi.gov.titres.entity.enums.MilieuCadastral;

public record SecteurResponse(Long id, Long communeId, String communeNom, MilieuCadastral milieu, String milieuLibelle,
                              String code, String libelle, String description, int ordre, boolean actif, long nombrePv) {
}
