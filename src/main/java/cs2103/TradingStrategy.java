package cs2103;

import java.util.List;
import java.util.Map;

public abstract class TradingStrategy {
    public abstract String getStrategyName();

    // Null keeps current holdings; an empty map requests an all-cash portfolio.
    public abstract Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories);
}
