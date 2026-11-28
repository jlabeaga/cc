package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidFactorException;
import com.example.cc.domain.exception.InvalidMoneyException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * An immutable, strictly positive multiplication/division factor. The factor is never null and is
 * always normalized to SCALE decimals (half-even), so equal factors are always {@link #equals equal}
 * regardless of the scale they were created with.
 *
 * @throws InvalidFactorException on construction if the value is null, zero or negative
 *                                (after being rounded to SCALE decimals)
 */
public class Factor {

    private static final int SCALE = 10;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_EVEN;

    private final BigDecimal value;

    public static final Factor ONE = new Factor(BigDecimal.ONE);

    public Factor(BigDecimal value) {
        if (value == null) {
            throw new InvalidFactorException("Factor must not be null");
        }
        BigDecimal normalized = value.setScale(SCALE, ROUNDING_MODE);
        if (normalized.signum() <= 0) {
            throw new InvalidFactorException(
                    "Factor must be greater than zero, but was " + value.toPlainString());
        }
        this.value = normalized;
    }

    public static Factor of(BigDecimal value) {
        return new Factor(value);
    }

    /**
     * Multiplies the given amount by the given factor.
     */
    public static Money multiply(Money money, Factor factor) {
        requireMoney(money, "Money to multiply must not be null");
        requireFactor(factor, "Factor to multiply by must not be null");
        return money.multiply(factor.value);
    }

    /**
     * Divides the given amount by the given factor.
     */
    public static Money divide(Money money, Factor factor) {
        requireMoney(money, "Money to divide must not be null");
        requireFactor(factor, "Factor to divide by must not be null");
        return money.divide(factor.value);
    }

    public boolean isGreaterThan(Factor factor) {
        requireFactor(factor, "Factor to compare with must not be null");
        return this.value.compareTo(factor.value) > 0;
    }

    public Factor multiply(Factor factor) {
        requireFactor(factor, "Factor to multiply by must not be null");
        return new Factor(this.value.multiply(factor.value));
    }

    public Factor divide(Factor factor) {
        requireFactor(factor, "Factor to divide by must not be null");
        return new Factor(this.value.divide(factor.value, SCALE, ROUNDING_MODE));
    }

    public BigDecimal getValue() {
        return value;
    }

    private static void requireFactor(Factor factor, String message) {
        if (factor == null) {
            throw new InvalidFactorException(message);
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
        Factor factor = (Factor) o;
        return value.equals(factor.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return "Factor[" + value.toPlainString() + "]";
    }
}
