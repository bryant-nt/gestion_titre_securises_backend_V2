package bi.gov.titres.dto.request;

import bi.gov.titres.entity.enums.TypeElementArchive;
import jakarta.validation.constraints.NotNull;

public record ElementAjoutRequest(@NotNull TypeElementArchive type) {
}
