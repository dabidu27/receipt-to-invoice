package ro.receipt.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.receipt.backend.dtos.register.RegisterRequestDto;
import ro.receipt.backend.dtos.register.RegisterResponseDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.repository.FirmRepository;
import ro.receipt.backend.service.RegisterService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegisterService registerService;

    public AuthController(RegisterService registerService) {
        this.registerService = registerService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponseDto register(@Valid @RequestBody RegisterRequestDto request){
        Firm firm = registerService.register(request);
        return RegisterResponseDto.from(firm);
    }
}
