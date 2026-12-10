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

@RestController
@RequestMapping("/api")
public final class ApiController {
    private final DatasetStore datasets;
    private final BacktestService backtests;
    public ApiController(DatasetStore datasets, BacktestService backtests) {
        this.datasets = datasets;
        this.backtests = backtests;
    }
    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "UP"); }
    @GetMapping("/strategies")
    public BacktestRequest.Strategy[] strategies() { return BacktestRequest.Strategy.values(); }
    @PostMapping(value = "/datasets", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DatasetStore.Summary upload(@RequestParam("files") List<MultipartFile> files) throws IOException {
        return datasets.importFiles(files).summary();
    }
    @GetMapping("/datasets")
    public List<DatasetStore.Summary> list() { return datasets.list(); }
    @GetMapping("/datasets/{id}")
    public DatasetStore.Summary get(@PathVariable UUID id) { return datasets.get(id).summary(); }
    @DeleteMapping("/datasets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) { datasets.delete(id); }
    @PostMapping("/backtests")
    public BacktestService.Comparison run(@Valid @RequestBody BacktestRequest request) { return backtests.run(request); }
}
