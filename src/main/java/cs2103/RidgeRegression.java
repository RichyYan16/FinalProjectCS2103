package cs2103;

public final class RidgeRegression implements PredictionModel {
    private final double regularization;
    private final double learningRate;
    private final int iterations;
    private double[] means;
    private double[] scales;
    private double[] weights;
    private double intercept;

    public RidgeRegression() { this(0.01, 0.01, 2000); }

    public RidgeRegression(double regularization, double learningRate, int iterations) {
        if (!Double.isFinite(regularization) || regularization < 0 || !Double.isFinite(learningRate)
                || learningRate <= 0 || learningRate > 0.1 || iterations < 1)
            throw new IllegalArgumentException("Invalid regression settings.");
        this.regularization = regularization;
        this.learningRate = learningRate;
        this.iterations = iterations;
    }

    @Override
    public void train(double[][] features, double[] targets) {
        if (features.length == 0 || features.length != targets.length || features[0].length == 0)
            throw new IllegalArgumentException("Training features and targets must have matching nonzero sizes.");
        int n = features.length;
        int dimensions = features[0].length;
        double[] newMeans = new double[dimensions];
        double[] newScales = new double[dimensions];
        for (int i = 0; i < n; i++) {
            validate(features[i], dimensions);
            if (!Double.isFinite(targets[i])) throw new IllegalArgumentException("Targets must be finite.");
            for (int j = 0; j < dimensions; j++) newMeans[j] += features[i][j] / n;
        }
        for (double[] row : features)
            for (int j = 0; j < dimensions; j++) newScales[j] += Math.pow(row[j] - newMeans[j], 2) / n;
        for (int j = 0; j < dimensions; j++) {
            newScales[j] = Math.sqrt(newScales[j]);
            if (newScales[j] < 1e-12) newScales[j] = 1;
        }
        double[][] normalized = new double[n][dimensions];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < dimensions; j++) normalized[i][j] = (features[i][j] - newMeans[j]) / newScales[j];
        double[] fitted = new double[dimensions];
        double bias = 0;
        for (int step = 0; step < iterations; step++) {
            double[] gradient = new double[dimensions];
            double biasGradient = 0;
            for (int i = 0; i < n; i++) {
                double error = bias - targets[i];
                for (int j = 0; j < dimensions; j++) error += fitted[j] * normalized[i][j];
                biasGradient += error / n;
                for (int j = 0; j < dimensions; j++) gradient[j] += error * normalized[i][j] / n;
            }
            bias -= learningRate * biasGradient;
            for (int j = 0; j < dimensions; j++) fitted[j] -= learningRate * (gradient[j] + regularization * fitted[j]);
        }
        validate(fitted, dimensions);
        if (!Double.isFinite(bias)) throw new IllegalArgumentException("Model failed to converge.");
        means = newMeans;
        scales = newScales;
        weights = fitted;
        intercept = bias;
    }

    @Override
    public double predict(double[] features) {
        if (weights == null) throw new IllegalStateException("Train the model before predicting.");
        validate(features, weights.length);
        double result = intercept;
        for (int j = 0; j < weights.length; j++) result += weights[j] * (features[j] - means[j]) / scales[j];
        if (!Double.isFinite(result)) throw new IllegalArgumentException("Prediction is not finite.");
        return result;
    }

    private void validate(double[] row, int dimensions) {
        if (row == null || row.length != dimensions) throw new IllegalArgumentException("Feature dimensions do not match.");
        for (double value : row)
            if (!Double.isFinite(value)) throw new IllegalArgumentException("Features must be finite.");
    }
}
