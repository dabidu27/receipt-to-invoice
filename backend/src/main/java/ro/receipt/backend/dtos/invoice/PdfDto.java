package ro.receipt.backend.dtos.invoice;

public record PdfDto(byte[] pdfBytes, String fileName) {
}
