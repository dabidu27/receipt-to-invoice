package ro.receipt.backend.dtos.invoice;

import ro.receipt.backend.dtos.ClientInfoDto;
import ro.receipt.backend.entity.Firm;

import java.util.List;

//The data used to fill the template
public record InvoiceDataDto(String title,              //"FACTURA" or "NOTA DE INFORMARE"
                             boolean preview,           //true: draft with a banner and no real number
                             String series, String number, String date,
                             Firm seller, ClientInfoDto buyer,
                             String rateLabel,          //"21" or "21 / 11"
                             List<Row> rows, List<RateRow> rates,
                             String netTotal, String vatTotal, String grossTotal,
                             String issuedBy) {

    public record Row(int index, String name, String unit, String quantity,
                      String netUnitPrice, String netValue, String vat) {}

    public record RateRow(String rate, String net, String vat) {}
}
