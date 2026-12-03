package bi.gov.titres.dto.response;

import bi.gov.titres.entity.enums.MilieuCadastral;
import java.util.Map;

public record CommuneResume(Long id, String code, String nom, String numeroCadastral, String libelleCadastral,
                            boolean actif, Long provinceId, String provinceNom, long nombrePv,
                            Map<MilieuCadastral, Long> parMilieu) {
}
