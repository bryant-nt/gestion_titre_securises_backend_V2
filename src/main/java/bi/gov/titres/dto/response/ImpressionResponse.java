package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record ImpressionResponse(Long id, Long titreId, String numeroDossier, String numeroSerie,
                                 String codeVerification, String typeImpression, int numeroOrdre, boolean valide,
                                 String imprimePar, LocalDateTime imprimeLe, String adresseIp, Long demandeId,
                                 String exemplaire) {
}
