package cs2103;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Exposes dataset management and backtest operations over the REST API.
 */
@RestController
@RequestMapping("/api")
public final class ApiController {
    /**
     * Stores uploaded datasets.
     */
    private final DatasetStore datasets;
    /**
     * Runs backtests against stored datasets.
     */
    private final BacktestService backtests;

    /**
     * Creates the controller with its dataset and backtest services.
     *
     * @param datasets the datasets value.
     * @param backtests the backtests value.
     */
    public ApiController(DatasetStore datasets, BacktestService backtests) {
        this.datasets = datasets;
        this.backtests = backtests;
    }

    /**
     * Returns the API health status.
     */
    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "UP"); }

    /**
     * Lists the strategy identifiers accepted by backtest requests.
     */
    @GetMapping("/strategies")
    public BacktestRequest.Strategy[] strategies() { return BacktestRequest.Strategy.values(); }

    /**
     * Imports CSV files and returns a summary of the new dataset.
     *
     * @param files the files value.
     */
    @PostMapping(value = "/datasets", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DatasetStore.Summary upload(@RequestParam("files") List<MultipartFile> files) throws IOException {
        return datasets.importFiles(files).summary();
    }

    /**
     * Lists summaries of all datasets currently in memory.
     */
    @GetMapping("/datasets")
    public List<DatasetStore.Summary> list() { return datasets.list(); }

    /**
     * Returns the summary for the requested dataset.
     *
     * @param id the id value.
     */
    @GetMapping("/datasets/{id}")
    public DatasetStore.Summary get(@PathVariable UUID id) { return datasets.get(id).summary(); }

    /**
     * Deletes the requested dataset.
     *
     * @param id the id value.
     */
    @DeleteMapping("/datasets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) { datasets.delete(id); }

    /**
     * Runs the requested strategy and its buy-and-hold comparison.
     *
     * @param request the request value.
     */
    @PostMapping("/backtests")
    public BacktestService.Comparison run(@Valid @RequestBody BacktestRequest request) { return backtests.run(request); }
}
