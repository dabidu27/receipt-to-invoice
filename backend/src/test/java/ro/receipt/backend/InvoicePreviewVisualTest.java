package ro.receipt.backend;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.junit.jupiter.api.Test;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.spring6.SpringTemplateEngine;
import ro.receipt.backend.dtos.ClientInfoDto;
import ro.receipt.backend.dtos.invoice.InvoiceDataDto;
import ro.receipt.backend.entity.Firm;

import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class InvoicePreviewVisualTest {

    @Test
    void renderInvoicePdf() throws Exception {
        // 1. Configure standalone Thymeleaf (no Spring context needed)
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        // 2. Sample data using InvoiceDataDto (matching InvoiceService)
        Firm seller = new Firm(
                "office@interoil.ro",
                "hash",
                "SC INTEROIL SRL",
                "RO11997009",
                "J17/504/1999",
                "Str. Nicolae Mantu nr. 30, Galati",
                "RO41 RNCB 0141 0328 4583 0001",
                "OIL"
        );

        ClientInfoDto buyer = new ClientInfoDto(
                "RO 34265371",
                "GEORGIANA & FLORIN SRL",
                "SAT JINA COM. JINA, NR. 384, SIBIU",
                "J2015000242325",
                true,
                true,
                true
        );

        InvoiceDataDto sampleData = new InvoiceDataDto(
                "NOTA DE INFORMARE",
                false,
                "OIL",
                "0001051",
                "04 - 11 - 2026",
                seller,
                buyer,
                "21",
                List.of(
                        new InvoiceDataDto.Row(1, "MOTORINA STANDARD", "L", "54.97", "9.0248", "496.09", "104.18")
                ),
                List.of(
                        new InvoiceDataDto.RateRow("21", "496.09", "104.18")
                ),
                "496.09",
                "104.18",
                "600.27",
                "Adamita Laurentiu"
        );

        Context ctx = new Context();
        ctx.setVariable("v", sampleData);
        String html = engine.process("invoice2", ctx);

        // 3. Render PDF to target/test-invoice.pdf
        Path outputPath = Path.of("target/test-invoice.pdf");
        Files.createDirectories(outputPath.getParent());

        try (OutputStream os = new FileOutputStream(outputPath.toFile())) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();

            // Load Noto Sans if present in src/main/resources/fonts/
            if (getClass().getResource("/fonts/NotoSans-Regular.ttf") != null) {
                builder.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Regular.ttf"),
                        "Noto Sans", 400, BaseRendererBuilder.FontStyle.NORMAL, true);
            }
            if (getClass().getResource("/fonts/NotoSans-Bold.ttf") != null) {
                builder.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Bold.ttf"),
                        "Noto Sans", 700, BaseRendererBuilder.FontStyle.NORMAL, true);
            }

            builder.withHtmlContent(html, null);
            builder.toStream(os);
            builder.run();
        }
    }
}