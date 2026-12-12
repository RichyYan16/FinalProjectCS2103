package cs2103;

import java.util.List;
import java.util.Map;

/**
 * Base type for strategies that turn observed histories into target portfolio weights.
 */
public abstract class TradingStrategy {
    /**
     * Returns a human-readable strategy name.
     */
    public abstract String getStrategyName();

    /**
     * Calculates target portfolio weights from observed price histories.
     * A {@code null} result keeps current holdings; an empty map requests all cash.
     *
     * @param histories the histories value.
     */
    public abstract Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories);
}
