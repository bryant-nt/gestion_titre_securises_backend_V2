package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record DocumentInfo(String nom, String contentType, Long taille, String lien, String checksumSha256,
                           int pages, LocalDateTime ajouteLe, String ajoutePar) {
}
