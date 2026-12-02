package ro.receipt.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import ro.receipt.backend.dtos.login.TokenResponseDto;
import ro.receipt.backend.entity.Firm;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;


//Handles token creation and storage
//We generate access-token and refresh-token
//The access token is short-lived, 15 minutes
//The refresh token is long-lived, 30 days, to avoid relogging in
//The access token will be stored on the device, the refresh token will be stored in both the device and the db
//The client will make requests with the access token. Once the access token expires, it will automatically send a request with the refresh token to get a new access-refresh token pair
@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final JdbcTemplate jdbc;
    private final long accessMinutes;
    private final long refreshDays;
    private final SecureRandom random = new SecureRandom(); //cryptographically strong randomness

    public TokenService(JwtEncoder jwtEncoder, JdbcTemplate jdbc, @Value("${app.jwt.access-minutes}")long accessMinutes, @Value("${app.jwt.refresh-days}")long refreshDays) {
        this.jwtEncoder = jwtEncoder;
        this.jdbc = jdbc;
        this.accessMinutes = accessMinutes;
        this.refreshDays = refreshDays;
    }

    //new access + refresh token pair
    public TokenResponseDto issue(Firm firm){

        Instant now = Instant.now();

        //Issue access token
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(firm.getId()))
                .expiresAt(now.plus(Duration.ofMinutes(accessMinutes)))
                .issuedAt(now).claim("email", firm.getEmail()) //the claim is just extra metadata we wish to embedd in the token
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        //Issue refreshToken
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.update("INSERT INTO refresh_tokens (firm_id, token_hash, expires_at) VALUES (?, ?, ?)",
                firm.getId(), sha256(refreshToken), Timestamp.from(Instant.now().plus(Duration.ofDays(refreshDays))));

        return new TokenResponseDto(accessToken, refreshToken, accessMinutes * 60, "Bearer");

    }

    public Optional<Long> consumeRefreshToken(String refreshToken){

        //If the token is already revoked, no update will happen because of the where clause
        List<Long> ids = jdbc.query(
                "UPDATE refresh_tokens SET revoked = TRUE "
                        + "WHERE token_hash = ? AND revoked = FALSE AND expires_at > now() RETURNING firm_id",
                (rs, i) -> rs.getLong(1), sha256(refreshToken));

        return ids.stream().findFirst();
    }

    private static String sha256(String s) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
