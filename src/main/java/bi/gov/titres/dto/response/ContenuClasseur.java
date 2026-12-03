package bi.gov.titres.dto.response;

/** Une ligne du contenu d'un classeur, dans l'ordre de rangement. */
public record ContenuClasseur(int ordre, String nature, String natureLibelle, Long dossierId, Long elementId, String cote,
                              String proprietaire, String numeroCadastral, String volume, String folio, String division,
                              String statut) {
}
