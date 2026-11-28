package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidCurrencyException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrencyTest {

    @ParameterizedTest
    @ValueSource(strings = {"EUR", "USD", "GBP", "JPY"})
    void createsCurrencyFromValidCode(String code) {
        assertThat(Currency.of(code).code()).isEqualTo(code);
    }

    @ParameterizedTest
    @ValueSource(strings = {"eur", "Eur", " EUR ", "\teur\n"})
    void normalizesCodeToTrimmedUpperCase(String code) {
        assertThat(Currency.of(code).code()).isEqualTo("EUR");
    }

    @Test
    void rejectsNullCode() {
        assertThatThrownBy(() -> Currency.of(null))
                .isInstanceOf(InvalidCurrencyException.class)
                .hasMessage("Currency code must not be null");
    }

    @ParameterizedTest
    @ValueSource(strings = {"XYZ", "EURO", "EU", "E1R", "", "   "})
    void rejectsInvalidCode(String code) {
        assertThatThrownBy(() -> Currency.of(code))
                .isInstanceOf(InvalidCurrencyException.class)
                .hasMessageStartingWith("Invalid ISO 4217 currency code: '");
    }

    @Test
    void errorMessageContainsNormalizedCode() {
        assertThatThrownBy(() -> Currency.of(" xyz "))
                .hasMessage("Invalid ISO 4217 currency code: 'XYZ'");
    }

    @Test
    void exposesEnglishDisplayName() {
        assertThat(Currency.of("EUR").name()).isEqualTo("Euro");
        assertThat(Currency.of("usd").name()).isEqualTo("US Dollar");
    }

    @Test
    void currenciesWithSameNormalizedCodeAreEqual() {
        assertThat(Currency.of("eur"))
                .isEqualTo(Currency.of("EUR"))
                .hasSameHashCodeAs(Currency.of(" EUR "));
    }

    @Test
    void currenciesWithDifferentCodesAreNotEqual() {
        assertThat(Currency.of("EUR")).isNotEqualTo(Currency.of("USD"));
    }

    @Test
    void constructorBehavesLikeFactoryMethod() {
        assertThat(new Currency("gbp")).isEqualTo(Currency.of("GBP"));
    }
}
