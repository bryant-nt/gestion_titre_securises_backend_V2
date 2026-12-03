package bi.gov.titres.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record DossierDetail(DossierItem dossier, Emplacement emplacement, String serviceEmprunteur, String motifSortie,
                            LocalDateTime dateSortie, String observations, String creePar,
                            List<PieceResponse> pieces, List<MouvementResponse> mouvements,
                            /** Fiche d'indexation du titre, affichée en face des documents. */
                            TitreResponse titre,
                            /** Documents scannés du titre pas encore versés à l'archive. */
                            List<DocumentResponse> documentsNonArchives,
                            /** Duplicata et fiches rangés à part. */
                            List<ElementResponse> elements) {
}
