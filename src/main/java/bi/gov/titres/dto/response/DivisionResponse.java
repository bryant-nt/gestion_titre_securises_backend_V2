package bi.gov.titres.dto.response;

public record DivisionResponse(Long id, String code, String libelle, String description, boolean actif, long nombreFiches) {
}
