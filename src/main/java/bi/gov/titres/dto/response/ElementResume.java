package bi.gov.titres.dto.response;

// =====================================================================
//  Duplicatas et fiches rangés à part
// =====================================================================
/** Résumé affiché sous chaque dossier dans le répertoire. */
public record ElementResume(Long id, String type, String typeLibelle, String statut, String emplacement, Long classeurId,
                            String division) {
}
