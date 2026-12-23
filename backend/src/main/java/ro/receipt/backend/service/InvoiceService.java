package ro.receipt.backend.service;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import ro.receipt.backend.client.StorageClient;
import ro.receipt.backend.dtos.invoice.PdfDto;
import tools.jackson.databind.ObjectMapper;
import ro.receipt.backend.client.AnafClient;
import ro.receipt.backend.dtos.ClientInfoDto;
import ro.receipt.backend.dtos.invoice.InvoiceDataDto;
import ro.receipt.backend.dtos.invoice.InvoiceRequestDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.entity.Summary;
import ro.receipt.backend.exceptions.anaf.AnafNotFoundException;
import ro.receipt.backend.repository.FirmRepository;
import ro.receipt.backend.repository.SummaryRepository;
import ro.receipt.parser.InvoiceCalculator;
import ro.receipt.parser.ReceiptData;
import ro.receipt.parser.ReceiptItem;
import ro.receipt.parser.VatRow;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Paths;
import java.sql.ResultSet;
import java.sql.SQLException;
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

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    private final SummaryRepository summaryRepository;
    private final ObjectMapper objectMapper;

    private final StorageClient storageClient;

    private final CacheManager cacheManager;

    public InvoiceService(AnafClient anafClient, FirmRepository firmRepository, TemplateEngine templateEngine, JdbcTemplate jdbc, TransactionTemplate tx, SummaryRepository summaryRepository, ObjectMapper objectMapper, StorageClient storageClient, CacheManager cacheManager) {
        this.anafClient = anafClient;
        this.firmRepository = firmRepository;
        this.templateEngine = templateEngine;
        this.jdbc = jdbc;
        this.tx = tx;
        this.summaryRepository = summaryRepository;
        this.objectMapper = objectMapper;
        this.storageClient = storageClient;
        this.cacheManager = cacheManager;
    }

    @CacheEvict(value="invoiceSummaries", key="#firmId", condition = "!#preview")
    public PdfDto generateInvoice(InvoiceRequestDto previewRequest, long firmId, boolean preview, UUID idempotencyKey){

        if (!preview && idempotencyKey == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }

        if(!preview){
            //Idempotency key check
            Summary existingSummary = summaryRepository.findByFirmIdAndIdempotencyKey(firmId, idempotencyKey).orElse(null);
            if(existingSummary != null && existingSummary.getPdfPath() != null && !existingSummary.getPdfPath().isBlank()){
                //return the file from supabase storage
                String existingFileName = Paths.get(existingSummary.getPdfPath()).getFileName().toString();
                //return new GeneratedPdf(existingFileName, existingBytes);
                //return this.downloadPdf(existingSummary.getId(), firmId); //The downloadPdf method is cacheable, so we can get a cache hit if we use it instead of using the service repository to download the file again
                //But, SpringBoot does not allow Cacheable do be triggered on method calls across the same class/bean
                //Instead, we injected and we use CacheManager, to get manual access to the cache
                Cache cache = cacheManager.getCache("invoicePdfs");
                PdfDto cachedPdf = cache != null ? cache.get(firmId + ":" + existingSummary.getId(), PdfDto.class) : null;
                if(cachedPdf != null){
                    return  cachedPdf;
                }

                //If cachedPdf == null => cache miss, download and save to cache
                PdfDto downloaded = downloadPdf(existingSummary.getId(), firmId);
                if (cache != null) cache.put(firmId + ":" + existingSummary.getId(), downloaded);
                return downloaded;
            }
        }

        String rawCui = previewRequest.clientCui();
        ClientInfoDto clientData = anafClient.getClientInfo(rawCui).orElseThrow(() -> new AnafNotFoundException(rawCui));

        Firm firm = firmRepository.findById(firmId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        InvoiceDataDto invoiceData = null;

        if(preview){
            invoiceData = assembleData(previewRequest, clientData, firm, true, null);
        }else{
            try{
                invoiceData = tx.execute(status -> {

                    //Re-check idempotency key inside transaction in case a concurrent request just committed
                    Summary alreadyCommitted = summaryRepository
                            .findByFirmIdAndIdempotencyKey(firmId, idempotencyKey)
                            .orElse(null);

                    if(alreadyCommitted != null){ //We only enter this if if we already commited the summary to the table, but we do not have a pdf storage path for it (because the first idempotency key check checked the pdf storage path)
                        //So, if we do not have a file, we still have to generate it, but with the same data, so we do not incremenet the invoice number
                        return assembleData(previewRequest, clientData, firm, false, alreadyCommitted.getNumber());
                    }

                        //Get the invoice number
                    Integer lastNumber = jdbc.query("select last_number from invoice_counters where firm_id = ? for update", new ResultSetExtractor<Integer>() { //lock the row for update, because we are doing an update after, so we need to make sure the read and write are sequential to avoid race conditions
                        @Override
                        public Integer extractData(ResultSet rs) throws SQLException, DataAccessException {
                            return rs.next() ? rs.getInt("last_number") : null;
                        }
                    }, firmId);

                    if (lastNumber == null)
                        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                    //Increment it
                    jdbc.update("update invoice_counters set last_number = ? where firm_id = ?", lastNumber + 1, firmId);

                    //Store the summary
                    Summary newSummary = new Summary(
                            firm,
                            firm.getInvoiceSeries(),
                            lastNumber + 1,
                            "ISSUED",
                            new BigDecimal(previewRequest.total()),
                            idempotencyKey,
                            rawCui,
                            objectMapper.valueToTree(clientData), //convert to JsonNode
                            objectMapper.valueToTree(previewRequest), //conver to JsonNode
                            previewRequest.cashier(), //issuedBy
                            "" //no PdfPath yet
                    );
                    summaryRepository.saveAndFlush(newSummary);
                    //Return the data to fill the pdf
                    return assembleData(previewRequest, clientData, firm, preview, lastNumber == null ? null : lastNumber + 1);
                });
            }catch (DataIntegrityViolationException e){
                //Simultaneous duplicate request hit UNIQUE(firm_id, idempotency_key) -> counter rolled back
                Summary winner = summaryRepository
                        .findByFirmIdAndIdempotencyKey(firmId, idempotencyKey)
                        .orElseThrow(() -> e);
                invoiceData = assembleData(previewRequest, clientData, firm, false, winner.getNumber());            }
        }

        //Rendering the Thymeleaf HTML template using the invoice data
        Context context = new Context(); //needed by Thymeleaf, it is a data container
        context.setVariable("v", invoiceData); //bind the InvoiceDataDto into the v variable
        String html = templateEngine.process("invoice2", context); //look up src/main/resources/templates/invoice.html, evaluate it against context (against out InvoiceDataDto object bound to the v variable) and return the final plain HTML string

        try(ByteArrayOutputStream out = new ByteArrayOutputStream()){
            //Initialize the OpenHTMLToPDF builder
            PdfRendererBuilder pdf = new PdfRendererBuilder();
            pdf.useFastMode();

            //Use a font that allows diacritics
            pdf.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Regular.ttf"),
                    "Noto Sans", 400, BaseRendererBuilder.FontStyle.NORMAL, true);
            pdf.useFont(() -> getClass().getResourceAsStream("/fonts/NotoSans-Bold.ttf"),
                    "Noto Sans", 700, BaseRendererBuilder.FontStyle.NORMAL, true);
            //give it the HTML
            pdf.withHtmlContent(html, null);
            //write it to the stream
            pdf.toStream(out);
            pdf.run();

            byte[] pdfBytes = out.toByteArray();
            String rawName = firm.getName() + "_" + clientData.name() + "_invoice_" + invoiceData.number();
            if(preview)
                rawName += "_preview";
            String safeFileName = rawName.replaceAll("[^a-zA-Z0-9._-]", "_") + ".pdf";

            PdfDto pdfDto = new PdfDto(pdfBytes, safeFileName);

            //if this isn't a preview, also save the pdf to storage
            if(!preview){
                String filePath = storageClient.uploadFile(safeFileName, pdfBytes);
                //And save the path to the summary inside the table
                jdbc.update("update invoices set pdf_path = ? where firm_id=? and idempotency_key=?", filePath, firmId, idempotencyKey);

                //Get the summaryId
                summaryRepository.findByFirmIdAndIdempotencyKey(firmId, idempotencyKey)
                        .ifPresent(saved -> {
                            //If we find the summaryId, manually write the file to cache, because SpringBoot does not trigger @Cacheable for same-bean calls
                            Cache pdfCache = cacheManager.getCache("invoicePdfs");
                            if (pdfCache != null) {
                                pdfCache.put(firmId + ":" + saved.getId(), pdfDto);
                            }
                        });
            }

            return pdfDto;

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

        return new InvoiceDataDto("NOTA DE INFORMARE", preview, firmData.getInvoiceSeries(), number == null ? "-" : String.format("%07d", number), date.format(DISPLAY_DATE), firmData, clientData, String.join(" / ", rateLabels), rows, rates, totalsResult.totalNet, totalsResult.totalVat, totalsResult.totalGeneral, null);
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

    @Cacheable(value="invoicePdfs", key="#firmId + ':' + #id")
    public PdfDto downloadPdf(Long id, Long firmId){

        Summary summary = summaryRepository.findByIdAndFirmId(id, firmId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String filePath = summary.getPdfPath();
        if(filePath == null || filePath.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String fileName = filePath.substring(filePath.lastIndexOf("/") + 1);
        byte[] pdfBytes = storageClient.downloadFile(filePath);
        return new PdfDto(pdfBytes, fileName);
    }
}
