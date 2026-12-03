package bi.gov.titres.dto.response;

import java.time.LocalDateTime;

public record CorbeilleResponse(Long id, String entite, Long entiteId, String reference, String libelle,
                                String donnees, String motif, String supprimePar, LocalDateTime supprimeLe,
                                String statut, String traitePar, LocalDateTime traiteLe) {
}
