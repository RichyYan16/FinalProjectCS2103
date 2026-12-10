package cs2103;

public interface PredictionModel {
    void train(double[][] features, double[] targets);
    double predict(double[] features);
}
