package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record DemandeReimpressionResponse(Long id, Long titreId, String numeroDossier, String proprietaire,
                                          String demandeur, String motif, String statut, LocalDateTime dateDemande,
                                          String traitePar, LocalDateTime dateTraitement, String commentaire,
                                          String exemplaire) {
}
