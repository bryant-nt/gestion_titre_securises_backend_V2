package bi.gov.titres.dto.response;

public record AuthResponse(String accessToken, String refreshToken, long expiresIn, ProfilResponse utilisateur) {
}
