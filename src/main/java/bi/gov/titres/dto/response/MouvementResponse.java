package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record MouvementResponse(Long id, String type, String typeLibelle, String description, String emplacementAvant,
                                String emplacementApres, String effectuePar, LocalDateTime effectueLe) {
}
