import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Portfolio {
    private static final double TOLERANCE = 0.000001;

    private double cash;
    private final double costRate;
    private final Map<String, Double> shares = new HashMap<>();

    public Portfolio(double initialCash, double costRate) {
        if (initialCash <= 0 || costRate < 0) {
            throw new IllegalArgumentException("Cash must be positive and cost rate cannot be negative.");
        }
        this.cash = initialCash;
        this.costRate = costRate;
    }

    public double getCash() {
        return cash;
    }

    public double getShares(String symbol) {
        return shares.getOrDefault(symbol, 0.0);
    }

    public double value(Map<String, Double> prices) {
        double total = cash;
        for (String symbol : shares.keySet()) {
            total += shares.get(symbol) * prices.get(symbol);
        }
        return total;
    }

    public void rebalance(Map<String, Double> weights, Map<String, Double> prices) {
        checkWeights(weights);
        double total = value(prices);

        Set<String> symbols = new HashSet<>(shares.keySet());
        symbols.addAll(weights.keySet());

        // we have to sell first so that we have cash to buy
        Map<String, Double> buyAmounts = new HashMap<>();
        double totalBuy = 0;
        
        for (String symbol : symbols) {
            Double price = prices.get(symbol);
            if (price == null) {
                continue;
            }
            double target = weights.getOrDefault(symbol, 0.0) * total;
            double current = getShares(symbol) * price;
            if (target < current) {
                double amount = current - target;
                shares.put(symbol, getShares(symbol) - amount / price);
                cash += amount * (1 - costRate);
            } else if (target > current) {
                buyAmounts.put(symbol, target - current);
                totalBuy += target - current;
            }
        }

        // if our cash can't cover the total buy amount, we scale down the buy totals
        double scale = 1.0;
        double needed = totalBuy * (1 + costRate);
        if (needed > cash) {
            scale = cash / needed;
        }

        for (String symbol : buyAmounts.keySet()) {
            double amount = buyAmounts.get(symbol) * scale;
            shares.put(symbol, getShares(symbol) + amount / prices.get(symbol));
            cash -= amount * (1 + costRate);
        }
    }

    private void checkWeights(Map<String, Double> weights) {
        double sum = 0;
        for (double w : weights.values()) {
            if (w < 0) {
                throw new IllegalArgumentException("Weights cannot be negative.");
            }
            sum += w;
        }
        if (sum > 1 + TOLERANCE) {
            throw new IllegalArgumentException("Weights cannot sum to more than 1.");
        }
    }
}