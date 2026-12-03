package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record ElementResponse(Long id, String type, String typeLibelle, String vocation, String regleTri, String statut,
                              String statutLibelle, Long divisionId, String divisionCode, String divisionLibelle,
                              Emplacement emplacement, String emplacementCourt, LocalDateTime classeLe, String classePar,
                              String observations, Long pieceId) {
}
