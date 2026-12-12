package cs2103;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Tracks cash, long positions, transaction fees, and portfolio rebalancing.
 */
public final class Portfolio {
    /**
     * Uninvested cash balance.
     */
    private double cash;
    /**
     * Fee charged as a fraction of each trade's notional value.
     */
    private final double costRate;
    /**
     * Fractional shares held for each symbol.
     */
    private final Map<String, Double> shares = new TreeMap<>();
    /**
     * Trades executed by this portfolio.
     */
    private final List<Trade> trades = new ArrayList<>();

    /**
     * Creates a portfolio with validated starting cash and fee rate.
     *
     * @param initialCash the initial cash value.
     * @param costRate the cost rate value.
     */
    public Portfolio(double initialCash, double costRate) {
        if (!Double.isFinite(initialCash) || initialCash <= 0 || !Double.isFinite(costRate)
                || costRate < 0 || costRate >= 1)
            throw new IllegalArgumentException("Cash must be positive and cost rate must be in [0, 1).");
        cash = initialCash;
        this.costRate = costRate;
    }

    /**
     * Returns the current cash balance.
     */
    public double getCash() { return cash; }

    /**
     * Returns the share quantity held for a symbol.
     *
     * @param symbol the symbol value.
     */
    public double getShares(String symbol) { return shares.getOrDefault(symbol, 0.0); }

    /**
     * Returns an immutable snapshot of the current holdings.
     */
    public Map<String, Double> getHoldings() { return Map.copyOf(shares); }

    /**
     * Returns an immutable snapshot of executed trades.
     */
    public List<Trade> getTrades() { return List.copyOf(trades); }

    /**
     * Calculates portfolio value using the supplied symbol prices.
     *
     * @param prices the prices value.
     */
    public double value(Map<String, Double> prices) {
        double value = cash;
        for (var holding : shares.entrySet()) value += holding.getValue() * price(prices, holding.getKey());
        return value;
    }

    /**
     * Rebalances at the supplied prices, also using them for valuation.
     *
     * @param weights the weights value.
     * @param prices the prices value.
     */
    public void rebalance(Map<String, Double> weights, Map<String, Double> prices) {
        rebalance(weights, prices, prices, null);
    }

    /**
     * Rebalances using separate execution and valuation prices for a given date.
     *
     * @param weights the weights value.
     * @param executionPrices the execution prices value.
     * @param valuationPrices the valuation prices value.
     * @param date the date value.
     */
    public void rebalance(Map<String, Double> weights, Map<String, Double> executionPrices,
                          Map<String, Double> valuationPrices, LocalDate date) {
        double sum = 0;
        for (double weight : weights.values()) {
            if (!Double.isFinite(weight) || weight < 0) throw new IllegalArgumentException("Weights must be finite and nonnegative.");
            sum += weight;
        }
        if (sum > 1 + 1e-9) throw new IllegalArgumentException("Weights cannot sum to more than one.");
        double total = value(valuationPrices);
        TreeSet<String> symbols = new TreeSet<>(shares.keySet());
        symbols.addAll(weights.keySet());
        Map<String, Double> buys = new TreeMap<>();
        double totalBuy = 0;
        for (String symbol : symbols) {
            if (!executionPrices.containsKey(symbol)) continue;
            double price = price(executionPrices, symbol);
            double difference = weights.getOrDefault(symbol, 0.0) * total - getShares(symbol) * price;
            if (difference < -1e-8) execute(symbol, difference / price, price, date);
            else if (difference > 1e-8) {
                buys.put(symbol, difference);
                totalBuy += difference;
            }
        }
        double scale = totalBuy == 0 ? 0 : Math.min(1, Math.max(0, cash) / (totalBuy * (1 + costRate)));
        for (var buy : buys.entrySet()) {
            double price = price(executionPrices, buy.getKey());
            double quantity = buy.getValue() * scale / price;
            if (quantity > 1e-10) execute(buy.getKey(), quantity, price, date);
        }
        if (Math.abs(cash) < 1e-8) cash = 0;
    }

    /**
     * Executes a trade and updates cash, holdings, and the trade log.
     *
     * @param symbol the symbol value.
     * @param quantity the quantity value.
     * @param price the price value.
     * @param date the date value.
     */
    private void execute(String symbol, double quantity, double price, LocalDate date) {
        double fee = Math.abs(quantity * price) * costRate;
        cash -= quantity * price + fee;
        double holding = getShares(symbol) + quantity;
        if (Math.abs(holding) < 1e-10) shares.remove(symbol);
        else shares.put(symbol, holding);
        trades.add(new Trade(date, symbol, quantity > 0 ? "BUY" : "SELL", Math.abs(quantity), price, fee));
    }

    /**
     * Returns a validated price for a symbol from the supplied map.
     *
     * @param prices the prices value.
     * @param symbol the symbol value.
     */
    private double price(Map<String, Double> prices, String symbol) {
        Double value = prices.get(symbol);
        if (value == null || !Double.isFinite(value) || value <= 0)
            throw new IllegalArgumentException("Missing or invalid price for " + symbol + ".");
        return value;
    }
}
