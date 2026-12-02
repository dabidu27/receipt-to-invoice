package ro.receipt.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.dtos.register.RegisterResponseDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.repository.FirmRepository;

//Test controller for JWT auth
@RestController
public class MeController {

    private final FirmRepository firmRepository;

    MeController(FirmRepository firmRepository) { this.firmRepository = firmRepository; }

    @GetMapping("/me")
    public RegisterResponseDto me (@AuthenticationPrincipal Jwt jwt){
        long firmId = Long.parseLong(jwt.getSubject()); //extract firmId, embedded in the jwt
        Firm firm = firmRepository.findById(firmId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return RegisterResponseDto.from(firm);
    }


}
