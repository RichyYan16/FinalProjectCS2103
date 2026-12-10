package cs2103;

import java.time.LocalDate;

public class PriceBar {
    private final LocalDate date;
    private final double open;
    private final double high;
    private final double low;
    private final double close;
    private final long volume;

    public PriceBar(LocalDate date, double open, double high, double low, double close, long volume) {
        if (date == null || !Double.isFinite(open) || !Double.isFinite(high) || !Double.isFinite(low)
                || !Double.isFinite(close) || open <= 0 || low <= 0 || close <= 0
                || high < Math.max(open, close) || low > Math.min(open, close) || volume < 0)
            throw new IllegalArgumentException("Invalid OHLCV price bar.");
        this.date = date;
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
    }

    public LocalDate getDate() {
        return date; 
    }
    
    public double getOpen() { 
        return open; 
    }
    
    public double getHigh() { 
        return high; 
    }
    
    public double getLow() { 
        return low; 
    }
    
    public double getClose() { 
        return close; 
    }
    
    public long getVolume() { 
        return volume; 
    }
}