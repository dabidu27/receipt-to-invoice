package ro.receipt.backend.service;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.dtos.login.LoginRequestDto;
import ro.receipt.backend.dtos.login.RefreshRequestDto;
import ro.receipt.backend.dtos.login.TokenResponseDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.repository.FirmRepository;

//Login means checking the email and the password, and returning an access-refresh token pair
//Refreshing means revoking the old refresh token, and issuing a new access-refresh token pair
//Logout means simply revoking the refresh token the client currently holds, so after the access token expires, it cannot be refreshed

@Service
public class AuthService {

    private final TokenService tokenService;
    private final FirmRepository firmRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(TokenService tokenService, FirmRepository firmRepository, PasswordEncoder passwordEncoder) {
        this.tokenService = tokenService;
        this.firmRepository = firmRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public TokenResponseDto login(LoginRequestDto request){
        //Extract email
        String email = request.email();
        //Extract password
        String password = request.password();
        //Check email matches
        Firm firm = firmRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
        //Check password matches
        String encodedPassword = firm == null ? passwordEncoder.encode("dummy-password") : firm.getPasswordHash(); //If the firm does not exist, use a dummy password for the password match so the method does not throw; the login will fail on email check anyway
        boolean passwordMatches = passwordEncoder.matches(password, encodedPassword);
        //If one of the check fails
        if(firm == null || !passwordMatches)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");

        //If the checks did not fail, return an access-refresh token pair - the issuer method will also save the refresh token in the db
        return tokenService.issue(firm);
    }

    @Transactional
    public TokenResponseDto refresh(RefreshRequestDto request){
        //Consume the old token, and generate a new pair
        String refreshToken = request.refreshToken();
        //Consume the old token, it will return the firmId if the token is not revoked and if it is not expired. If the token is revoke or expired, an exception is throw, because firmId, which is the Long in Optional<Long> returned by consumeToken, will be null
        Long firmId = tokenService.consumeRefreshToken(refreshToken).orElseThrow(() ->  new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        //Use the firmId to find the full Firm
        Firm firm = firmRepository.findById(firmId).orElseThrow(() ->  new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        //Generate the new pair
        return tokenService.issue(firm);
    }

    public void logout(String refreshToken){
        //Logout means revoking (consuming) the refresh token
        tokenService.consumeRefreshToken(refreshToken);
    }
}
