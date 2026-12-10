package cs2103;

import java.util.List;

public final class Indicators {
    private Indicators() { }

    public static double movingAverage(List<PriceBar> bars, int window) {
        checkWindow(bars, window, 0);
        double sum = 0;
        for (int i = bars.size() - window; i < bars.size(); i++) sum += bars.get(i).getClose();
        return sum / window;
    }

    public static double momentum(List<PriceBar> bars, int window) {
        checkWindow(bars, window, 1);
        return bars.get(bars.size() - 1).getClose() / bars.get(bars.size() - 1 - window).getClose() - 1;
    }

    public static double volatility(List<PriceBar> bars, int window) {
        checkWindow(bars, window, 1);
        if (window < 2) throw new IllegalArgumentException("Volatility needs at least two returns.");
        double sum = 0;
        double squares = 0;
        for (int i = bars.size() - window; i < bars.size(); i++) {
            double change = bars.get(i).getClose() / bars.get(i - 1).getClose() - 1;
            sum += change;
            squares += change * change;
        }
        return Math.sqrt(Math.max(0, (squares - sum * sum / window) / (window - 1)));
    }

    private static void checkWindow(List<PriceBar> bars, int window, int extra) {
        if (window < 1 || bars.size() < window + extra)
            throw new IllegalArgumentException("Insufficient history for window " + window + ".");
    }
}
