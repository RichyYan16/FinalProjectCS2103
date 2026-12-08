import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public class Backtester {
    public static final double DEFAULT_CASH = 10000.0;
    public static final double DEFAULT_COST = 0.001;

    public BacktestResult run(TradingStrategy strategy, Map<String, List<PriceBar>> data) {
        return run(strategy, data, DEFAULT_CASH, DEFAULT_COST);
    }

    public BacktestResult run(TradingStrategy strategy, Map<String, List<PriceBar>> data,
                              double initialCash, double costRate) {
        Portfolio portfolio = new Portfolio(initialCash, costRate);

        // how many bars of each stock have been revealed to the strategy so far
        Map<String, Integer> revealed = new HashMap<>();
        for (String symbol : data.keySet()) {
            revealed.put(symbol, 0);
        }

        Map<String, Double> pendingWeights = new HashMap<>();
        List<LocalDate> dates = new ArrayList<>();
        List<Double> values = new ArrayList<>();

        for (LocalDate day : getAllDays(data)) {
            Map<String, List<PriceBar>> visible = new TreeMap<>();
            Map<String, Double> openPrices = new HashMap<>();
            Map<String, Double> closePrices = new HashMap<>();

            for (String symbol : data.keySet()) {
                List<PriceBar> bars = data.get(symbol);
                int count = revealed.get(symbol);
                while (count < bars.size() && !bars.get(count).getDate().isAfter(day)) {
                    count++;
                }
                revealed.put(symbol, count);
                if (count == 0) {
                    continue;
                }

                PriceBar latest = bars.get(count - 1);
                closePrices.put(symbol, latest.getClose());
                // if the latest bar is today, we can use the opening price; if it's not, we use the closing price from yesterday
                if (latest.getDate().equals(day)) {
                    openPrices.put(symbol, latest.getOpen());
                } else {
                    openPrices.put(symbol, latest.getClose());
                }
                visible.put(symbol, Collections.unmodifiableList(bars.subList(0, count)));
            }

            // rebalance the portfolio according to the weights that were decided yesterday
            if (!pendingWeights.isEmpty()) {
                portfolio.rebalance(pendingWeights, openPrices);
            }

            dates.add(day);
            values.add(portfolio.value(closePrices));

            // get the new weights for tomorrow
            pendingWeights = strategy.targetWeights(visible);
        }

        return new BacktestResult(dates, values);
    }

    private TreeSet<LocalDate> getAllDays(Map<String, List<PriceBar>> data) {
        TreeSet<LocalDate> days = new TreeSet<>();
        for (List<PriceBar> bars : data.values()) {
            for (PriceBar bar : bars) {
                days.add(bar.getDate());
            }
        }
        return days;
    }
}