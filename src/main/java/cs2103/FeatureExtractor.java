package cs2103;

import java.util.List;

/**
 * Builds return, trend, and volatility features from a price history.
 */
public final class FeatureExtractor {
    /**
     * Number of historical bars required to calculate all features.
     */
    public static final int LOOKBACK = 20;

    /**
     * Extracts five model features from the end of the supplied history.
     *
     * @param bars the bars value.
     */
    public double[] extract(List<PriceBar> bars) {
        double close = bars.get(bars.size() - 1).getClose();
        return new double[] { Indicators.momentum(bars, 1), Indicators.momentum(bars, 5),
            Indicators.momentum(bars, LOOKBACK), close / Indicators.movingAverage(bars, LOOKBACK) - 1,
            Indicators.volatility(bars, LOOKBACK) };
    }
}
