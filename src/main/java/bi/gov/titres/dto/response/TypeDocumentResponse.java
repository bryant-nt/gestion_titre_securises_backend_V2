package bi.gov.titres.dto.response;

public record TypeDocumentResponse(Long id, String code, String libelle, String icone, String description, int ordre, boolean actif,
                      boolean systeme, boolean ajoutManuel, long nombreDocuments) {
}
