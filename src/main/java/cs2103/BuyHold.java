package cs2103;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class BuyHold extends TradingStrategy {
    private boolean invested;
    public String getStrategyName() { return "Buy and Hold"; }
    public Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories) {
        if (invested || histories.isEmpty()) return null;
        Map<String, Double> weights = new TreeMap<>();
        histories.keySet().forEach(symbol -> weights.put(symbol, 1.0 / histories.size()));
        invested = true;
        return weights;
    }
}
