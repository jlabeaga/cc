package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidConversionRatesException;
import com.example.cc.domain.exception.InvalidCurrencyException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConversionRatesTest {

    private static final Currency EUR = Currency.of("EUR");
    private static final Currency USD = Currency.of("USD");
    private static final Currency GBP = Currency.of("GBP");
    private static final Currency JPY = Currency.of("JPY");
    private static final Currency CHF = Currency.of("CHF");

    private static Factor factor(String value) {
        return Factor.of(new BigDecimal(value));
    }

    private static CurrencyPair pair(Currency from, Currency to) {
        return CurrencyPair.of(from, to);
    }

    private static ConversionRates rates(Map<CurrencyPair, Factor> map) {
        return new ConversionRates(map);
    }

    @Nested
    class DirectRate {

        @Test
        void returnsDirectRate() {
            ConversionRates rates = rates(Map.of(pair(EUR, USD), factor("1.10")));

            assertThat(rates.rateFor(EUR, USD)).isEqualTo(factor("1.10"));
        }

        @Test
        void directRateTakesPrecedenceOverInverse() {
            ConversionRates rates = rates(Map.of(
                    pair(EUR, USD), factor("1.10"),
                    pair(USD, EUR), factor("0.95")));   // not exactly 1 / 1.10

            assertThat(rates.rateFor(USD, EUR)).isEqualTo(factor("0.95"));
            assertThat(rates.rateFor(EUR, USD)).isEqualTo(factor("1.10"));
        }

        @Test
        void directRateTakesPrecedenceOverUsdRoute() {
            ConversionRates rates = rates(Map.of(
                    pair(EUR, GBP), factor("0.90"),
                    pair(EUR, USD), factor("1.25"),
                    pair(USD, GBP), factor("0.80")));   // route would give 1.00

            assertThat(rates.rateFor(EUR, GBP)).isEqualTo(factor("0.90"));
        }

        @Test
        void sameCurrencyIsOne() {
            assertThat(rates(Map.of()).rateFor(EUR, EUR)).isEqualTo(Factor.ONE);
        }
    }

    @Nested
    class InverseRate {

        @Test
        void usesInverseOfOppositeRate() {
            ConversionRates rates = rates(Map.of(pair(EUR, USD), factor("1.25")));

            assertThat(rates.rateFor(USD, EUR)).isEqualTo(factor("0.8"));
        }

        @Test
        void inverseIsRoundedToFactorScale() {
            ConversionRates rates = rates(Map.of(pair(EUR, USD), factor("3")));

            assertThat(rates.rateFor(USD, EUR)).isEqualTo(factor("0.3333333333"));
        }

        @Test
        void inverseWorksForNonUsdPairs() {
            ConversionRates rates = rates(Map.of(pair(EUR, GBP), factor("0.5")));

            assertThat(rates.rateFor(GBP, EUR)).isEqualTo(factor("2"));
        }
    }

    @Nested
    class ViaUsd {

        @Test
        void combinesTwoDirectLegs() {
            ConversionRates rates = rates(Map.of(
                    pair(EUR, USD), factor("1.25"),
                    pair(USD, JPY), factor("100")));

            assertThat(rates.rateFor(EUR, JPY)).isEqualTo(factor("125"));
        }

        @Test
        void combinesTwoInverseLegs() {
            ConversionRates rates = rates(Map.of(
                    pair(EUR, USD), factor("1.25"),
                    pair(USD, JPY), factor("100")));

            // JPY -> USD = 1/100 = 0.01 ; USD -> EUR = 1/1.25 = 0.8
            assertThat(rates.rateFor(JPY, EUR)).isEqualTo(factor("0.008"));
        }

        @Test
        void combinesDirectAndInverseLegs() {
            ConversionRates rates = rates(Map.of(
                    pair(GBP, USD), factor("1.60"),
                    pair(EUR, USD), factor("1.25")));

            // GBP -> USD = 1.60 (direct) ; USD -> EUR = 1/1.25 = 0.8 (inverse)
            assertThat(rates.rateFor(GBP, EUR)).isEqualTo(factor("1.28"));
            // EUR -> USD = 1.25 (direct) ; USD -> GBP = 1/1.60 = 0.625 (inverse)
            assertThat(rates.rateFor(EUR, GBP)).isEqualTo(factor("0.78125"));
        }

        @Test
        void failsIfFirstLegIsMissing() {
            ConversionRates rates = rates(Map.of(pair(USD, JPY), factor("100")));

            assertThatThrownBy(() -> rates.rateFor(EUR, JPY))
                    .isInstanceOf(ConversionRateNotFoundException.class)
                    .hasMessage("No conversion rate found from EUR to JPY");
        }

        @Test
        void failsIfSecondLegIsMissing() {
            ConversionRates rates = rates(Map.of(pair(EUR, USD), factor("1.25")));

            assertThatThrownBy(() -> rates.rateFor(EUR, JPY))
                    .isInstanceOf(ConversionRateNotFoundException.class)
                    .hasMessage("No conversion rate found from EUR to JPY");
        }
    }

    @Nested
    class RateNotFound {

        @Test
        void failsWhenNothingConnectsThePair() {
            ConversionRates rates = rates(Map.of(pair(EUR, GBP), factor("0.5")));

            assertThatThrownBy(() -> rates.rateFor(CHF, JPY))
                    .isInstanceOf(ConversionRateNotFoundException.class)
                    .hasMessage("No conversion rate found from CHF to JPY");
        }

        @Test
        void failsWhenTableIsEmpty() {
            assertThatThrownBy(() -> rates(Map.of()).rateFor(EUR, USD))
                    .isInstanceOf(ConversionRateNotFoundException.class)
                    .hasMessage("No conversion rate found from EUR to USD");
        }

        @Test
        void failsWhenUsdIsEndpointAndNoDirectOrInverseRateExists() {
            ConversionRates rates = rates(Map.of(pair(EUR, GBP), factor("0.5")));

            assertThatThrownBy(() -> rates.rateFor(USD, EUR))
                    .isInstanceOf(ConversionRateNotFoundException.class);
            assertThatThrownBy(() -> rates.rateFor(EUR, USD))
                    .isInstanceOf(ConversionRateNotFoundException.class);
        }
    }

    @Nested
    class Validation {

        @Test
        void isNotAffectedByLaterChangesToSourceMap() {
            Map<CurrencyPair, Factor> source = new HashMap<>();
            source.put(pair(EUR, USD), factor("1.10"));
            ConversionRates rates = rates(source);

            source.clear();

            assertThat(rates.rateFor(EUR, USD)).isEqualTo(factor("1.10"));
        }

        @Test
        void rejectsNullMap() {
            assertThatThrownBy(() -> new ConversionRates(null))
                    .isInstanceOf(InvalidConversionRatesException.class)
                    .hasMessage("Conversion rates must not be null");
        }

        @Test
        void rejectsNullFactor() {
            Map<CurrencyPair, Factor> withNullFactor = new HashMap<>();
            withNullFactor.put(pair(EUR, USD), null);

            assertThatThrownBy(() -> new ConversionRates(withNullFactor))
                    .isInstanceOf(InvalidConversionRatesException.class)
                    .hasMessageStartingWith("Conversion rate for ");
        }

        @Test
        void rejectsNullPair() {
            Map<CurrencyPair, Factor> withNullPair = new HashMap<>();
            withNullPair.put(null, factor("1.10"));

            assertThatThrownBy(() -> new ConversionRates(withNullPair))
                    .isInstanceOf(InvalidConversionRatesException.class)
                    .hasMessage("Conversion rates must not contain null pairs");
        }

        @Test
        void rateForRejectsNullCurrencies() {
            ConversionRates rates = rates(Map.of());

            assertThatThrownBy(() -> rates.rateFor(null, USD))
                    .isInstanceOf(InvalidCurrencyException.class)
                    .hasMessage("From currency must not be null");
            assertThatThrownBy(() -> rates.rateFor(EUR, null))
                    .isInstanceOf(InvalidCurrencyException.class)
                    .hasMessage("To currency must not be null");
        }

        @Test
        void currencyPairRejectsNullCurrencies() {
            assertThatThrownBy(() -> CurrencyPair.of(null, USD))
                    .isInstanceOf(InvalidCurrencyException.class)
                    .hasMessage("From currency must not be null");
            assertThatThrownBy(() -> CurrencyPair.of(EUR, null))
                    .isInstanceOf(InvalidCurrencyException.class)
                    .hasMessage("To currency must not be null");
        }
    }
}
