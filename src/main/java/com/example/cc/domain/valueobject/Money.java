package com.example.cc.domain.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * An immutable amount of money. The amount is never null and is always
 * normalized to two decimals (half-even), so equal amounts are always {@link #equals equal}
 * regardless of the scale they were created with.
 */
public class Money {
    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_EVEN;

    private final BigDecimal amount;

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money(BigDecimal amount) {
        Objects.requireNonNull(amount, "Money amount must not be null");
        this.amount = amount.setScale(SCALE, ROUNDING_MODE);
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount);
    }

    public boolean isGreaterThanZero() {
        return this.amount.signum() > 0;
    }

    public boolean isGreaterThan(Money money) {
        Objects.requireNonNull(money, "Money to compare with must not be null");
        return this.amount.compareTo(money.amount) > 0;
    }

    public Money add(Money money) {
        Objects.requireNonNull(money, "Money to add must not be null");
        return new Money(this.amount.add(money.amount));
    }

    public Money subtract(Money money) {
        Objects.requireNonNull(money, "Money to subtract must not be null");
        return new Money(this.amount.subtract(money.amount));
    }

    /**
     * Multiplies this amount by the given multiplier, rounding the result to this class' scale.
     */
    public Money multiply(BigDecimal multiplier) {
        Objects.requireNonNull(multiplier, "Multiplier must not be null");
        return new Money(this.amount.multiply(multiplier));
    }

    /**
     * Divides this amount by the given divisor, rounding the result to this class' scale.
     *
     * @throws IllegalArgumentException if the divisor is zero
     */
    public Money divide(BigDecimal divisor) {
        Objects.requireNonNull(divisor, "Divisor must not be null");
        if (divisor.signum() == 0) {
            throw new IllegalArgumentException("Cannot divide money by zero");
        }
        return new Money(this.amount.divide(divisor, SCALE, ROUNDING_MODE));
    }

    public BigDecimal getAmount() {
        return amount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Money money = (Money) o;
        return amount.equals(money.amount);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount);
    }

    @Override
    public String toString() {
        return "Money[" + amount.toPlainString() + "]";
    }
}
