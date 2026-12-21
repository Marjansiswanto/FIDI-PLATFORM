package id.fidi.wifiscanner;

/** RFC 4180-compatible CSV field escaping. */
public final class CsvEscaper {
    private CsvEscaper() { }

    public static String escape(String value) {
        if (value == null) return "";
        boolean quote = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        String escaped = value.replace("\"", "\"\"");
        return quote ? "\"" + escaped + "\"" : escaped;
    }
}
