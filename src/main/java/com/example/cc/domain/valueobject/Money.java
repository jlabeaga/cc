package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidMoneyException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * An immutable amount of money. The amount is never null and is always
 * normalized to two decimals (half-even), so equal amounts are always {@link #equals equal}
 * regardless of the scale they were created with.
 *
 * @throws InvalidMoneyException on construction if the amount is null
 */
public class Money {
    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_EVEN;

    private final BigDecimal amount;

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidMoneyException("Money amount must not be null");
        }
        this.amount = amount.setScale(SCALE, ROUNDING_MODE);
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount);
    }

    public boolean isGreaterThanZero() {
        return this.amount.signum() > 0;
    }

    public boolean isGreaterThan(Money money) {
        requireMoney(money, "Money to compare with must not be null");
        return this.amount.compareTo(money.amount) > 0;
    }

    public Money add(Money money) {
        requireMoney(money, "Money to add must not be null");
        return new Money(this.amount.add(money.amount));
    }

    public Money subtract(Money money) {
        requireMoney(money, "Money to subtract must not be null");
        return new Money(this.amount.subtract(money.amount));
    }

    /**
     * Multiplies this amount by the given multiplier, rounding the result to this class' scale.
     */
    public Money multiply(BigDecimal multiplier) {
        if (multiplier == null) {
            throw new InvalidMoneyException("Multiplier must not be null");
        }
        return new Money(this.amount.multiply(multiplier));
    }

    /**
     * Divides this amount by the given divisor, rounding the result to this class' scale.
     *
     * @throws InvalidMoneyException if the divisor is null or zero
     */
    public Money divide(BigDecimal divisor) {
        if (divisor == null) {
            throw new InvalidMoneyException("Divisor must not be null");
        }
        if (divisor.signum() == 0) {
            throw new InvalidMoneyException("Cannot divide money by zero");
        }
        return new Money(this.amount.divide(divisor, SCALE, ROUNDING_MODE));
    }

    public BigDecimal getAmount() {
        return amount;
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
