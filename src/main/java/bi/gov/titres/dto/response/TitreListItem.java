package bi.gov.titres.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TitreListItem(Long id, String numeroDossier, String proprietaire, String communeNom, String localite,
                            String volume, String folio, String numeroCadastral, String numeroPv, String statut,
                            String statutLibelle, BigDecimal superficieM2, String creePar, LocalDateTime creeLe,
                            boolean imprime, int nombreImpressions, String nature, String natureLibelle,
                            String ordreGeneral, String ordreSpecial) {
}
