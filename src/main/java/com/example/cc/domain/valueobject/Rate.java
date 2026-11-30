package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidRateException;
import com.example.cc.domain.exception.InvalidMoneyException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * An immutable, strictly positive multiplication/division rate. The rate is never null and is
 * always normalized to SCALE decimals (half-even), so equal rates are always {@link #equals equal}
 * regardless of the scale they were created with.
 *
 * @throws InvalidRateException on construction if the value is null, zero or negative
 *                                (after being rounded to SCALE decimals)
 */
public class Rate {

    private static final int SCALE = 12;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_EVEN;

    private final BigDecimal value;

    public static final Rate ONE = new Rate(BigDecimal.ONE);

    public Rate(BigDecimal value) {
        if (value == null) {
            throw new InvalidRateException("Rate must not be null");
        }
        BigDecimal normalized = value.setScale(SCALE, ROUNDING_MODE);
        if (normalized.signum() <= 0) {
            throw new InvalidRateException(
                    "Rate must be greater than zero, but was " + value.toPlainString());
        }
        this.value = normalized;
    }

    public static Rate of(BigDecimal value) {
        return new Rate(value);
    }

    /**
     * Multiplies the given amount by the given rate.
     */
    public static Money multiply(Money money, Rate rate) {
        requireMoney(money, "Money to multiply must not be null");
        requireRate(rate, "Rate to multiply by must not be null");
        return money.multiply(rate.value);
    }

    /**
     * Divides the given amount by the given rate.
     */
    public static Money divide(Money money, Rate rate) {
        requireMoney(money, "Money to divide must not be null");
        requireRate(rate, "Rate to divide by must not be null");
        return money.divide(rate.value);
    }

    public boolean isGreaterThan(Rate rate) {
        requireRate(rate, "Rate to compare with must not be null");
        return this.value.compareTo(rate.value) > 0;
    }

    public Rate multiply(Rate rate) {
        requireRate(rate, "Rate to multiply by must not be null");
        return new Rate(this.value.multiply(rate.value));
    }

    public Rate divide(Rate rate) {
        requireRate(rate, "Rate to divide by must not be null");
        return new Rate(this.value.divide(rate.value, SCALE, ROUNDING_MODE));
    }

    public BigDecimal getValue() {
        return value;
    }

    private static void requireRate(Rate rate, String message) {
        if (rate == null) {
            throw new InvalidRateException(message);
        }
    }

    private static void requireMoney(Money money, String message) {
        if (money == null) {
            throw new InvalidMoneyException(message);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Rate rate = (Rate) o;
        return value.equals(rate.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return "Rate[" + value.toPlainString() + "]";
    }
}
