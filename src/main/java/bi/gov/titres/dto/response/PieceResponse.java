package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record PieceResponse(Long id, Long documentId, String typeDocument, String nomOriginal, String contentType,
                            Long taille, int pages, String lien, String checksumSha256, LocalDateTime scanneLe,
                            String scannePar, LocalDateTime verseLe, String versePar) {
}
