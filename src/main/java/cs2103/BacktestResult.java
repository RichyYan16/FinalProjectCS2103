package cs2103;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class BacktestResult {
    private final List<LocalDate> dates;
    private final List<Double> values;
    private final double initialCash;
    private final List<Trade> trades;
    private final Map<String, Double> holdings;
    private final double cash;

    public BacktestResult(List<LocalDate> dates, List<Double> values) {
        this(dates, values, values.isEmpty() ? 0 : values.get(0), List.of(), Map.of(), 0);
    }
    public BacktestResult(List<LocalDate> dates, List<Double> values, double initialCash,
                          List<Trade> trades, Map<String, Double> holdings, double cash) {
        if (dates.isEmpty() || dates.size() != values.size() || !Double.isFinite(initialCash) || initialCash <= 0)
            throw new IllegalArgumentException("A result requires dates, values and positive starting cash.");
        this.dates = List.copyOf(dates);
        this.values = List.copyOf(values);
        this.initialCash = initialCash;
        this.trades = List.copyOf(trades);
        this.holdings = Map.copyOf(holdings);
        this.cash = cash;
    }
    public List<LocalDate> getDates() { return dates; }
    public List<Double> getValues() { return values; }
    public double getInitialCash() { return initialCash; }
    public List<Trade> getTrades() { return trades; }
    public Map<String, Double> getHoldings() { return holdings; }
    public double getCash() { return cash; }
    public double getFinalValue() { return values.get(values.size() - 1); }
    public double getTotalReturn() { return totalReturn(); }
    public double getMaxDrawdown() { return maxDrawdown(); }
    public double getTotalFees() { return trades.stream().mapToDouble(Trade::fee).sum(); }
    public double totalReturn() { return getFinalValue() / initialCash - 1; }
    public double maxDrawdown() {
        double peak = initialCash;
        double worst = 0;
        for (double value : values) {
            peak = Math.max(peak, value);
            worst = Math.max(worst, (peak - value) / peak);
        }
        return worst;
    }
}
