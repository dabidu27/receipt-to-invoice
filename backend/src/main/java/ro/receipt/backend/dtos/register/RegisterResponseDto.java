package ro.receipt.backend.dtos.register;

import ro.receipt.backend.entity.Firm;

import java.util.Map;

public record RegisterResponseDto(
        Long id, String email, String name, String cui,
        String address, String regNumber, Map<String, String> ibanBankAccount,
        String socialCapital, String invoiceSeries
) {

    //Static method that transforms a Firm object, which the DB call returns, to a response DTO
    public static RegisterResponseDto from(Firm f){
        return new RegisterResponseDto(f.getId(), f.getEmail(), f.getName(), f.getCui(), f.getAddress(), f.getRegNumber(), f.getIbanBankAccount(), f.getSocialCapital(), f.getInvoiceSeries());
    }
}
