package cs2103;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class MovingAverage extends TradingStrategy {
    private final int shortWindow;
    private final int longWindow;

    public MovingAverage() { this(5, 20); }
    public MovingAverage(int shortWindow, int longWindow) {
        if (shortWindow < 1 || longWindow <= shortWindow)
            throw new IllegalArgumentException("Moving-average windows must satisfy 0 < short < long.");
        this.shortWindow = shortWindow;
        this.longWindow = longWindow;
    }
    public String getStrategyName() { return "Moving Average"; }
    public Map<String, Double> targetWeights(Map<String, List<PriceBar>> histories) {
        Map<String, Double> weights = new TreeMap<>();
        histories.forEach((symbol, bars) -> {
            if (bars.size() >= longWindow && Indicators.movingAverage(bars, shortWindow)
                    > Indicators.movingAverage(bars, longWindow)) weights.put(symbol, 1.0);
        });
        int count = weights.size();
        weights.replaceAll((symbol, weight) -> 1.0 / count);
        return weights;
    }
}
