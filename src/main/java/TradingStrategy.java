abstract class TradingStrategy{
    public abstract String getStrategyName();
    public abstract void stockSelection();
    public abstract double stockAllocation();
    public abstract void decision();
}

