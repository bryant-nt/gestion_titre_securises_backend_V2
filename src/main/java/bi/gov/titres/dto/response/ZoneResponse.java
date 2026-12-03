package bi.gov.titres.dto.response;

public record ZoneResponse(Long id, String code, String nom, boolean actif, Long communeId, String communeNom, String provinceNom) {
}
