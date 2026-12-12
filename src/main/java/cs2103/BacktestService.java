package cs2103;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;

/**
 * Selects data, trains the requested strategy, and runs its buy-and-hold comparison.
 */
@Service
public final class BacktestService {
    /**
     * Results of a strategy run and its buy-and-hold baseline.
     *
     * @param strategy display name of the selected strategy
     * @param startDate first evaluation date
     * @param endDate last evaluation date
     * @param trainingEndDate training cutoff, when applicable
     * @param trainingSamples number of model training samples
     * @param result selected strategy result
     * @param buyAndHold buy-and-hold baseline result
     */
    public record Comparison(String strategy, LocalDate startDate, LocalDate endDate,
                             LocalDate trainingEndDate, int trainingSamples,
                             BacktestResult result, BacktestResult buyAndHold) { }

    /**
     * Provides access to uploaded price datasets.
     */
    private final DatasetStore datasets;

    /**
     * Creates the service with its dataset store.
     *
     * @param datasets the datasets value.
     */
    public BacktestService(DatasetStore datasets) { this.datasets = datasets; }

    /**
     * Validates the request and runs the selected strategy and baseline.
     *
     * @param request the request value.
     */
    public Comparison run(BacktestRequest request) {
        if (request.startDate().isAfter(request.endDate())) throw new IllegalArgumentException("Start date must not follow end date.");
        Map<String, List<PriceBar>> available = datasets.get(request.datasetId()).prices();
        Map<String, List<PriceBar>> selected = new TreeMap<>();
        if (request.symbols() == null) selected.putAll(available);
        else for (String input : request.symbols()) {
            String symbol = input.toUpperCase(java.util.Locale.ROOT);
            if (!available.containsKey(symbol)) throw new IllegalArgumentException("Unknown symbol: " + symbol);
            if (selected.put(symbol, available.get(symbol)) != null) throw new IllegalArgumentException("Duplicate symbol: " + symbol);
        }
        for (var entry : selected.entrySet()) {
            boolean hasHistory = entry.getValue().stream().anyMatch(b -> b.getDate().isBefore(request.startDate()));
            boolean hasEvaluation = entry.getValue().stream().anyMatch(b -> !b.getDate().isBefore(request.startDate())
                && !b.getDate().isAfter(request.endDate()));
            if (!hasHistory || !hasEvaluation)
                throw new IllegalArgumentException(entry.getKey() + " needs history before the start and prices in the evaluation period.");
        }
        TradingStrategy strategy;
        int trainingSamples = 0;
        switch (request.strategy()) {
            case BUY_AND_HOLD -> strategy = new BuyHold();
            case MOVING_AVERAGE -> strategy = new MovingAverage(or(request.shortWindow(), 5), or(request.longWindow(), 20));
            case MACHINE_LEARNING -> {
                LocalDate cutoff = request.trainingEndDate();
                if (cutoff == null || !cutoff.isBefore(request.startDate()))
                    throw new IllegalArgumentException("Machine learning requires trainingEndDate before startDate.");
                List<double[]> features = new ArrayList<>();
                List<Double> targets = new ArrayList<>();
                FeatureExtractor extractor = new FeatureExtractor();
                for (List<PriceBar> bars : selected.values()) {
                    for (int i = FeatureExtractor.LOOKBACK; i + 1 < bars.size(); i++) {
                        if (bars.get(i + 1).getDate().isAfter(cutoff)) break;
                        features.add(extractor.extract(bars.subList(0, i + 1)));
                        targets.add(bars.get(i + 1).getClose() / bars.get(i).getClose() - 1);
                    }
                }
                trainingSamples = features.size();
                if (trainingSamples < 30) throw new IllegalArgumentException("At least 30 training samples are required after the 20-bar lookback.");
                if ((long) trainingSamples * or(request.iterations(), 2000) > 100_000_000L)
                    throw new IllegalArgumentException("Training request is too large; reduce the training period or iterations.");
                RidgeRegression model = new RidgeRegression(or(request.regularization(), 0.01),
                    or(request.learningRate(), 0.01), or(request.iterations(), 2000));
                model.train(features.toArray(double[][]::new), targets.stream().mapToDouble(Double::doubleValue).toArray());
                strategy = new MachineLearningStrategy(model, or(request.maxHoldings(), 5));
            }
            default -> throw new IllegalArgumentException("Unknown strategy.");
        }
        double cash = or(request.initialCash(), Backtester.DEFAULT_CASH);
        double cost = or(request.costRate(), Backtester.DEFAULT_COST);
        Backtester engine = new Backtester();
        BacktestResult result = engine.run(strategy, selected, cash, cost, request.startDate(), request.endDate());
        BacktestResult baseline = engine.run(new BuyHold(), selected, cash, cost, request.startDate(), request.endDate());
        return new Comparison(strategy.getStrategyName(), request.startDate(), request.endDate(),
            request.strategy() == BacktestRequest.Strategy.MACHINE_LEARNING ? request.trainingEndDate() : null,
            trainingSamples, result, baseline);
    }

    /**
     * Returns an integer setting or its default when absent.
     *
     * @param value the value value.
     * @param fallback the fallback value.
     */
    private int or(Integer value, int fallback) { return value == null ? fallback : value; }

    /**
     * Returns a decimal setting or its default when absent.
     *
     * @param value the value value.
     * @param fallback the fallback value.
     */
    private double or(Double value, double fallback) { return value == null ? fallback : value; }
}
