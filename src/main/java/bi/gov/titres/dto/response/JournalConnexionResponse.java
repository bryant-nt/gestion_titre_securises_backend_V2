package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record JournalConnexionResponse(Long id, String username, String typeEvenement, boolean succes, String motif,
                                       String adresseIp, String userAgent, LocalDateTime dateEvenement) {
}
