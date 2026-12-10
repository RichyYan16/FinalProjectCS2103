package cs2103;

import static org.junit.jupiter.api.Assertions.*;
import java.io.StringReader;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;

class CoreTest {
    static final LocalDate DAY = LocalDate.of(2024, 1, 1);
    static PriceBar bar(int day, double open, double close) {
        return new PriceBar(DAY.plusDays(day), open, Math.max(open, close), Math.min(open, close), close, 100);
    }
    static List<PriceBar> series(int size) {
        List<PriceBar> bars = new ArrayList<>();
        for (int i = 0; i < size; i++) bars.add(bar(i, 100 + i, 100 + i));
        return bars;
    }
    @Test void queuePreservesOrderAndIteratorDoesNotConsume() {
        LinkedQueue<Integer> queue = new LinkedQueue<>();
        assertThrows(NoSuchElementException.class, queue::dequeue);
        queue.enqueue(1); queue.enqueue(2); queue.enqueue(3);
        List<Integer> seen = new ArrayList<>();
        queue.forEach(seen::add);
        assertEquals(List.of(1, 2, 3), seen);
        assertEquals(3, queue.size());
        assertEquals(1, queue.dequeue()); assertEquals(2, queue.dequeue()); assertEquals(3, queue.dequeue());
        queue.enqueue(4); assertEquals(4, queue.dequeue()); assertTrue(queue.isEmpty());
    }
    @Test void heapRanksDuplicatesAndNegativeValues() {
        MaxHeap<Integer> heap = new MaxHeap<>();
        List<Integer> input = new ArrayList<>();
        Random random = new Random(12);
        for (int i = 0; i < 1000; i++) { int value = random.nextInt(100) - 50; heap.add(value); input.add(value); }
        input.sort(Comparator.reverseOrder());
        for (int value : input) assertEquals(value, heap.removeMax());
        assertTrue(heap.isEmpty()); assertThrows(NoSuchElementException.class, heap::removeMax);
    }
    @Test void indicatorsMatchHandCalculations() {
        List<PriceBar> bars = List.of(bar(0, 100, 100), bar(1, 110, 110), bar(2, 99, 99));
        assertEquals(104.5, Indicators.movingAverage(bars, 2), 1e-10);
        assertEquals(-0.01, Indicators.momentum(bars, 2), 1e-10);
        assertEquals(Math.sqrt(0.02), Indicators.volatility(bars, 2), 1e-10);
        assertThrows(IllegalArgumentException.class, () -> Indicators.volatility(bars, 3));
    }
    @Test void regressionLearnsSyntheticRelationshipAndResetsOnRetraining() {
        RidgeRegression model = new RidgeRegression(0, 0.05, 2000);
        assertThrows(IllegalStateException.class, () -> model.predict(new double[] { 1 }));
        double[][] x = new double[100][2]; double[] y = new double[100];
        for (int i = 0; i < 100; i++) { x[i] = new double[] { i, 7 }; y[i] = 2 * i + 3; }
        model.train(x, y);
        assertEquals(107, model.predict(new double[] { 52, 7 }), 1e-6);
        Arrays.fill(y, 5); model.train(x, y);
        assertEquals(5, model.predict(new double[] { 52, 7 }), 1e-6);
        assertThrows(IllegalArgumentException.class, () -> model.predict(new double[] { Double.NaN, 7 }));
    }
    @Test void regularizationShrinksCoefficients() {
        double[][] x = { { -2 }, { -1 }, { 0 }, { 1 }, { 2 } };
        double[] y = { -4, -2, 0, 2, 4 };
        RidgeRegression ordinary = new RidgeRegression(0, 0.05, 2000);
        RidgeRegression ridge = new RidgeRegression(10, 0.01, 2000);
        ordinary.train(x, y); ridge.train(x, y);
        assertTrue(Math.abs(ridge.predict(new double[] { 2 })) < Math.abs(ordinary.predict(new double[] { 2 })));
    }
    @Test void portfolioPaysFeesOnBothSidesWithoutBorrowing() {
        Portfolio portfolio = new Portfolio(1000, 0.01);
        portfolio.rebalance(Map.of("A", 1.0), Map.of("A", 10.0));
        assertEquals(1000 / 10.1, portfolio.getShares("A"), 1e-8);
        assertEquals(0, portfolio.getCash(), 1e-8);
        portfolio.rebalance(Map.of(), Map.of("A", 20.0));
        assertEquals((1000 / 10.1) * 20 * 0.99, portfolio.getCash(), 1e-8);
        assertEquals(2, portfolio.getTrades().size());
        assertEquals(0, portfolio.getShares("A"));
        assertThrows(IllegalArgumentException.class, () -> new Portfolio(Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> portfolio.rebalance(Map.of("A", Double.NaN), Map.of("A", 10.0)));
    }
    @Test void backtesterUsesNextOpenAndCountsFirstDayCosts() {
        List<PriceBar> bars = List.of(bar(0, 10, 10), bar(1, 20, 30), bar(2, 30, 40));
        BacktestResult result = new Backtester().run(new BuyHold(), Map.of("A", bars), 1000, 0.01, DAY.plusDays(1), DAY.plusDays(2));
        assertEquals(1, result.getTrades().size());
        assertEquals(20, result.getTrades().get(0).price());
        assertEquals(DAY.plusDays(1), result.getTrades().get(0).date());
        assertEquals(1000 / 1.01 * 2, result.getFinalValue(), 1e-8);
        assertEquals(result.getFinalValue() / 1000 - 1, result.totalReturn(), 1e-8);
        BacktestResult flat = new Backtester().run(new BuyHold(), Map.of("A", List.of(bar(0, 10, 10), bar(1, 10, 10))),
            1000, 0.01, DAY.plusDays(1), DAY.plusDays(1));
        assertEquals(1 - 1 / 1.01, flat.maxDrawdown(), 1e-10);
        assertEquals(-flat.maxDrawdown(), flat.totalReturn(), 1e-10);
    }
    @Test void futurePricesCannotChangeEarlierDecisions() {
        List<PriceBar> original = series(60);
        List<PriceBar> changed = new ArrayList<>(original);
        for (int i = 45; i < 60; i++) changed.set(i, bar(i, 10, 10));
        Backtester engine = new Backtester();
        BacktestResult a = engine.run(new MovingAverage(2, 5), Map.of("A", original), 1000, 0.001);
        BacktestResult b = engine.run(new MovingAverage(2, 5), Map.of("A", changed), 1000, 0.001);
        assertEquals(a.getValues().subList(0, 45), b.getValues().subList(0, 45));
        assertEquals(a.getTrades().stream().filter(t -> t.date().isBefore(DAY.plusDays(45))).toList(),
            b.getTrades().stream().filter(t -> t.date().isBefore(DAY.plusDays(45))).toList());
    }
    @Test void missingBarsDelayOrdersUntilTheSymbolsNextOpen() {
        List<PriceBar> a = List.of(bar(0, 10, 10), bar(1, 10, 10), bar(2, 10, 10));
        List<PriceBar> b = List.of(bar(0, 20, 20), bar(2, 25, 25));
        BacktestResult result = new Backtester().run(new BuyHold(), Map.of("A", a, "B", b),
            1000, 0, DAY.plusDays(1), DAY.plusDays(2));
        assertEquals(2, result.getTrades().size());
        Trade delayed = result.getTrades().stream().filter(t -> t.symbol().equals("B")).findFirst().orElseThrow();
        assertEquals(DAY.plusDays(2), delayed.date());
        assertEquals(25, delayed.price());
        assertEquals(1000, result.getFinalValue(), 1e-8);
    }
    @Test void sellsHappenBeforeBuysAndDrawdownUsesPreviousPeak() {
        Portfolio portfolio = new Portfolio(1000, 0.01);
        portfolio.rebalance(Map.of("A", 1.0), Map.of("A", 10.0, "B", 10.0));
        portfolio.rebalance(Map.of("B", 1.0), Map.of("A", 10.0, "B", 10.0));
        assertEquals(0, portfolio.getShares("A"));
        assertTrue(portfolio.getShares("B") > 0);
        assertTrue(portfolio.getCash() >= 0);
        assertEquals("SELL", portfolio.getTrades().get(1).side());
        assertEquals("BUY", portfolio.getTrades().get(2).side());
        BacktestResult result = new BacktestResult(List.of(DAY, DAY.plusDays(1), DAY.plusDays(2)), List.of(100.0, 120.0, 90.0));
        assertEquals(0.25, result.maxDrawdown(), 1e-10);
    }
    @Test void machineLearningUsesInverseVolatilityAndHeapRanking() {
        List<PriceBar> quiet = series(40);
        List<PriceBar> volatileBars = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            double price = 100 + i + 10 * Math.sin(i);
            volatileBars.add(bar(i, price, price));
        }
        PredictionModel positive = new PredictionModel() {
            public void train(double[][] x, double[] y) { }
            public double predict(double[] x) { return 1 + x[4]; }
        };
        var histories = Map.of("QUIET", quiet, "VOLATILE", volatileBars);
        Map<String, Double> both = new MachineLearningStrategy(positive, 2).targetWeights(histories);
        assertEquals(1, both.values().stream().mapToDouble(Double::doubleValue).sum(), 1e-10);
        assertEquals(Indicators.volatility(volatileBars, 20) / Indicators.volatility(quiet, 20),
            both.get("QUIET") / both.get("VOLATILE"), 1e-8);
        assertEquals(Map.of("VOLATILE", 1.0), new MachineLearningStrategy(positive, 1).targetWeights(histories));
    }
    @Test void machineLearningSelectsPositivePredictionsAndWeightsByVolatility() {
        PredictionModel model = new PredictionModel() {
            public void train(double[][] x, double[] y) { }
            public double predict(double[] x) { return x[0]; }
        };
        List<PriceBar> rising = series(40);
        List<PriceBar> falling = new ArrayList<>();
        for (int i = 0; i < 40; i++) falling.add(bar(i, 100 - i, 100 - i));
        Map<String, Double> weights = new MachineLearningStrategy(model, 1).targetWeights(Map.of("UP", rising, "DOWN", falling));
        assertEquals(Map.of("UP", 1.0), weights);
        assertTrue(new MachineLearningStrategy(model, 1).targetWeights(Map.of("DOWN", falling)).isEmpty());
    }
    @Test void csvSortsAndDeduplicatesWhileRejectingBadData() throws Exception {
        String header = "Date,Open,High,Low,Close,Volume\n";
        String one = "2024-01-01,10,11,9,10,100\n";
        String two = "2024-01-02,10,12,9,11,100\n";
        CsvPriceReader reader = new CsvPriceReader();
        List<PriceBar> bars = reader.read(new StringReader(header + two + one + one));
        assertEquals(2, bars.size()); assertEquals(DAY, bars.get(0).getDate());
        assertThrows(IllegalArgumentException.class, () -> reader.read(new StringReader(header + "2024-01-01,NaN,11,9,10,100\n")));
        assertThrows(IllegalArgumentException.class, () -> reader.read(new StringReader(header + one + "2024-01-01,10,12,9,11,100\n")));
        assertThrows(IllegalArgumentException.class, () -> reader.read(new StringReader("version https://git-lfs.github.com/spec/v1\n")));
    }
}
