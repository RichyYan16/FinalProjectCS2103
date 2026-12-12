package cs2103;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import tech.tablesaw.api.Table;

/**
 * Cleans source stock and ETF CSV files into the cleaned-data directory.
 */
public class DataCleaning {    
    /**
     * Cleans CSV files in the source folders and writes them to cleaned-data.
     *
     * @param args the args value.
     */
    public static void main(String[] args) throws IOException {
        Path input = Path.of("src/main/data");
        Path output = Path.of("src/main/cleaned-data");

        for (String folder : new String[]{"stocks", "etfs"}){
            try (Stream<Path> files = Files.walk(input.resolve(folder))){
                files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".csv"))
                .forEach(file -> {
                    try{
                        Table data = Table.read().csv(file.toFile());
                        data = dataCleaning(data);
                        Path destination = output.resolve(input.relativize(file));
                        Files.createDirectories(destination.getParent());
                        data.write().csv(destination.toFile());
                    } catch (Exception e){
                        System.err.println("Failed: " + file + " - " + e.getMessage());
                    }
                });
            }
        }
    }

    /**
     * Removes incomplete, invalid, and duplicate rows, then sorts by date.
     *
     * @param data the data value.
     */
    public static Table dataCleaning(Table data){
        data = data.dropRowsWithMissingValues();
        data = data.dropWhere(
            data.numberColumn("High").isLessThan(data.numberColumn("Low"))
            .or(data.numberColumn("Close").isLessThanOrEqualTo(0))
            .or(data.numberColumn("Open").isLessThanOrEqualTo(0)));
            
        data = data.dropDuplicateRows();
        data = data.sortAscendingOn("Date");
        return data;
    }
}
