package br.com.finalcraft.finaleconomy.common.income;

import java.math.BigDecimal;
import java.time.LocalDate;

/** What one origin collected in one currency on one day of the server's zone. Immutable. */
public final class DayTotal {

    private final LocalDate day;
    private final String currency;
    private final String origin;
    private final long count;
    private final BigDecimal total;

    public DayTotal(LocalDate day, String currency, String origin, long count, BigDecimal total) {
        this.day = day;
        this.currency = currency;
        this.origin = origin;
        this.count = count;
        this.total = total;
    }

    public LocalDate getDay() {
        return day;
    }

    /** The currency id, as {@code Currency.getId()} gives it ({@code evernifecore:money}). */
    public String getCurrency() {
        return currency;
    }

    /** Who charged it and why, as {@code Caller.toString()} gives it ({@code bettersellhand:sell/tax}). */
    public String getOrigin() {
        return origin;
    }

    /** How many charges made up the total. */
    public long getCount() {
        return count;
    }

    public BigDecimal getTotal() {
        return total;
    }

    @Override
    public String toString() {
        return day + " " + currency + " " + origin + " x" + count + " = " + total.toPlainString();
    }
}
