package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record ParametreResponse(Long id, String cle, String valeur, String libelle, String groupe, String type,
                                LocalDateTime modifieLe, String modifiePar) {
}
