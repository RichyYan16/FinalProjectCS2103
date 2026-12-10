package cs2103;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tech.tablesaw.api.Table;

class DataSamplerTest {
    @TempDir
    Path tempDirectory;

    @Test
    void samplesTheRequestedNumberOfDistinctCsvFiles() throws Exception {
        Path inputDirectory = Files.createDirectories(tempDirectory.resolve("input"));
        for (int i = 0; i < 12; i++) {
            writeCsv(inputDirectory.resolve("asset-" + i + ".csv"));
        }

        List<Table> samples = DataSampler.sampleCsvs(inputDirectory, 10);

        assertEquals(10, samples.size());
        Set<String> sampledFiles = new HashSet<>();
        for (Table sample : samples) {
            sampledFiles.add(sample.name());
            assertEquals(1, sample.rowCount());
        }
        assertEquals(10, sampledFiles.size());
    }

    @Test
    void reportsWhenThereAreFewerCsvFilesThanRequested() throws Exception {
        Path inputDirectory = Files.createDirectories(tempDirectory.resolve("input"));
        writeCsv(inputDirectory.resolve("only-file.csv"));

        assertThrows(
            IOException.class,
            () -> DataSampler.sampleCsvs(inputDirectory, 10));
    }

    private void writeCsv(Path csvFile) throws Exception {
        Files.writeString(csvFile, "Date,Close\n2024-01-01,10\n");
    }
}
