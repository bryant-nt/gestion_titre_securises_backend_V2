package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record SessionResponse(String id, Long utilisateurId, String username, String nomComplet, String adresseIp,
                              String userAgent, LocalDateTime creeLe, LocalDateTime derniereActivite,
                              LocalDateTime expireLe, boolean sessionCourante) {
}
