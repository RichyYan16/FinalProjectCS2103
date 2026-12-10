package cs2103;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class MachineLearningStrategy extends TradingStrategy {
    private record Candidate(String symbol, double prediction, double volatility) implements Comparable<Candidate> {
        public int compareTo(Candidate other) {
            int result = Double.compare(prediction, other.prediction);
            return result == 0 ? other.symbol.compareTo(symbol) : result;
        }
    }
    private final PredictionModel model;
    private final int maxHoldings;
    private final FeatureExtractor extractor = new FeatureExtractor();

    public MachineLearningStrategy(PredictionModel model, int maxHoldings) {
        if (maxHoldings < 1) throw new IllegalArgumentException("Maximum holdings must be positive.");
        this.model = java.util.Objects.requireNonNull(model);
        this.maxHoldings = maxHoldings;
    }
    public String getStrategyName() { return "Machine Learning"; }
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
