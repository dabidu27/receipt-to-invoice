package ro.receipt.backend.dtos.register;

import jakarta.validation.constraints.*;

import java.util.List;

public record RegisterRequestDto(
        @NotBlank @Email String email,
        @NotBlank @Size(min=8, max=72) String password,
        @NotBlank String cui, //"RO11997009" or "11997009"
        List<String> ibans,
        String socialCapital,//optional
        @Pattern(regexp = "[A-Za-z0-9]{1,10}") String invoiceSeries //optional, null passes
) { }
