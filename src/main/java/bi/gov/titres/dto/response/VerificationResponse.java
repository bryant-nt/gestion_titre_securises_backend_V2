package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

/** Réponse publique au scan du QR code : informations minimales. */
public record VerificationResponse(boolean authentique, String message, String numeroSerie, String numeroDossier,
                                   String volume, String folio, String numeroCadastral, String commune,
                                   String localite, String titulaire, String superficie, LocalDateTime imprimeLe,
                                   String typeImpression, String exemplaire) {
}
