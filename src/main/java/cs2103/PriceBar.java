package cs2103;

import java.time.LocalDate;

/**
 * Immutable, validated OHLCV price data for one trading date.
 */
public class PriceBar {
    /**
     * Trading date represented by this bar.
     */
    private final LocalDate date;
    /**
     * Opening price.
     */
    private final double open;
    /**
     * Highest price.
     */
    private final double high;
    /**
     * Lowest price.
     */
    private final double low;
    /**
     * Closing price.
     */
    private final double close;
    /**
     * Trading volume.
     */
    private final long volume;

    /**
     * Creates a price bar after validating its OHLCV values.
     *
     * @param date the date value.
     * @param open the open value.
     * @param high the high value.
     * @param low the low value.
     * @param close the close value.
     * @param volume the volume value.
     */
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

    /**
     * Returns the trading date.
     */
    public LocalDate getDate() {
        return date; 
    }
    
    /**
     * Returns the opening price.
     */
    public double getOpen() { 
        return open; 
    }
    
    /**
     * Returns the highest price.
     */
    public double getHigh() { 
        return high; 
    }
    
    /**
     * Returns the lowest price.
     */
    public double getLow() { 
        return low; 
    }
    
    /**
     * Returns the closing price.
     */
    public double getClose() { 
        return close; 
    }
    
    /**
     * Returns the trading volume.
     */
    public long getVolume() { 
        return volume; 
    }
}