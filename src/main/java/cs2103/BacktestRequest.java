package cs2103;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.*;

/**
 * Validated parameters for a backtest API request.
 *
 * @param datasetId identifier of the uploaded dataset
 * @param strategy strategy to evaluate
 * @param symbols symbols to include, or {@code null} to include all
 * @param startDate first evaluation date
 * @param endDate last evaluation date
 * @param trainingEndDate final training date for machine learning
 * @param initialCash starting portfolio cash
 * @param costRate transaction fee rate
 * @param maxHoldings maximum ML positions
 * @param shortWindow short moving-average window
 * @param longWindow long moving-average window
 * @param regularization ridge penalty
 * @param learningRate gradient-descent learning rate
 * @param iterations number of gradient-descent iterations
 * @param min the min value.
 * @param max the max value.
 * @param value the value value.
 * @param inclusive the inclusive value.
 * @param value the value value.
 * @param inclusive the inclusive value.
 */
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
    /**
     * Strategies available to a backtest request.
     */
    public enum Strategy { BUY_AND_HOLD, MOVING_AVERAGE, MACHINE_LEARNING }
}
