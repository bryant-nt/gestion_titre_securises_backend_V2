package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record DocumentResponse(Long id, Long titreId, String typeDocument, String nomOriginal, String contentType,
                               Long taille, String checksumSha256, int pages, LocalDateTime creeLe, String creePar,
                               /** Lien du fichier sur le serveur, ex. documents-scannes/TF-2026-000001/ANCIEN_TITRE_20261128-142501_a1b2c3d4.pdf */
                               String lien) {
}
