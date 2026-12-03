package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String titre, String message, String type, String lien,
                                   boolean lu, LocalDateTime creeLe) {
}
