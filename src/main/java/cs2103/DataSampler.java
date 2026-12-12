package cs2103;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import tech.tablesaw.api.Table;

/**
 * Selects a random sample of CSV tables from a cleaned-data directory.
 */
public final class DataSampler {
    /**
     * Default folder searched for cleaned CSV data.
     */
    private static final Path DEFAULT_INPUT_DIRECTORY = Path.of("src/main/cleaned-data");
    /**
     * Number of files selected by the convenience sampling method.
     */
    private static final int DEFAULT_SAMPLE_SIZE = 10;

    /**
     * Prevents construction of this utility class.
     */
    private DataSampler() {
    }

    /**
     * Samples ten CSV files from the default cleaned-data directory.
     */
    public static List<Table> sampleTenCsvs() throws IOException {
        return sampleCsvs(DEFAULT_INPUT_DIRECTORY, DEFAULT_SAMPLE_SIZE);
    }

    /**
     * Loads a random sample of CSV tables from the given directory.
     *
     * @param inputDirectory the input directory value.
     * @param sampleSize the sample size value.
     */
    public static List<Table> sampleCsvs(Path inputDirectory, int sampleSize) throws IOException {
        if (sampleSize <= 0) {
            throw new IllegalArgumentException("The sample size must be greater than zero.");
        }
        if (!Files.isDirectory(inputDirectory)) {
            throw new IOException("Input directory does not exist: " + inputDirectory);
        }

        List<Path> csvFiles;
        try (Stream<Path> paths = Files.walk(inputDirectory)) {
            csvFiles = paths
                .filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString()
                    .toLowerCase(Locale.ROOT).endsWith(".csv"))
                .sorted()
                .collect(Collectors.toList());
        }
        if (csvFiles.size() < sampleSize) {
            throw new IOException(
                "Requested " + sampleSize + " CSV files, but found only " + csvFiles.size()
                    + " in " + inputDirectory);
        }

        Collections.shuffle(csvFiles);
        List<Table> sampledTables = new ArrayList<>(sampleSize);
        Path absoluteInputDirectory = inputDirectory.toAbsolutePath().normalize();
        for (Path csvFile : csvFiles.subList(0, sampleSize)) {
            rejectGitLfsPointer(csvFile);
            Table table = Table.read().csv(csvFile.toFile());
            String source = absoluteInputDirectory.relativize(
                csvFile.toAbsolutePath().normalize()).toString().replace('\\', '/');
            table.setName(source);
            sampledTables.add(table);
        }
        return sampledTables;
    }

    /**
     * Rejects a Git LFS pointer that has not been replaced by its data file.
     *
     * @param csvFile the csv file value.
     */
    private static void rejectGitLfsPointer(Path csvFile) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            if ("version https://git-lfs.github.com/spec/v1".equals(reader.readLine())) {
                throw new IOException(
                    "CSV is a Git LFS pointer rather than data; fetch Git LFS files first: "
                        + csvFile);
            }
        }
    }
}
