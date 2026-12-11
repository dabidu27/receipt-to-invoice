package ro.receipt.backend.dtos;

public record ClientInfoDto(
        String cui,
        String name,
        String address,
        String regNumber,
        boolean vatRegistered,
        boolean active,
        boolean eInvoiceRegistered,
        String county,
        String phone) {}
