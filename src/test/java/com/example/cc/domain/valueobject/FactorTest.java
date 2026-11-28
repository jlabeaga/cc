package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidFactorException;
import com.example.cc.domain.exception.InvalidMoneyException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FactorTest {

    private static Factor factor(String value) {
        return Factor.of(new BigDecimal(value));
    }

    private static Money money(String amount) {
        return Money.of(new BigDecimal(amount));
    }

    @Nested
    class Creation {

        @Test
        void rejectsNullValue() {
            assertThatThrownBy(() -> Factor.of(null))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessage("Factor must not be null");
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "0.0", "-1", "-0.0000000001"})
        void rejectsZeroAndNegativeValues(String value) {
            assertThatThrownBy(() -> factor(value))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessageStartingWith("Factor must be greater than zero, but was ");
        }

        @Test
        void rejectsValueThatRoundsToZero() {
            // 0.00000000005 is a tie at scale 10; half-even rounds it to 0
            assertThatThrownBy(() -> factor("0.00000000005"))
                    .isInstanceOf(InvalidFactorException.class);
            assertThatThrownBy(() -> factor("0.00000000001"))
                    .isInstanceOf(InvalidFactorException.class);
        }

        @Test
        void acceptsSmallestRepresentableValue() {
            assertThat(factor("0.0000000001").getValue()).isEqualTo(new BigDecimal("0.0000000001"));
        }

        @ParameterizedTest
        @CsvSource({
                "2,                 2.0000000000",
                "1.5,               1.5000000000",
                "0.12345678901,     0.1234567890",
                "0.00000000015,     0.0000000002",   // tie -> even (2)
                "0.00000000025,     0.0000000002"    // tie -> even (2)
        })
        void normalizesToTenDecimalsHalfEven(String input, String expected) {
            assertThat(factor(input).getValue()).isEqualTo(new BigDecimal(expected));
            assertThat(factor(input).getValue().scale()).isEqualTo(10);
        }

        @Test
        void oneConstantIsOne() {
            assertThat(Factor.ONE).isEqualTo(factor("1"));
        }

        @Test
        void constructorBehavesLikeFactoryMethod() {
            assertThat(new Factor(new BigDecimal("3"))).isEqualTo(factor("3.0"));
        }
    }

    @Nested
    class Comparison {

        @Test
        void isGreaterThan() {
            assertThat(factor("1.1").isGreaterThan(factor("1.0"))).isTrue();
            assertThat(factor("1.0").isGreaterThan(factor("1"))).isFalse();
            assertThat(factor("0.9").isGreaterThan(factor("1.0"))).isFalse();
        }

        @Test
        void isGreaterThanRejectsNull() {
            assertThatThrownBy(() -> factor("1").isGreaterThan(null))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessage("Factor to compare with must not be null");
        }
    }

    @Nested
    class FactorArithmetic {

        @ParameterizedTest
        @CsvSource({
                "1.5,   2,      3.0000000000",
                "0.5,   0.5,    0.2500000000",
                "1,     1,      1.0000000000",
                "1.2345678901,  1.0000000001,  1.2345678902"
        })
        void multipliesFactors(String a, String b, String expected) {
            assertThat(factor(a).multiply(factor(b)).getValue()).isEqualTo(new BigDecimal(expected));
        }

        @ParameterizedTest
        @CsvSource({
                "1,     3,      0.3333333333",
                "2,     3,      0.6666666667",
                "1,     7,      0.1428571429",
                "10,    4,      2.5000000000",
                "1,     1,      1.0000000000",
                "1,     0.5,    2.0000000000"
        })
        void dividesFactorsRoundingHalfEven(String a, String b, String expected) {
            assertThat(factor(a).divide(factor(b)).getValue()).isEqualTo(new BigDecimal(expected));
        }

        @Test
        void divideDoesNotThrowOnNonTerminatingExpansion() {
            Factor result = factor("1").divide(factor("3"));
            assertThat(result.getValue().scale()).isEqualTo(10);
        }

        @Test
        void divideFailsIfResultRoundsToZero() {
            assertThatThrownBy(() -> factor("0.0000000001").divide(factor("10")))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessageStartingWith("Factor must be greater than zero");
        }

        @Test
        void multiplyFailsIfResultRoundsToZero() {
            assertThatThrownBy(() -> factor("0.0000000001").multiply(factor("0.1")))
                    .isInstanceOf(InvalidFactorException.class);
        }

        @Test
        void multiplyRejectsNull() {
            assertThatThrownBy(() -> factor("1").multiply(null))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessage("Factor to multiply by must not be null");
        }

        @Test
        void divideRejectsNull() {
            assertThatThrownBy(() -> factor("1").divide(null))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessage("Factor to divide by must not be null");
        }

        @Test
        void multiplyingByOneIsIdentity() {
            Factor f = factor("1.2345");
            assertThat(f.multiply(Factor.ONE)).isEqualTo(f);
            assertThat(f.divide(Factor.ONE)).isEqualTo(f);
        }

        @Test
        void operationsDoNotModifyOperands() {
            Factor a = factor("2");
            Factor b = factor("4");
            a.multiply(b);
            a.divide(b);
            assertThat(a).isEqualTo(factor("2"));
            assertThat(b).isEqualTo(factor("4"));
        }
    }

    @Nested
    class MoneyArithmetic {

        @ParameterizedTest
        @CsvSource({
                "100.00,  0.8,           80.00",
                "10.00,   0.3333333333,  3.33",
                "0.05,    0.5,           0.02",   // 0.025 -> half-even -> 0.02
                "0.15,    0.5,           0.08",   // 0.075 -> half-even -> 0.08
                "0,       1.5,           0.00",
                "-10.00,  1.5,           -15.00"
        })
        void multipliesMoneyByFactor(String amount, String factor, String expected) {
            assertThat(Factor.multiply(money(amount), factor(factor))).isEqualTo(money(expected));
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
        void dividesMoneyByFactor(String amount, String factor, String expected) {
            assertThat(Factor.divide(money(amount), factor(factor))).isEqualTo(money(expected));
        }

        @Test
        void multiplyAndDivideRejectNullMoney() {
            assertThatThrownBy(() -> Factor.multiply(null, Factor.ONE))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money to multiply must not be null");
            assertThatThrownBy(() -> Factor.divide(null, Factor.ONE))
                    .isInstanceOf(InvalidMoneyException.class)
                    .hasMessage("Money to divide must not be null");
        }

        @Test
        void multiplyAndDivideRejectNullFactor() {
            assertThatThrownBy(() -> Factor.multiply(Money.ZERO, null))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessage("Factor to multiply by must not be null");
            assertThatThrownBy(() -> Factor.divide(Money.ZERO, null))
                    .isInstanceOf(InvalidFactorException.class)
                    .hasMessage("Factor to divide by must not be null");
        }
    }

    @Nested
    class EqualityAndRepresentation {

        @Test
        void factorsWithDifferentInputScalesAreEqual() {
            assertThat(factor("1.5")).isEqualTo(factor("1.50")).hasSameHashCodeAs(factor("1.500"));
        }

        @Test
        void differentFactorsAreNotEqual() {
            assertThat(factor("1.5")).isNotEqualTo(factor("1.6"));
        }

        @Test
        void isNotEqualToNullOrOtherTypes() {
            assertThat(factor("1")).isNotEqualTo(null).isNotEqualTo("1");
        }

        @Test
        void toStringShowsValue() {
            assertThat(factor("1.5")).hasToString("Factor[1.5000000000]");
        }
    }
}
