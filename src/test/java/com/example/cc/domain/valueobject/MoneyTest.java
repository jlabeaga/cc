package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidMoneyException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    private static Money money(String amount) {
        return Money.of(new BigDecimal(amount));
    }

    @Nested
    class Creation {

        @Test
        void rejectsNullAmount() {
            assertThatThrownBy(() -> Money.of(null))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money amount must not be null");
        }

        @ParameterizedTest
        @CsvSource({
                "10,       10.00",
                "10.1,     10.10",
                "10.123,   10.12",
                "1.005,    1.00",   // half-even: tie rounds to even (0)
                "1.015,    1.02",   // half-even: tie rounds to even (2)
                "1.025,    1.02",
                "-1.015,   -1.02",
                "0,        0.00"
        })
        void normalizesToTwoDecimalsHalfEven(String input, String expected) {
            assertThat(money(input).getAmount()).isEqualTo(new BigDecimal(expected));
            assertThat(money(input).getAmount().scale()).isEqualTo(2);
        }

        @Test
        void zeroConstantIsZero() {
            assertThat(Money.ZERO).isEqualTo(money("0"));
            assertThat(Money.ZERO.getAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        void constructorBehavesLikeFactoryMethod() {
            assertThat(new Money(new BigDecimal("5"))).isEqualTo(money("5.00"));
        }
    }

    @Nested
    class Comparison {

        @Test
        void isGreaterThanZero() {
            assertThat(money("0.01").isGreaterThanZero()).isTrue();
            assertThat(money("0").isGreaterThanZero()).isFalse();
            assertThat(money("-0.01").isGreaterThanZero()).isFalse();
        }

        @Test
        void amountRoundedToZeroIsNotGreaterThanZero() {
            assertThat(money("0.004").isGreaterThanZero()).isFalse();
        }

        @Test
        void isGreaterThan() {
            assertThat(money("2.00").isGreaterThan(money("1.99"))).isTrue();
            assertThat(money("2.00").isGreaterThan(money("2"))).isFalse();
            assertThat(money("1.99").isGreaterThan(money("2.00"))).isFalse();
        }

        @Test
        void isGreaterThanRejectsNull() {
            assertThatThrownBy(() -> money("1").isGreaterThan(null))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money to compare with must not be null");
        }
    }

    @Nested
    class Arithmetic {

        @Test
        void adds() {
            assertThat(money("1.10").add(money("2.205"))).isEqualTo(money("3.30"));
        }

        @Test
        void addRejectsNull() {
            assertThatThrownBy(() -> money("1").add(null))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money to add must not be null");
        }

        @Test
        void subtracts() {
            assertThat(money("5.00").subtract(money("1.25"))).isEqualTo(money("3.75"));
        }

        @Test
        void subtractCanProduceNegativeAmount() {
            assertThat(money("1.00").subtract(money("2.50"))).isEqualTo(money("-1.50"));
        }

        @Test
        void subtractRejectsNull() {
            assertThatThrownBy(() -> money("1").subtract(null))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money to subtract must not be null");
        }

        @ParameterizedTest
        @CsvSource({
                "10.00,  0.125,  1.25",
                "10.00,  3,      30.00",
                "0.05,   0.5,    0.02",   // 0.025 -> half-even -> 0.02
                "0.15,   0.5,    0.08",   // 0.075 -> half-even -> 0.08
                "10.00,  0,      0.00",
                "10.00,  -2,     -20.00"
        })
        void multipliesAndRoundsOnce(String amount, String multiplier, String expected) {
            assertThat(money(amount).multiply(new BigDecimal(multiplier))).isEqualTo(money(expected));
        }

        @Test
        void multiplyRejectsNull() {
            assertThatThrownBy(() -> money("1").multiply(null))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Multiplier must not be null");
        }

        @ParameterizedTest
        @CsvSource({
                "10.00,  4,      2.50",
                "10.00,  3,      3.33",
                "20.00,  3,      6.67",
                "0.05,   2,      0.02",   // 0.025 -> half-even -> 0.02
                "0.15,   2,      0.08",   // 0.075 -> half-even -> 0.08
                "10.00,  -4,     -2.50"
        })
        void dividesAndRoundsOnce(String amount, String divisor, String expected) {
            assertThat(money(amount).divide(new BigDecimal(divisor))).isEqualTo(money(expected));
        }

        @Test
        void divideRejectsZero() {
            assertThatThrownBy(() -> money("1").divide(BigDecimal.ZERO))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Cannot divide money by zero");
        }

        @Test
        void divideRejectsNull() {
            assertThatThrownBy(() -> money("1").divide(null))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Divisor must not be null");
        }

        @Test
        void operationsDoNotModifyOperands() {
            Money a = money("1.00");
            Money b = money("2.00");
            a.add(b);
            a.subtract(b);
            a.multiply(BigDecimal.TEN);
            assertThat(a).isEqualTo(money("1.00"));
            assertThat(b).isEqualTo(money("2.00"));
        }
    }

    @Nested
    class EqualityAndRepresentation {

        @Test
        void amountsWithDifferentInputScalesAreEqual() {
            assertThat(money("1")).isEqualTo(money("1.00")).hasSameHashCodeAs(money("1.000"));
        }

        @Test
        void differentAmountsAreNotEqual() {
            assertThat(money("1.00")).isNotEqualTo(money("1.01"));
        }

        @Test
        void isNotEqualToNullOrOtherTypes() {
            assertThat(money("1.00")).isNotEqualTo(null).isNotEqualTo("1.00");
        }

        @Test
        void toStringShowsAmount() {
            assertThat(money("10")).hasToString("Money[10.00]");
            assertThat(money("-0.5")).hasToString("Money[-0.50]");
        }
    }
}
