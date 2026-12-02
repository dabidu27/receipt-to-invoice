package ro.receipt.backend.dtos.login;

public record TokenResponseDto(String accessToken, String refreshToken, long expiresInSeconds, String tokenType) {
}
