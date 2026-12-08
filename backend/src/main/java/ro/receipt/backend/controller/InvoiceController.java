package ro.receipt.backend.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ro.receipt.backend.dtos.invoice.PdfDto;
import ro.receipt.backend.dtos.invoice.InvoiceRequestDto;
import ro.receipt.backend.service.InvoiceService;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/invoice")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping(value="/preview", produces=MediaType.APPLICATION_PDF_VALUE)
    @ResponseStatus(HttpStatus.OK)
    public byte[] preview (@AuthenticationPrincipal Jwt jwt, @RequestBody InvoiceRequestDto req){
        long firmId = Long.parseLong(jwt.getSubject());
        PdfDto generatedPdf = invoiceService.generateInvoice(req, firmId, true, null);
        return generatedPdf.pdfBytes();
    }

    @PostMapping(produces = MediaType.APPLICATION_PDF_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public byte[] realInvoice(@AuthenticationPrincipal Jwt jwt, @RequestBody InvoiceRequestDto req, @RequestHeader("Idempotency-Key") UUID idempotencyKey, HttpServletResponse response){
        long firmId = Long.parseLong(jwt.getSubject());
        PdfDto generatedPdf = invoiceService.generateInvoice(req, firmId, false, idempotencyKey);
        byte[] pdfBytes = generatedPdf.pdfBytes();
        String fileName = generatedPdf.fileName();
        ContentDisposition contentDisposition = ContentDisposition.attachment().filename(fileName, StandardCharsets.UTF_8).build();
        response.setHeader("Content-Disposition", contentDisposition.toString());
        return pdfBytes;
    }

    @GetMapping(value="/{id}", produces=MediaType.APPLICATION_PDF_VALUE)
    @ResponseStatus(HttpStatus.OK)
    public byte[] downloadInvoice(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, HttpServletResponse response){

        long firmId = Long.parseLong(jwt.getSubject());
        PdfDto pdfDto = invoiceService.downloadPdf(id, firmId);
        byte[] pdfBytes = pdfDto.pdfBytes();
        String fileName = pdfDto.fileName();
        ContentDisposition contentDisposition = ContentDisposition.attachment().filename(fileName, StandardCharsets.UTF_8).build();
        response.setHeader("Content-Disposition", contentDisposition.toString());
        return pdfBytes;
    }

}
