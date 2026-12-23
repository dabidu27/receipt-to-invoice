# Parser API — `ReceiptData` JSON shape

This document describes the JSON representation of `ReceiptData`, the typed
object returned by `ReceiptParser.parse()`.

> **Contract rule:** The parser stores only *printed* values.  
> Net (VAT-exclusive) values are computed by `InvoiceCalculator`, never stored here.

---

## Top-level object

| Field | Type | Description |
|-------|------|-------------|
| `clientCui` | `string \| null` | Buyer CUI, digits only, no `RO` prefix |
| `date` | `string \| null` | Receipt date, ISO format `yyyy-MM-dd` |
| `total` | `string \| null` | Grand total (gross, VAT-inclusive) e.g. `"600.27"` |
| `vat` | `string \| null` | Total VAT amount e.g. `"104.18"` |
| `cashier` | `string \| null` | Cashier name printed on the receipt, excluding numeric IDs like `"001"` |
| `items` | `ReceiptItem[]` | Line items (may be empty) |
| `vatRows` | `VatRow[]` | VAT bracket rows (may be empty) |

All amount strings use `.` as the decimal separator and have exactly **2 decimal places**,
except `qty` which preserves the receipt's precision (2–4 dp).

---

## `ReceiptItem`

Represents one product line extracted from the receipt body.

| Field | Type | Example | Receipt source |
|-------|------|---------|----------------|
| `name` | `string` | `"MOTORINA STANDARD"` | Name line, leading digit/code stripped |
| `unit` | `string` | `"L"` | Unit token from the detail line |
| `qty` | `string` | `"54.97"` | Quantity from the detail line |
| `grossUnit` | `string` | `"10.92"` | Gross (VAT-inclusive) unit price |
| `grossLine` | `string` | `"600.27"` | Gross line total; negative for returns |
| `vatLetter` | `string` | `"A"` | VAT bracket letter; look up rate in `vatRows` |

---

## `VatRow`

One row from the receipt's VAT summary table.

| Field | Type | Example | Notes |
|-------|------|---------|-------|
| `letter` | `string` | `"A"` | Bracket identifier |
| `ratePercent` | `string` | `"21.00"` | Normalised decimal |
| `vatAmount` | `string \| null` | `"104.18"` | `null` when not printed on this row |
| `grossAmount` | `string` | `"600.27"` | VAT-inclusive amount for this bracket |

---

## Computed values (not in `ReceiptData`)

These are derived by `InvoiceCalculator` and appear in the invoice PDF / review screen:

| Field | Formula | Precision |
|-------|---------|-----------|
| Net unit price | `grossUnit ÷ (1 + rate/100)` | 4 dp |
| Net line value | `grossLine ÷ (1 + rate/100)` | 2 dp |
| Line VAT | `grossLine − netLineValue` | 2 dp |
| TOTAL net | Σ `netLineValue` | 2 dp |
| TOTAL VAT | Σ `lineVat` | 2 dp |
| TOTAL GENERAL | `totalNet + totalVat` | 2 dp |

---

## Example — receipt `002.txt`

```json
{
  "clientCui": "34265371",
  "date": "2026-11-04",
  "total": "600.27",
  "vat": "104.18",
  "cashier": "STROEA GIANINA",
  "items": [
    {
      "name": "MOTORINA STANDARD",
      "unit": "L",
      "qty": "54.97",
      "grossUnit": "10.92",
      "grossLine": "600.27",
      "vatLetter": "A"
    }
  ],
  "vatRows": [
    {
      "letter": "A",
      "ratePercent": "21.00",
      "vatAmount": "104.18",
      "grossAmount": "600.27"
    }
  ]
}
```

> `vatAmount` is `null` on receipts where the VAT is printed only on the
> `SUMA TAXE` line (e.g. receipt `002.txt` variant with single-amount VAT row).

---

## Example — receipt `003.txt` (thousands separator, TOTAL TAXE)

```json
{
  "clientCui": "1641682",
  "date": "2026-11-25",
  "total": "3500.04",
  "vat": "607.44",
  "cashier": "MATEI MLlHAELA",
  "items": [
    {
      "name": "MOTORINA STANDARD",
      "unit": "L",
      "qty": "342.4696",
      "grossUnit": "10.22",
      "grossLine": "3500.04",
      "vatLetter": "A"
    }
  ],
  "vatRows": [
    {
      "letter": "A",
      "ratePercent": "21.00",
      "vatAmount": "607.44",
      "grossAmount": "3500.04"
    }
  ]
}
```
