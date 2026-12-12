package ro.receipt.backend.util;

import java.util.Map;

public final class RomanianIbanResolver {

    private static final Map<String, String> BANK_NAMES = Map.ofEntries(
            Map.entry("BTRL", "Banca Transilvania"),
            Map.entry("RNCB", "BCR (Banca Comercială Română)"),
            Map.entry("BRDE", "BRD - Groupe Société Générale"),
            Map.entry("INGB", "ING Bank România"),
            Map.entry("RZBR", "Raiffeisen Bank"),
            Map.entry("BACX", "UniCredit Bank"),
            Map.entry("CECE", "CEC Bank"),
            Map.entry("BREL", "Libra Internet Bank"),
            Map.entry("WBAN", "Intesa Sanpaolo Bank"),
            Map.entry("OTPV", "Banca Transilvania (ex-OTP)"),
            Map.entry("PIRB", "First Bank"),
            Map.entry("EGNA", "Vista Bank"),
            Map.entry("GARO", "Garanti BBVA"),
            Map.entry("PORL", "ProCredit Bank"),
            Map.entry("EXIM", "Exim Banca Românească"),
            Map.entry("TREZ", "Trezoreria Statului"),
            Map.entry("REVO", "Revolut Bank UAB")
    );

    private RomanianIbanResolver() {}

    /**
     * Normalizes an IBAN (uppercase, no spaces).
     */
    public static String normalize(String rawIban) {
        if (rawIban == null) return null;
        return rawIban.replaceAll("\\s+", "").toUpperCase();
    }

    /**
     * Extracts the 4-character bank identifier from a Romanian IBAN (positions 4..8)
     * and returns the matching bank name, or null if unknown / non-RO IBAN.
     */
    public static String resolveBankName(String rawIban) {
        String clean = normalize(rawIban);
        if (clean == null || !clean.startsWith("RO") || clean.length() < 8) {
            return null;
        }
        String bankCode = clean.substring(4, 8);
        return BANK_NAMES.get(bankCode);
    }

    /**
     * Formats a 24-char IBAN into groups of 4 characters for clean PDF display.
     * Example: "RO49AAAA1B31007593840000" -> "RO49 AAAA 1B31 0075 9384 0000"
     */
    public static String formatForDisplay(String rawIban) {
        String clean = normalize(rawIban);
        if (clean == null || clean.isBlank()) return "-";
        return clean.replaceAll("(.{4})(?!$)", "$1 ");
    }

    public static boolean isValidIban(String rawIban) {
        String clean = normalize(rawIban);
        if (clean == null || !clean.matches("^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$")) {
            return false;
        }
        if (clean.startsWith("RO") && clean.length() != 24) {
            return false;
        }
        String rearranged = clean.substring(4) + clean.substring(0, 4);
        StringBuilder numeric = new StringBuilder();
        for (char ch : rearranged.toCharArray()) {
            if (Character.isDigit(ch)) {
                numeric.append(ch);
            } else {
                numeric.append(ch - 'A' + 10);
            }
        }
        return new java.math.BigInteger(numeric.toString())
                .mod(java.math.BigInteger.valueOf(97))
                .intValue() == 1;
    }
}