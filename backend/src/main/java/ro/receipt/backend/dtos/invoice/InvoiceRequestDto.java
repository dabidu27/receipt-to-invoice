package ro.receipt.backend.dtos.invoice;

import ro.receipt.parser.ReceiptItem;
import ro.receipt.parser.VatRow;

import java.util.List;

public record InvoiceRequestDto(String clientCui, String date, String total, String vat, List<ReceiptItemDto> items, List<VatRowDto> vatRows, String cashier){

    public record ReceiptItemDto(String name, String unit, String qty, String grossUnit, String grossLine, String vatLetter) {
        public ReceiptItem toReceiptItem() {
            return new ReceiptItem(name, unit, qty, grossUnit, grossLine, vatLetter);
        }
    }
    public record VatRowDto(String letter, String ratePercent, String vatAmount, String grossAmount) {
        public VatRow toVatRow() {
            return new VatRow(letter, ratePercent, vatAmount, grossAmount);
        }
    }
}
