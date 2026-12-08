import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BuyHold extends TradingStrategy {
    private boolean invested = false;

    @Override
    public String getStrategyName() {
        return "Buy and Hold";
    }

    @Override
    public Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories) {
        Map<String, Double> weights = new HashMap<>();

        // an empty map means no stock data, so we don't invest in anything
        if (invested || histories.isEmpty()) {
            return weights;
        }

        double w = 1.0 / histories.size();

        for (String symbol : histories.keySet()) {
            weights.put(symbol, w);
        }
        
        invested = true;
        return weights;
    }
}