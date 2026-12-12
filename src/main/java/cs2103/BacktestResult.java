package cs2103;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Immutable performance series, trades, and ending portfolio state from a backtest.
 */
public final class BacktestResult {
    /**
     * Evaluation dates corresponding to the portfolio values.
     */
    private final List<LocalDate> dates;
    /**
     * Portfolio value at each evaluation date.
     */
    private final List<Double> values;
    /**
     * Cash invested at the beginning of the backtest.
     */
    private final double initialCash;
    /**
     * Trades executed during the backtest.
     */
    private final List<Trade> trades;
    /**
     * Shares held at the end of the backtest, keyed by symbol.
     */
    private final Map<String, Double> holdings;
    /**
     * Cash remaining at the end of the backtest.
     */
    private final double cash;

    /**
     * Creates a result with only its date and value series.
     *
     * @param dates the dates value.
     * @param values the values value.
     */
    public BacktestResult(List<LocalDate> dates, List<Double> values) {
        this(dates, values, values.isEmpty() ? 0 : values.get(0), List.of(), Map.of(), 0);
    }

    /**
     * Creates a result with performance, trades, holdings, and ending cash.
     *
     * @param dates the dates value.
     * @param values the values value.
     * @param initialCash the initial cash value.
     * @param trades the trades value.
     * @param holdings the holdings value.
     * @param cash the cash value.
     */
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

    /**
     * Returns the evaluation dates.
     */
    public List<LocalDate> getDates() { return dates; }

    /**
     * Returns portfolio values aligned with the evaluation dates.
     */
    public List<Double> getValues() { return values; }

    /**
     * Returns the starting cash amount.
     */
    public double getInitialCash() { return initialCash; }

    /**
     * Returns the executed trades.
     */
    public List<Trade> getTrades() { return trades; }

    /**
     * Returns ending share quantities keyed by symbol.
     */
    public Map<String, Double> getHoldings() { return holdings; }

    /**
     * Returns ending cash.
     */
    public double getCash() { return cash; }

    /**
     * Returns the portfolio value on the final evaluation date.
     */
    public double getFinalValue() { return values.get(values.size() - 1); }

    /**
     * Returns the total return as a fraction of initial cash.
     */
    public double getTotalReturn() { return totalReturn(); }

    /**
     * Returns the maximum peak-to-trough drawdown as a fraction.
     */
    public double getMaxDrawdown() { return maxDrawdown(); }

    /**
     * Returns the sum of fees charged on all trades.
     */
    public double getTotalFees() { return trades.stream().mapToDouble(Trade::fee).sum(); }

    /**
     * Calculates final value divided by initial cash, minus one.
     */
    public double totalReturn() { return getFinalValue() / initialCash - 1; }

    /**
     * Calculates the largest fractional decline from a prior portfolio peak.
     */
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
