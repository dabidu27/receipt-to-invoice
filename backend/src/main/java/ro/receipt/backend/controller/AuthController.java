package ro.receipt.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.receipt.backend.dtos.login.LoginRequestDto;
import ro.receipt.backend.dtos.login.RefreshRequestDto;
import ro.receipt.backend.dtos.login.TokenResponseDto;
import ro.receipt.backend.dtos.register.RegisterRequestDto;
import ro.receipt.backend.dtos.register.RegisterResponseDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.repository.FirmRepository;
import ro.receipt.backend.service.AuthService;
import ro.receipt.backend.service.RegisterService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegisterService registerService;
    private final AuthService authService;

    public AuthController(RegisterService registerService, AuthService authService) {
        this.registerService = registerService;
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponseDto register(@Valid @RequestBody RegisterRequestDto request){
        Firm firm = registerService.register(request);
        return RegisterResponseDto.from(firm);
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponseDto login(@Valid @RequestBody LoginRequestDto request){
        return authService.login(request);
    }

    @PostMapping("/refresh")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponseDto refresh(@Valid @RequestBody RefreshRequestDto refreshRequestDto){
        return authService.refresh(refreshRequestDto);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequestDto request){ //RefreshRequestDto only has String refreshToken, the same thing the logout requires, but we did not create a DTO for logout, so we use the refresh one so we can validate it with @Valid
        authService.logout(request.refreshToken());
    }
}
