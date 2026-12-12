package cs2103;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Simulates strategy orders against historical prices and records portfolio performance.
 */
public final class Backtester {
    /**
     * Default starting cash for backtests.
     */
    public static final double DEFAULT_CASH = 10000;
    /**
     * Default transaction fee rate for backtests.
     */
    public static final double DEFAULT_COST = 0.001;

    /**
     * Order weights and symbols still waiting for an executable opening price.
     *
     * @param weights target portfolio weights
     * @param remaining symbols awaiting an available opening price
     */
    private record PendingOrder(Map<String, Double> weights, java.util.Set<String> remaining) { }

    /**
     * Runs a strategy with the default cash and transaction fee.
     *
     * @param strategy the strategy value.
     * @param data the data value.
     */
    public BacktestResult run(TradingStrategy strategy, Map<String, List<PriceBar>> data) {
        return run(strategy, data, DEFAULT_CASH, DEFAULT_COST);
    }

    /**
     * Runs a strategy over all dates using the supplied cash and transaction fee.
     *
     * @param strategy the strategy value.
     * @param data the data value.
     * @param initialCash the initial cash value.
     * @param costRate the cost rate value.
     */
    public BacktestResult run(TradingStrategy strategy, Map<String, List<PriceBar>> data,
                              double initialCash, double costRate) {
        return run(strategy, data, initialCash, costRate, LocalDate.MIN, LocalDate.MAX);
    }

    /**
     * Runs a strategy over the inclusive evaluation date range.
     *
     * @param strategy the strategy value.
     * @param data the data value.
     * @param initialCash the initial cash value.
     * @param costRate the cost rate value.
     * @param start the start value.
     * @param end the end value.
     */
    public BacktestResult run(TradingStrategy strategy, Map<String, List<PriceBar>> data,
                              double initialCash, double costRate, LocalDate start, LocalDate end) {
        if (strategy == null || data.isEmpty() || start == null || end == null || start.isAfter(end))
            throw new IllegalArgumentException("Supply a strategy, price histories and an ordered date range.");
        TreeSet<LocalDate> days = new TreeSet<>();
        Map<String, Integer> counts = new TreeMap<>();
        Map<String, List<PriceBar>> histories = new TreeMap<>();
        Map<String, Double> lastPrices = new TreeMap<>();
        for (var entry : data.entrySet()) {
            List<PriceBar> bars = entry.getValue();
            LocalDate previous = null;
            int beforeStart = 0;
            for (PriceBar bar : bars) {
                if (previous != null && !bar.getDate().isAfter(previous))
                    throw new IllegalArgumentException("Price histories must have unique ascending dates.");
                previous = bar.getDate();
                if (bar.getDate().isBefore(start)) beforeStart++;
                else if (!bar.getDate().isAfter(end)) days.add(bar.getDate());
            }
            counts.put(entry.getKey(), beforeStart);
            if (beforeStart > 0) {
                histories.put(entry.getKey(), Collections.unmodifiableList(bars.subList(0, beforeStart)));
                lastPrices.put(entry.getKey(), bars.get(beforeStart - 1).getClose());
            }
        }
        if (days.isEmpty()) throw new IllegalArgumentException("No prices in the evaluation period.");
        Portfolio portfolio = new Portfolio(initialCash, costRate);
        LinkedQueue<PendingOrder> pending = new LinkedQueue<>();
        enqueue(strategy, histories, pending, portfolio);
        List<LocalDate> dates = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (LocalDate day : days) {
            Map<String, Double> opens = new TreeMap<>();
            Map<String, Double> marks = new TreeMap<>(lastPrices);
            for (var entry : data.entrySet()) {
                int count = counts.get(entry.getKey());
                if (count < entry.getValue().size() && entry.getValue().get(count).getDate().equals(day)) {
                    double open = entry.getValue().get(count).getOpen();
                    opens.put(entry.getKey(), open);
                    marks.put(entry.getKey(), open);
                }
            }
            if (!pending.isEmpty()) {
                PendingOrder order = pending.dequeue();
                Map<String, Double> executable = new TreeMap<>(opens);
                executable.keySet().retainAll(order.remaining());
                portfolio.rebalance(order.weights(), executable, marks, day);
                java.util.Set<String> remaining = new TreeSet<>(order.remaining());
                remaining.removeAll(executable.keySet());
                if (!remaining.isEmpty()) pending.enqueue(new PendingOrder(order.weights(), remaining));
            }
            for (var entry : data.entrySet()) {
                String symbol = entry.getKey();
                int count = counts.get(symbol);
                if (opens.containsKey(symbol)) {
                    lastPrices.put(symbol, entry.getValue().get(count).getClose());
                    count++;
                    counts.put(symbol, count);
                    histories.put(symbol, Collections.unmodifiableList(entry.getValue().subList(0, count)));
                }
            }
            dates.add(day);
            values.add(portfolio.value(lastPrices));
            if (!day.equals(days.last())) enqueue(strategy, histories, pending, portfolio);
        }
        return new BacktestResult(dates, values, initialCash, portfolio.getTrades(), portfolio.getHoldings(), portfolio.getCash());
    }

    /**
     * Replaces pending targets when the strategy produces a new target allocation.
     *
     * @param strategy the strategy value.
     * @param histories the histories value.
     * @param pending the pending value.
     * @param portfolio the portfolio value.
     */
    private void enqueue(TradingStrategy strategy, Map<String, List<PriceBar>> histories,
                         LinkedQueue<PendingOrder> pending, Portfolio portfolio) {
        Map<String, Double> weights = strategy.targetWeights(Collections.unmodifiableMap(histories));
        if (weights != null) {
            while (!pending.isEmpty()) pending.dequeue();
            java.util.Set<String> remaining = new TreeSet<>(portfolio.getHoldings().keySet());
            remaining.addAll(weights.keySet());
            pending.enqueue(new PendingOrder(Map.copyOf(weights), remaining));
        }
    }
}
