import java.time.LocalDate;
import java.util.List;

public class BacktestResult {
    private final List<LocalDate> dates;
    private final List<Double> values;

    public BacktestResult(List<LocalDate> dates, List<Double> values) {
        this.dates = dates;
        this.values = values;
    }

    public List<LocalDate> getDates() {
        return dates;
    }

    public List<Double> getValues() {
        return values;
    }

    public double totalReturn() {
        double start = values.get(0);
        double end = values.get(values.size() - 1);
        return end / start - 1;
    }

    // calculate the largest drawdown, which is the largest decline in the portfolio value
    public double maxDrawdown() {
        double peak = values.get(0);
        double worst = 0;
        for (double value : values) {
            if (value > peak) {
                peak = value;
            }
            double drawdown = (peak - value) / peak;
            if (drawdown > worst) {
                worst = drawdown;
            }
        }
        return worst;
    }
}