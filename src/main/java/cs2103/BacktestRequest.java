package cs2103;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.*;

public record BacktestRequest(
    @NotNull UUID datasetId,
    @NotNull Strategy strategy,
    @Size(min = 1, max = 100) List<@NotBlank String> symbols,
    @NotNull LocalDate startDate,
    @NotNull LocalDate endDate,
    LocalDate trainingEndDate,
    @Positive @DecimalMax("1000000000000") Double initialCash,
    @DecimalMin("0") @DecimalMax(value = "1", inclusive = false) Double costRate,
    @Min(1) @Max(100) Integer maxHoldings,
    @Min(1) @Max(1000) Integer shortWindow,
    @Min(2) @Max(5000) Integer longWindow,
    @DecimalMin("0") @DecimalMax("100") Double regularization,
    @DecimalMin(value = "0", inclusive = false) @DecimalMax("0.1") Double learningRate,
    @Min(1) @Max(10000) Integer iterations) {
    public enum Strategy { BUY_AND_HOLD, MOVING_AVERAGE, MACHINE_LEARNING }
}
