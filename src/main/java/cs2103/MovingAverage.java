package cs2103;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Holds equal-weight positions when a symbol's short average exceeds its long average.
 */
public final class MovingAverage extends TradingStrategy {
    /**
     * Number of bars used by the short moving average.
     */
    private final int shortWindow;
    /**
     * Number of bars used by the long moving average.
     */
    private final int longWindow;

    /**
     * Creates the strategy with five-bar and twenty-bar windows.
     */
    public MovingAverage() { this(5, 20); }

    /**
     * Creates the strategy with validated short and long windows.
     *
     * @param shortWindow the short window value.
     * @param longWindow the long window value.
     */
    public MovingAverage(int shortWindow, int longWindow) {
        if (shortWindow < 1 || longWindow <= shortWindow)
            throw new IllegalArgumentException("Moving-average windows must satisfy 0 < short < long.");
        this.shortWindow = shortWindow;
        this.longWindow = longWindow;
    }

    /**
     * Returns the strategy's display name.
     */
    public String getStrategyName() { return "Moving Average"; }

    /**
     * Assigns equal weights to symbols with a rising short-versus-long average.
     *
     * @param histories the histories value.
     */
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
