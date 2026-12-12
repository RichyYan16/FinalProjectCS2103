package cs2103;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Ranks positive model predictions and weights selected assets by inverse volatility.
 */
public final class MachineLearningStrategy extends TradingStrategy {
    /**
     * Candidate symbol and the prediction and volatility used to rank and weight it.
     *
     * @param symbol asset symbol
     * @param prediction predicted return
     * @param volatility historical return volatility
     */
    private record Candidate(String symbol, double prediction, double volatility) implements Comparable<Candidate> {
        /**
         * Orders candidates by prediction, then by symbol for deterministic ties.
         *
         * @param other the other value.
         */
        public int compareTo(Candidate other) {
            int result = Double.compare(prediction, other.prediction);
            return result == 0 ? other.symbol.compareTo(symbol) : result;
        }
    }

    /**
     * Trained model used to estimate future returns.
     */
    private final PredictionModel model;
    /**
     * Maximum number of positive-prediction symbols to hold.
     */
    private final int maxHoldings;
    /**
     * Extracts model features from price histories.
     */
    private final FeatureExtractor extractor = new FeatureExtractor();

    /**
     * Creates the strategy with a trained model and a positive holdings limit.
     *
     * @param model the model value.
     * @param maxHoldings the max holdings value.
     */
    public MachineLearningStrategy(PredictionModel model, int maxHoldings) {
        if (maxHoldings < 1) throw new IllegalArgumentException("Maximum holdings must be positive.");
        this.model = java.util.Objects.requireNonNull(model);
        this.maxHoldings = maxHoldings;
    }

    /**
     * Returns the strategy's display name.
     */
    public String getStrategyName() { return "Machine Learning"; }

    /**
     * Selects the highest positive predictions and normalizes inverse-volatility weights.
     *
     * @param histories the histories value.
     */
    public Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories) {
        MaxHeap<Candidate> heap = new MaxHeap<>();
        histories.forEach((symbol, bars) -> {
            if (bars.size() <= FeatureExtractor.LOOKBACK) return;
            double prediction = model.predict(extractor.extract(bars));
            if (prediction > 0) heap.add(new Candidate(symbol, prediction, Indicators.volatility(bars, 20)));
        });
        Map<String, Double> weights = new TreeMap<>();
        double total = 0;
        while (!heap.isEmpty() && weights.size() < maxHoldings) {
            Candidate candidate = heap.removeMax();
            double inverseVolatility = 1 / Math.max(candidate.volatility(), 1e-6);
            weights.put(candidate.symbol(), inverseVolatility);
            total += inverseVolatility;
        }
        double sum = total;
        weights.replaceAll((symbol, value) -> value / sum);
        return weights;
    }
}
