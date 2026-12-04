package simple.domain.itemmanagement;

import java.util.Locale;

/** The rule for barcodes, which also covers RFID UIDs. */
public class Barcodes {

    public static String normalize(String barcode) {
        if (barcode == null) {
            return null;
        }
        return barcode.trim().toLowerCase(Locale.ROOT);
    }
}
