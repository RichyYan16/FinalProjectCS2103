import java.util.List;
import java.util.Map;

abstract class TradingStrategy {
    public abstract String getStrategyName();

    // histories contains only data up to and including day t
    public abstract Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories);
}