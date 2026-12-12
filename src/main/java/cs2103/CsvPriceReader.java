package cs2103;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

/**
 * Parses and validates historical OHLCV prices from a CSV reader.
 */
public final class CsvPriceReader {
    /**
     * Reads sorted price bars, rejecting invalid or conflicting rows.
     *
     * @param input the input value.
     */
    public List<PriceBar> read(Reader input) throws IOException {
        BufferedReader reader = new BufferedReader(input);
        reader.mark(1);
        if (reader.read() != '\uFEFF') reader.reset();
        reader.mark(128);
        char[] prefix = new char[80];
        int length = reader.read(prefix);
        if (length > 0 && new String(prefix, 0, length).startsWith("version https://git-lfs.github.com/spec/"))
            throw new IllegalArgumentException("This file is a Git LFS pointer. Run git lfs pull to fetch the CSV data.");
        reader.reset();
        Map<LocalDate, PriceBar> bars = new TreeMap<>();
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true)
            .setIgnoreHeaderCase(true).setTrim(true)
            .setDuplicateHeaderMode(org.apache.commons.csv.DuplicateHeaderMode.DISALLOW).get();
        try (CSVParser csv = format.parse(reader)) {
            for (String header : List.of("Date", "Open", "High", "Low", "Close", "Volume")) {
                if (csv.getHeaderNames().stream().noneMatch(header::equalsIgnoreCase))
                    throw new IllegalArgumentException("Missing CSV column: " + header + ".");
            }
            for (var row : csv) {
                try {
                    PriceBar bar = new PriceBar(LocalDate.parse(row.get("Date")),
                        Double.parseDouble(row.get("Open")), Double.parseDouble(row.get("High")),
                        Double.parseDouble(row.get("Low")), Double.parseDouble(row.get("Close")),
                        Long.parseLong(row.get("Volume")));
                    PriceBar existing = bars.putIfAbsent(bar.getDate(), bar);
                    if (existing != null && !same(existing, bar))
                        throw new IllegalArgumentException("Conflicting prices for " + bar.getDate() + ".");
                } catch (RuntimeException ex) {
                    throw new IllegalArgumentException("Invalid CSV record " + row.getRecordNumber() + ": " + ex.getMessage(), ex);
                }
            }
        } catch (UncheckedIOException ex) {
            throw ex.getCause();
        }
        if (bars.isEmpty()) throw new IllegalArgumentException("CSV contains no price rows.");
        return List.copyOf(bars.values());
    }

    /**
     * Checks whether two bars contain identical OHLCV values.
     *
     * @param a the a value.
     * @param b the b value.
     */
    private boolean same(PriceBar a, PriceBar b) {
        return a.getOpen() == b.getOpen() && a.getHigh() == b.getHigh() && a.getLow() == b.getLow()
            && a.getClose() == b.getClose() && a.getVolume() == b.getVolume();
    }
}
