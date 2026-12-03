package bi.gov.titres.dto.response;

import bi.gov.titres.entity.enums.MilieuCadastral;

// =====================================================================
//  Consultation : province › commune › milieu › division / code / centre
// =====================================================================
public record MilieuInfo(MilieuCadastral code, String libelle, String libelleClassement, String description) {
}
