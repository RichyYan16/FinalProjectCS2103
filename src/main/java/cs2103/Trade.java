package cs2103;

import java.time.LocalDate;

public record Trade(LocalDate date, String symbol, String side, double shares, double price, double fee) { }
