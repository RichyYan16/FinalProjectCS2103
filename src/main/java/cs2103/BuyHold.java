package cs2103;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Invests equally across available symbols once and keeps those positions.
 */
public class BuyHold extends TradingStrategy {
    /**
     * Tracks whether the initial allocation has been made.
     */
    private boolean invested;

    /**
     * Returns the strategy's display name.
     */
    public String getStrategyName() { return "Buy and Hold"; }

    /**
     * Allocates equally across symbols on the first nonempty history.
     *
     * @param histories the histories value.
     */
    public Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories) {
        if (invested || histories.isEmpty()) return null;
        Map<String, Double> weights = new TreeMap<>();
        histories.keySet().forEach(symbol -> weights.put(symbol, 1.0 / histories.size()));
        invested = true;
        return weights;
    }
}
