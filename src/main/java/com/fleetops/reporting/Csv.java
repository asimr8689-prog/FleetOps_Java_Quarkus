package com.fleetops.reporting;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Minimal CSV line writer (RFC 4180 quoting plus spreadsheet formula neutralisation). */
final class Csv {

    private static final String FORMULA_TRIGGERS = "=+-@\t\r";

    private Csv() {
    }

    /** Joins the values into one newline-terminated CSV line. */
    static String line(Object... values) {
        return Arrays.stream(values).map(Csv::field).collect(Collectors.joining(",", "", "\n"));
    }

    private static String field(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        // User-entered text such as "=HYPERLINK(...)" would be executed by spreadsheet apps.
        // Numbers are left alone so that negative amounts stay numeric.
        if (value instanceof String && !text.isEmpty() && FORMULA_TRIGGERS.indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
