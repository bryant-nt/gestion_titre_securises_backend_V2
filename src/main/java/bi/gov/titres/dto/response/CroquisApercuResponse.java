package bi.gov.titres.dto.response;

import bi.gov.titres.croquis.CroquisResultat;
import java.util.List;
import java.util.Map;

public record CroquisApercuResponse(String svg, double superficieM2, String superficieLettres, String superficieChiffres,
                                    double perimetreM, int echelle, List<CroquisResultat.Cote> cotes,
                                    List<CroquisResultat.SommetCalcule> sommets, List<String> erreurs,
                                    List<String> alertes, Map<String, String> contiguitesSuggerees, boolean valide) {
}
