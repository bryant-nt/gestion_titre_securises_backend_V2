package bi.gov.titres.dto.response;

public record CommuneResponse(Long id, String code, String nom, boolean actif, Long provinceId, String provinceNom,
                              String numeroCadastral) {
}
