package bi.gov.titres.dto.request;

import bi.gov.titres.entity.enums.MilieuCadastral;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// =====================================================================
//  Paramétrage : divisions / codes / centres, localités
// =====================================================================
public record SecteurRequest(@NotNull Long communeId, @NotNull MilieuCadastral milieu,
                             @NotBlank @Size(max = 30) String code, @Size(max = 150) String libelle,
                             @Size(max = 500) String description, Integer ordre, Boolean actif) {
}
