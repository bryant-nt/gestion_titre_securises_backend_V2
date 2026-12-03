package bi.gov.titres.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// =====================================================================
//  Dossiers
// =====================================================================
public record DossierItem(Long id, String cote, String intitule, String proprietaire, String numeroCadastral,
                          String communeNom, String localite, String volume, String folio, String numeroDossierTitre,
                          Long titreId, String statut, String statutLibelle, String emplacement, Long classeurId,
                          long nombrePieces, LocalDateTime creeLe, String emprunteur, LocalDate retourPrevu, boolean enRetard,
                          /** Duplicata et fiches rangés à part, avec leur emplacement. */
                          List<ElementResume> elements) {
}
