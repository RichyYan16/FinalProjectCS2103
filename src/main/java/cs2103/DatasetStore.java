package cs2103;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Imports, summarizes, and stores datasets in memory for API requests.
 */
@Service
public final class DatasetStore {
    /**
     * Metadata for one symbol in a dataset.
     *
     * @param symbol asset symbol
     * @param rows number of price rows
     * @param startDate first available date
     * @param endDate last available date
     */
    public record Asset(String symbol, int rows, LocalDate startDate, LocalDate endDate) { }

    /**
     * Identifier and symbol summaries for an uploaded dataset.
     *
     * @param id dataset identifier
     * @param assets metadata for its symbols
     */
    public record Summary(UUID id, List<Asset> assets) { }

    /**
     * Uploaded price histories stored under a generated identifier.
     *
     * @param id dataset identifier
     * @param prices histories keyed by asset symbol
     */
    public record Dataset(UUID id, Map<String, List<PriceBar>> prices) {
        /**
         * Creates a summary with each asset's row count and date range.
         */
        public Summary summary() {
            return new Summary(id, prices.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new Asset(e.getKey(), e.getValue().size(), e.getValue().get(0).getDate(),
                    e.getValue().get(e.getValue().size() - 1).getDate())).toList());
        }
    }

    /**
     * Datasets currently available to the running application.
     */
    private final Map<UUID, Dataset> datasets = new ConcurrentHashMap<>();

    /**
     * Validates and parses uploaded price files.
     */
    private final CsvPriceReader reader = new CsvPriceReader();

    /**
     * Imports CSV files as a new in-memory dataset.
     *
     * @param files the files value.
     */
    public Dataset importFiles(List<MultipartFile> files) throws IOException {
        if (files == null || files.isEmpty() || files.size() > 100)
            throw new IllegalArgumentException("Import between 1 and 100 CSV files.");
        Map<String, List<PriceBar>> prices = new TreeMap<>();
        for (MultipartFile file : files) {
            String filename = file.getOriginalFilename();
            if (filename == null || !filename.toLowerCase(java.util.Locale.ROOT).endsWith(".csv"))
                throw new IllegalArgumentException("Every uploaded file must have a .csv extension.");
            String basename = filename.replace('\\', '/');
            basename = basename.substring(basename.lastIndexOf('/') + 1);
            String symbol = basename.substring(0, basename.length() - 4).toUpperCase(java.util.Locale.ROOT);
            if (!symbol.matches("[A-Z0-9][A-Z0-9._-]{0,31}"))
                throw new IllegalArgumentException("Invalid symbol in filename: " + basename);
            if (prices.containsKey(symbol)) throw new IllegalArgumentException("Duplicate symbol: " + symbol);
            try (var input = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
                prices.put(symbol, reader.read(input));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(basename + ": " + ex.getMessage(), ex);
            }
        }
        Dataset dataset = new Dataset(UUID.randomUUID(), Map.copyOf(prices));
        datasets.put(dataset.id(), dataset);
        return dataset;
    }

    /**
     * Returns the dataset with the given identifier.
     *
     * @param id the id value.
     */
    public Dataset get(UUID id) {
        Dataset dataset = datasets.get(id);
        if (dataset == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dataset not found.");
        return dataset;
    }

    /**
     * Lists summaries of all stored datasets in identifier order.
     */
    public List<Summary> list() {
        return datasets.values().stream().map(Dataset::summary).sorted(java.util.Comparator.comparing(s -> s.id().toString())).toList();
    }

    /**
     * Removes the dataset with the given identifier.
     *
     * @param id the id value.
     */
    public void delete(UUID id) {
        if (datasets.remove(id) == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dataset not found.");
    }
}
