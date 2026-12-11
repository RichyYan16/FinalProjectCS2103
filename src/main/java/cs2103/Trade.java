package cs2103;

import java.time.LocalDate;

/**
 * Immutable record of an executed portfolio trade and its transaction fee.
 *
 * @param date execution date, or {@code null} when no date was supplied
 * @param symbol traded asset symbol
 * @param side trade direction
 * @param shares absolute number of shares traded
 * @param price execution price per share
 * @param fee transaction fee
 */
public record Trade(LocalDate date, String symbol, String side, double shares, double price, double fee) { }
