package com.fleetops.reporting;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvTest {

    @Test
    void joinsPlainValuesAndTerminatesTheLine() {
        assertEquals("1,Ford,Transit,2022\n", Csv.line(1L, "Ford", "Transit", 2022));
    }

    @Test
    void quotesValuesContainingCommasQuotesOrLineBreaks() {
        assertEquals("\"Transit, LWB\",\"12\"\" rims\",\"a\nb\"\n",
                Csv.line("Transit, LWB", "12\" rims", "a\nb"));
    }

    @Test
    void writesNullAsAnEmptyField() {
        assertEquals("a,,b\n", Csv.line("a", null, "b"));
    }

    @Test
    void neutralisesTextThatSpreadsheetsWouldRunAsAFormula() {
        assertEquals("'=1+1,'+1,'-1,'@cmd\n", Csv.line("=1+1", "+1", "-1", "@cmd"));
        assertEquals("\"'=HYPERLINK(\"\"x\"\",\"\"y\"\")\"\n", Csv.line("=HYPERLINK(\"x\",\"y\")"));
    }

    @Test
    void keepsNegativeNumbersNumeric() {
        assertEquals("-12.50,-3\n", Csv.line(new BigDecimal("-12.50"), -3));
    }
}
