package ro.receipt.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ro.receipt.backend.dtos.invoice.InvoiceRequestDto;
import ro.receipt.backend.service.InvoiceService;

import java.util.UUID;

@RestController
@RequestMapping("/api/invoice")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping(value="/preview", produces=MediaType.APPLICATION_PDF_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public byte[] preview (@AuthenticationPrincipal Jwt jwt, @RequestBody InvoiceRequestDto req, HttpServletRequest request){
        long firmId = Long.parseLong(jwt.getSubject());
        byte[] pdfBytes = invoiceService.generateInvoice(req, firmId, true, null);
        return pdfBytes;
    }

    @PostMapping(produces = MediaType.APPLICATION_PDF_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public byte[] realInvoice(@AuthenticationPrincipal Jwt jwt, @RequestBody InvoiceRequestDto req, HttpServletRequest request){
        long firmId = Long.parseLong(jwt.getSubject());
        UUID idempotencyKey = UUID.fromString(request.getHeader("Idempotency-Key"));
        byte[] pdfBytes = invoiceService.generateInvoice(req, firmId, false, idempotencyKey);
        return pdfBytes;
    }

}
