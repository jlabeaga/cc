package com.example.cc.application.mapper;

import com.example.cc.application.exception.ConversionRatesNotAvailableException;
import com.example.cc.application.exception.CorruptedConversionRatesException;
import com.example.cc.application.model.ConversionRate;
import com.example.cc.application.model.DatedConversionRates;
import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.valueobject.ConversionRates;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Factor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConversionRatesMapperTest {

    private static final Currency EUR = Currency.of("EUR");
    private static final Currency USD = Currency.of("USD");
    private static final Currency GBP = Currency.of("GBP");
    private static final Currency CHF = Currency.of("CHF");
    private static final LocalDate DATE = LocalDate.of(2026, 11, 27);
    private static final LocalDate OTHER_DATE = LocalDate.of(2026, 11, 26);

    private final ConversionRatesMapper mapper = new ConversionRatesMapper();

    private static Factor factor(String value) {
        return Factor.of(new BigDecimal(value));
    }

    private static ConversionRate rate(Currency from, Currency to, String factor, LocalDate date) {
        return new ConversionRate(from, to, factor(factor), date);
    }

    @Test
    void mapsEveryRateToItsCurrencyPair() {
        ConversionRates rates = mapper.toDatedConversionRates(List.of(
                rate(EUR, USD, "1.10", DATE),
                rate(GBP, USD, "1.25", DATE))).conversionRates();

        assertThat(rates.rateFor(EUR, USD)).isEqualTo(factor("1.10"));
        assertThat(rates.rateFor(GBP, USD)).isEqualTo(factor("1.25"));
    }

    @Test
    void returnsTheDateOfTheRates() {
        DatedConversionRates dated = mapper.toDatedConversionRates(List.of(
                rate(EUR, USD, "1.10", DATE),
                rate(GBP, USD, "1.25", DATE)));

        assertThat(dated.rateDate()).isEqualTo(DATE);
    }

    @Test
    void keepsTheDirectionOfEachRate() {
        ConversionRates rates = mapper.toDatedConversionRates(List.of(
                rate(EUR, USD, "1.10", DATE),
                rate(USD, EUR, "0.90", DATE))).conversionRates();

        assertThat(rates.rateFor(EUR, USD)).isEqualTo(factor("1.10"));
        assertThat(rates.rateFor(USD, EUR)).isEqualTo(factor("0.90"));
    }

    @Test
    void doesNotInventRatesThatAreNotInTheList() {
        ConversionRates rates = mapper.toDatedConversionRates(List.of(
                rate(EUR, GBP, "0.85", DATE))).conversionRates();

        assertThatThrownBy(() -> rates.rateFor(EUR, CHF))
                .isInstanceOf(ConversionRateNotFoundException.class)
                .hasMessage("No conversion rate found from EUR to CHF");
    }

    @Test
    void failsOnEmptyList() {
        assertThatThrownBy(() -> mapper.toDatedConversionRates(List.of()))
                .isInstanceOf(ConversionRatesNotAvailableException.class)
                .hasMessage("No conversion rates available");
    }

    @Test
    void failsOnNullList() {
        assertThatThrownBy(() -> mapper.toDatedConversionRates(null))
                .isInstanceOf(ConversionRatesNotAvailableException.class)
                .hasMessage("No conversion rates available");
    }

    @Test
    void failsWhenRatesHaveDifferentDates() {
        assertThatThrownBy(() -> mapper.toDatedConversionRates(List.of(
                rate(EUR, USD, "1.10", DATE),
                rate(GBP, USD, "1.25", DATE),
                rate(CHF, USD, "1.15", OTHER_DATE))))
                .isInstanceOf(CorruptedConversionRatesException.class)
                .hasMessage("Conversion rates of different dates found: 2026-11-27 and 2026-11-26");
    }

    @Test
    void failsOnDuplicatedPair() {
        assertThatThrownBy(() -> mapper.toDatedConversionRates(List.of(
                rate(EUR, USD, "1.10", DATE),
                rate(EUR, USD, "1.11", DATE))))
                .isInstanceOf(CorruptedConversionRatesException.class)
                .hasMessage("Duplicated conversion rate from EUR to USD on 2026-11-27");
    }

    @Test
    void oppositePairsAreNotDuplicates() {
        DatedConversionRates dated = mapper.toDatedConversionRates(List.of(
                rate(EUR, USD, "1.10", DATE),
                rate(USD, EUR, "0.90", DATE)));

        assertThat(dated.rateDate()).isEqualTo(DATE);
    }

    @Test
    void failsOnNullElement() {
        List<ConversionRate> rates = Arrays.asList(rate(EUR, USD, "1.10", DATE), null);

        assertThatThrownBy(() -> mapper.toDatedConversionRates(rates))
                .isInstanceOf(CorruptedConversionRatesException.class)
                .hasMessage("Conversion rates must not contain null elements");
    }

    @Test
    void failsOnIncompleteRates() {
        List<ConversionRate> incomplete = List.of(
                new ConversionRate(null, USD, factor("1.10"), DATE),
                new ConversionRate(EUR, null, factor("1.10"), DATE),
                new ConversionRate(EUR, USD, null, DATE),
                new ConversionRate(EUR, USD, factor("1.10"), null));

        for (ConversionRate rate : incomplete) {
            assertThatThrownBy(() -> mapper.toDatedConversionRates(List.of(rate)))
                    .isInstanceOf(CorruptedConversionRatesException.class)
                    .hasMessageStartingWith("Incomplete conversion rate");
        }
    }
}
