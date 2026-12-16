package ro.receipt.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.dtos.me.UpdateMeRequestDto;
import ro.receipt.backend.dtos.register.RegisterRequestDto;
import ro.receipt.backend.dtos.register.RegisterResponseDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.repository.FirmRepository;
import ro.receipt.backend.service.FirmService;

//Test controller for JWT auth
@RestController
public class MeController {

    private final FirmService firmService;

    MeController(FirmService firmService) { this.firmService = firmService; }

    @GetMapping("/api/me")
    @ResponseStatus(HttpStatus.OK)
    public RegisterResponseDto me (@AuthenticationPrincipal Jwt jwt){
        long firmId = Long.parseLong(jwt.getSubject()); //extract firmId, embedded in the jwt
        Firm firm = firmService.getFirmById(firmId);
        return RegisterResponseDto.from(firm);
    }

    @PatchMapping("/api/me")
    @ResponseStatus(HttpStatus.OK)
    public RegisterResponseDto updateMe(@AuthenticationPrincipal Jwt jwt, @RequestBody UpdateMeRequestDto updateMeRequestDto){
        long firmId = Long.parseLong(jwt.getSubject());
        return RegisterResponseDto.from(firmService.patchFirm(firmId, updateMeRequestDto));
    }


}
