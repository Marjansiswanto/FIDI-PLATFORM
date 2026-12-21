package id.fidi.wifiscanner;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class CsvEscaperTest {
    @Test public void leavesSimpleValuesUnquoted() {
        assertEquals("SSID", CsvEscaper.escape("SSID"));
    }

    @Test public void quotesCommasAndDoublesQuotes() {
        assertEquals("\"Cafe, \"\"Guest\"\"\"", CsvEscaper.escape("Cafe, \"Guest\""));
    }

    @Test public void quotesLineBreaks() {
        assertEquals("\"line1\nline2\"", CsvEscaper.escape("line1\nline2"));
    }

    @Test public void handlesNull() {
        assertEquals("", CsvEscaper.escape(null));
    }
}
