package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record JournalAuditResponse(Long id, String username, String action, String entite, Long entiteId,
                                   String reference, String description, String anciennesValeurs,
                                   String nouvellesValeurs, String adresseIp, LocalDateTime dateAction) {
}
