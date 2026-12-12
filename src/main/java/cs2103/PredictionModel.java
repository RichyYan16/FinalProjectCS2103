package cs2103;

/**
 * Contract for models that learn from feature vectors and predict numeric targets.
 */
public interface PredictionModel {
    /**
     * Fits the model to the supplied feature rows and target values.
     */
    void train(double[][] features, double[] targets);

    /**
     * Predicts a target value for one feature vector.
     */
    double predict(double[] features);
}
