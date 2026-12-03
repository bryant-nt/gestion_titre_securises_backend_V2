package bi.gov.titres.dto.response;

import bi.gov.titres.entity.enums.MilieuCadastral;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PvListItem(Long id, String numeroPv, String numeroCadastral, String demandeur, String situationParcelle,
                         Long provinceId, String provinceNom, Long communeId, String communeNom, String libelleCommune,
                         MilieuCadastral milieu, String milieuLibelle, Long secteurId, String secteurCode,
                         String secteurLibelle, String localiteNom, String zoneNom, LocalDate dateBornage,
                         String superficie, String geometreNom, boolean aDocument, boolean aCroquis,
                         LocalDateTime creeLe) {
}
