package bi.gov.titres.dto.request;

import bi.gov.titres.dto.commun.BorneDto;
import bi.gov.titres.dto.commun.ConstructionDto;
import java.math.BigDecimal;
import java.util.List;

public record CroquisApercuRequest(List<BorneDto> bornes, List<ConstructionDto> constructions, Integer echelleForcee,
                                   Boolean afficherLongueurs, Boolean afficherNumeros, BigDecimal superficieOfficielleM2) {
}
