package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidRateException;
import com.example.cc.domain.exception.InvalidMoneyException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateTest {

    private static Rate rate(String value) {
        return Rate.of(new BigDecimal(value));
    }

    private static Money money(String amount) {
        return Money.of(new BigDecimal(amount));
    }

    @Nested
    class Creation {

        @Test
        void rejectsNullValue() {
            assertThatThrownBy(() -> Rate.of(null))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessage("Rate must not be null");
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "0.0", "-1", "-0.000000000001"})
        void rejectsZeroAndNegativeValues(String value) {
            assertThatThrownBy(() -> rate(value))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessageStartingWith("Rate must be greater than zero, but was ");
        }

        @Test
        void rejectsValueThatRoundsToZero() {
            // 0.0000000000005 is a tie at scale 12; half-even rounds it to 0
            assertThatThrownBy(() -> rate("0.0000000000005"))
                    .isInstanceOf(InvalidRateException.class);
            assertThatThrownBy(() -> rate("0.00000000000001"))
                    .isInstanceOf(InvalidRateException.class);
        }

        @Test
        void acceptsSmallestRepresentableValue() {
            assertThat(rate("0.000000000001").getValue()).isEqualTo(new BigDecimal("0.000000000001"));
        }

        @ParameterizedTest
        @CsvSource({
                "2,                 2.000000000000",
                "1.5,               1.500000000000",
                "0.1234567890123,   0.123456789012",
                "0.0000000000015,   0.000000000002",   // tie -> even (2)
                "0.0000000000025,   0.000000000002"    // tie -> even (2)
        })
        void normalizesToTwelveDecimalsHalfEven(String input, String expected) {
            assertThat(rate(input).getValue()).isEqualTo(new BigDecimal(expected));
            assertThat(rate(input).getValue().scale()).isEqualTo(12);
        }

        @Test
        void oneConstantIsOne() {
            assertThat(Rate.ONE).isEqualTo(rate("1"));
        }

        @Test
        void constructorBehavesLikeFactoryMethod() {
            assertThat(new Rate(new BigDecimal("3"))).isEqualTo(rate("3.0"));
        }
    }

    @Nested
    class Comparison {

        @Test
        void isGreaterThan() {
            assertThat(rate("1.1").isGreaterThan(rate("1.0"))).isTrue();
            assertThat(rate("1.0").isGreaterThan(rate("1"))).isFalse();
            assertThat(rate("0.9").isGreaterThan(rate("1.0"))).isFalse();
        }

        @Test
        void isGreaterThanRejectsNull() {
            assertThatThrownBy(() -> rate("1").isGreaterThan(null))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessage("Rate to compare with must not be null");
        }
    }

    @Nested
    class RateArithmetic {

        @ParameterizedTest
        @CsvSource({
                "1.5,   2,      3.000000000000",
                "0.5,   0.5,    0.250000000000",
                "1,     1,      1.000000000000",
                "1.234567890123,  1.000000000001,  1.234567890124"
        })
        void multipliesRates(String a, String b, String expected) {
            assertThat(rate(a).multiply(rate(b)).getValue()).isEqualTo(new BigDecimal(expected));
        }

        @ParameterizedTest
        @CsvSource({
                "1,     3,      0.333333333333",
                "2,     3,      0.666666666667",
                "1,     7,      0.142857142857",
                "10,    4,      2.500000000000",
                "1,     1,      1.000000000000",
                "1,     0.5,    2.000000000000"
        })
        void dividesRatesRoundingHalfEven(String a, String b, String expected) {
            assertThat(rate(a).divide(rate(b)).getValue()).isEqualTo(new BigDecimal(expected));
        }

        @Test
        void divideDoesNotThrowOnNonTerminatingExpansion() {
            Rate result = rate("1").divide(rate("3"));
            assertThat(result.getValue().scale()).isEqualTo(12);
        }

        @Test
        void divideFailsIfResultRoundsToZero() {
            assertThatThrownBy(() -> rate("0.000000000001").divide(rate("10")))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessageStartingWith("Rate must be greater than zero");
        }

        @Test
        void multiplyFailsIfResultRoundsToZero() {
            assertThatThrownBy(() -> rate("0.000000000001").multiply(rate("0.1")))
                    .isInstanceOf(InvalidRateException.class);
        }

        @Test
        void multiplyRejectsNull() {
            assertThatThrownBy(() -> rate("1").multiply(null))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessage("Rate to multiply by must not be null");
        }

        @Test
        void divideRejectsNull() {
            assertThatThrownBy(() -> rate("1").divide(null))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessage("Rate to divide by must not be null");
        }

        @Test
        void multiplyingByOneIsIdentity() {
            Rate f = rate("1.2345");
            assertThat(f.multiply(Rate.ONE)).isEqualTo(f);
            assertThat(f.divide(Rate.ONE)).isEqualTo(f);
        }

        @Test
        void operationsDoNotModifyOperands() {
            Rate a = rate("2");
            Rate b = rate("4");
            a.multiply(b);
            a.divide(b);
            assertThat(a).isEqualTo(rate("2"));
            assertThat(b).isEqualTo(rate("4"));
        }
    }

    @Nested
    class MoneyArithmetic {

        @ParameterizedTest
        @CsvSource({
                "100.00,  0.8,           80.00",
                "10.00,   0.333333333333,  3.33",
                "0.05,    0.5,           0.02",   // 0.025 -> half-even -> 0.02
                "0.15,    0.5,           0.08",   // 0.075 -> half-even -> 0.08
                "0,       1.5,           0.00",
                "-10.00,  1.5,           -15.00"
        })
        void multipliesMoneyByRate(String amount, String rate, String expected) {
            assertThat(Rate.multiply(money(amount), rate(rate))).isEqualTo(money(expected));
        }

        @ParameterizedTest
        @CsvSource({
                "10.00,   4,    2.50",
                "10.00,   3,    3.33",
                "20.00,   3,    6.67",
                "0.05,    2,    0.02",   // 0.025 -> half-even -> 0.02
                "0.15,    2,    0.08",   // 0.075 -> half-even -> 0.08
                "100.00,  0.8,  125.00",
                "0,       1.5,  0.00"
        })
        void dividesMoneyByRate(String amount, String rate, String expected) {
            assertThat(Rate.divide(money(amount), rate(rate))).isEqualTo(money(expected));
        }

        @Test
        void multiplyAndDivideRejectNullMoney() {
            assertThatThrownBy(() -> Rate.multiply(null, Rate.ONE))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money to multiply must not be null");
            assertThatThrownBy(() -> Rate.divide(null, Rate.ONE))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money to divide must not be null");
        }

        @Test
        void multiplyAndDivideRejectNullRate() {
            assertThatThrownBy(() -> Rate.multiply(Money.ZERO, null))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessage("Rate to multiply by must not be null");
            assertThatThrownBy(() -> Rate.divide(Money.ZERO, null))
                    .isInstanceOf(InvalidRateException.class)
                    .hasMessage("Rate to divide by must not be null");
        }
    }

    @Nested
    class EqualityAndRepresentation {

        @Test
        void ratesWithDifferentInputScalesAreEqual() {
            assertThat(rate("1.5")).isEqualTo(rate("1.50")).hasSameHashCodeAs(rate("1.500"));
        }

        @Test
        void differentRatesAreNotEqual() {
            assertThat(rate("1.5")).isNotEqualTo(rate("1.6"));
        }

        @Test
        void isNotEqualToNullOrOtherTypes() {
            assertThat(rate("1")).isNotEqualTo(null).isNotEqualTo("1");
        }

        @Test
        void toStringShowsValue() {
            assertThat(rate("1.5")).hasToString("Rate[1.500000000000]");
        }
    }
}
