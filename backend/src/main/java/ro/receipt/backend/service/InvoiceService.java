package ro.receipt.backend.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import ro.receipt.backend.client.AnafClient;
import ro.receipt.backend.dtos.ClientInfoDto;
import ro.receipt.backend.dtos.invoice.InvoiceDataDto;
import ro.receipt.backend.dtos.invoice.InvoiceRequestDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.exceptions.anaf.AnafNotFoundException;
import ro.receipt.backend.repository.FirmRepository;
import ro.receipt.parser.InvoiceCalculator;
import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptItem;
import ro.receipt.parser.VatRow;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class InvoiceService {

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd - MM - yyyy");

    private final AnafClient anafClient;
    private final FirmRepository firmRepository;
    private final TemplateEngine templateEngine; //Thymeleaf engine configured by Spring Boot


    public InvoiceService(AnafClient anafClient, FirmRepository firmRepository, TemplateEngine templateEngine) {
        this.anafClient = anafClient;
        this.firmRepository = firmRepository;
        this.templateEngine = templateEngine;
    }

    public byte[] generateInvoice(InvoiceRequestDto previewRequest, long firmId, boolean preview){

        String rawCui = previewRequest.clientCui();
        ClientInfoDto clientData = anafClient.getClientInfo(rawCui).orElseThrow(() -> new AnafNotFoundException(rawCui));

        Firm firm = firmRepository.findById(firmId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        InvoiceDataDto invoiceData = assembleData(previewRequest, clientData, firm, preview, null);

        //Rendering the Thymeleaf HTML template using the invoice data
        Context context = new Context(); //needed by Thymeleaf, it is a data container
        context.setVariable("v", invoiceData); //bind the InvoiceDataDto into the v variable
        String html = templateEngine.process("invoice2", context); //look up src/main/resources/templates/invoice.html, evaluate it against context (against out InvoiceDataDto object bound to the v variable) and return the final plain HTML string

        try(ByteArrayOutputStream out = new ByteArrayOutputStream()){
            //Initialize the OpenHTMLToPDF builder
            PdfRendererBuilder pdf = new PdfRendererBuilder();
            pdf.useFastMode();

            //Use a font that allows diacritics
            pdf.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Regular.ttf"), "NotoSans");
            pdf.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Bold.ttf"), "NotoSans");
            //give it the HTML
            pdf.withHtmlContent(html, null);
            //write it to the stream
            pdf.toStream(out);
            pdf.run();
            return out.toByteArray();

        }catch (IOException e){
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }

    private InvoiceDataDto assembleData(InvoiceRequestDto previewRequest, ClientInfoDto clientData, Firm firmData, boolean preview, Integer number){

        List<ReceiptItem> items = previewRequest.items().stream()
                .map(InvoiceRequestDto.ReceiptItemDto::toReceiptItem)
                .toList();
        List<VatRow> vatRows = previewRequest.vatRows().stream()
                .map(InvoiceRequestDto.VatRowDto::toVatRow)
                .toList();

        ReceiptData receiptData = new ReceiptData(
                previewRequest.clientCui(), previewRequest.date(), previewRequest.total(), previewRequest.vat(),
                items, vatRows);

        List<InvoiceCalculator.LineResult> lineResults = InvoiceCalculator.computeLines(receiptData);
        InvoiceCalculator.TotalsResult totalsResult = InvoiceCalculator.computeTotals(receiptData, lineResults);

        List<InvoiceDataDto.Row> rows = new ArrayList<>();
        for(int i = 0; i < receiptData.items.size(); i++){
            ro.receipt.parser.ReceiptItem item = receiptData.items.get(i);
            InvoiceCalculator.LineResult lr = lineResults.get(i);

            rows.add(new InvoiceDataDto.Row(i + 1, item.name, item.unit, stripTrailingZeros(item.qty), lr.netUnitPrice, lr.netLineValue, lr.lineVat));
        }

        List<InvoiceDataDto.RateRow> rates = computeRates(receiptData, lineResults);
        Set<String> rateLabels = new LinkedHashSet<>();

        for(InvoiceDataDto.RateRow r: rates){
            rateLabels.add(r.rate());
        }

        LocalDate date = receiptData.date == null || receiptData.date.isBlank() ? LocalDate.now(ZoneId.of("Europe/Bucharest")) : LocalDate.parse(receiptData.date);

        return new InvoiceDataDto("FACTURA", preview, firmData.getInvoiceSeries(), number == null ? "-" : String.format("%07d", number), date.format(DISPLAY_DATE), firmData, clientData, String.join(" / ", rateLabels), rows, rates, totalsResult.totalNet, totalsResult.totalVat, totalsResult.totalGeneral, null);
    }

    private static List<InvoiceDataDto.RateRow> computeRates(ReceiptData data,
                                                             List<InvoiceCalculator.LineResult> lineResults) {
        Map<String, BigDecimal> netByLetter = new LinkedHashMap<>();
        Map<String, BigDecimal> vatByLetter = new LinkedHashMap<>();
        for (int i = 0; i < data.items.size(); i++) {
            String letter = data.items.get(i).vatLetter;
            InvoiceCalculator.LineResult lr = lineResults.get(i);
            netByLetter.merge(letter, new BigDecimal(lr.netLineValue), BigDecimal::add);
            vatByLetter.merge(letter, new BigDecimal(lr.lineVat), BigDecimal::add);
        }

        List<InvoiceDataDto.RateRow> rates = new ArrayList<>();
        for (VatRow vr : data.vatRows) {
            String rate = stripTrailingZeros(vr.ratePercent);
            BigDecimal net = netByLetter.getOrDefault(vr.letter, BigDecimal.ZERO);
            BigDecimal vat = vatByLetter.getOrDefault(vr.letter, BigDecimal.ZERO);
            rates.add(new InvoiceDataDto.RateRow(rate, money(net), money(vat)));
        }
        return rates;
    }

    private static String stripTrailingZeros(String num) {
        return new BigDecimal(num).stripTrailingZeros().toPlainString();
    }

    private static String money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
