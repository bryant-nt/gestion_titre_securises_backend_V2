package bi.gov.titres.dto.admin;

public record CommuneResponse(Long id, String code, String nom, boolean actif, Long provinceId, String provinceNom,
                              String numeroCadastral) {
}
