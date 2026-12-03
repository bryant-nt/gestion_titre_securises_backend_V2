package bi.gov.titres.dto.response;

/** Ligne de la liste des duplicatas / fiches (répertoire filtré par type). */
public record ElementItem(Long id, String type, String typeLibelle, String statut, String statutLibelle, Long dossierId,
                          String cote, String proprietaire, String numeroCadastral, String volume, String folio,
                          String numeroDossierTitre, String division, String emplacement, Long classeurId) {
}
