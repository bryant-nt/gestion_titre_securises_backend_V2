package bi.gov.titres.dto.response;

public record LocaliteResponse(Long id, Long communeId, String communeNom, Long zoneId, String zoneNom, String nom,
                               boolean actif, long nombrePv) {
}
