package cs2103;

import java.util.List;

public final class FeatureExtractor {
    public static final int LOOKBACK = 20;
    public double[] extract(List<PriceBar> bars) {
        double close = bars.get(bars.size() - 1).getClose();
        return new double[] { Indicators.momentum(bars, 1), Indicators.momentum(bars, 5),
            Indicators.momentum(bars, LOOKBACK), close / Indicators.movingAverage(bars, LOOKBACK) - 1,
            Indicators.volatility(bars, LOOKBACK) };
    }
}
