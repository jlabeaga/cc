package com.example.cc.application.service;

import com.example.cc.application.exception.ConversionRatesNotAvailableException;
import com.example.cc.application.exception.CorruptedConversionRatesException;
import com.example.cc.application.mapper.ConversionRatesMapper;
import com.example.cc.application.model.ConversionRate;
import com.example.cc.application.port.in.ConvertCurrencyCommand;
import com.example.cc.application.port.in.ConvertCurrencyResult;
import com.example.cc.application.port.out.ConversionRatesRepository;
import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidConversionRequestException;
import com.example.cc.domain.exception.InvalidCurrencyException;
import com.example.cc.domain.service.CurrencyConverter;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Factor;
import com.example.cc.domain.valueobject.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrencyConverterAppServiceTest {

    private static final Currency EUR = Currency.of("EUR");
    private static final Currency USD = Currency.of("USD");
    private static final Currency GBP = Currency.of("GBP");
    private static final Currency ARS = Currency.of("ARS");
    private static final Currency EGP = Currency.of("EGP");
    private static final LocalDate LATEST = LocalDate.of(2026, 11, 27);

    private static Factor factor(String value) {
        return Factor.of(new BigDecimal(value));
    }

    private static Money money(String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static ConversionRate rate(Currency from, Currency to, String factor, LocalDate date) {
        return new ConversionRate(from, to, factor(factor), date);
    }

    /** Fake repository that returns a fixed list of rates and counts how many times it is queried. */
    private static final class FakeRepository implements ConversionRatesRepository {
        private final List<ConversionRate> rates;
        private int calls;

        FakeRepository(List<ConversionRate> rates) {
            this.rates = rates;
        }

        @Override
        public List<ConversionRate> findRates() {
            calls++;
            return rates;
        }
    }

    private static final List<ConversionRate> CURRENT_RATES = List.of(
            rate(EUR, USD, "1.10", LATEST),
            rate(EUR, GBP, "0.50", LATEST),
            rate(ARS, USD, "0.001", LATEST),
            rate(USD, EGP, "50", LATEST));

    private static CurrencyConverterAppService serviceWith(List<ConversionRate> rates) {
        return serviceWith(new FakeRepository(rates));
    }

    private static CurrencyConverterAppService serviceWith(FakeRepository repository) {
        return new CurrencyConverterAppService(new CurrencyConverter(), repository, new ConversionRatesMapper());
    }

    @Test
    void convertsAllAmountsWithTheCurrentRates() {
        ConvertCurrencyResult result = serviceWith(CURRENT_RATES).convert(
                new ConvertCurrencyCommand(EUR, USD, List.of(money("100.00"), money("2.50"))));

        assertThat(result.amounts()).containsExactly(
                Map.entry(money("100.00"), money("110.00")),
                Map.entry(money("2.50"), money("2.75")));
    }

    @Test
    void resultKeepsFromAndToCurrencies() {
        ConvertCurrencyResult result = serviceWith(CURRENT_RATES).convert(
                new ConvertCurrencyCommand(EUR, GBP, List.of(money("10"))));

        assertThat(result.from()).isEqualTo(EUR);
        assertThat(result.to()).isEqualTo(GBP);
    }

    @Test
    void resultContainsTheDateOfTheCurrentRates() {
        ConvertCurrencyResult result = serviceWith(CURRENT_RATES).convert(
                new ConvertCurrencyCommand(EUR, USD, List.of(money("1"))));

        assertThat(result.conversionRateEffectiveDate()).isEqualTo(LATEST);
    }

    @Test
    void queriesTheRepositoryOncePerConversion() {
        FakeRepository repository = new FakeRepository(CURRENT_RATES);

        serviceWith(repository).convert(
                new ConvertCurrencyCommand(EUR, USD, List.of(money("1"), money("2"), money("3"))));

        assertThat(repository.calls).isEqualTo(1);
    }

    @Test
    void usesInverseRateFromRepository() {
        // only EUR -> USD = 1.10 is stored; USD -> EUR = 1 / 1.10
        ConvertCurrencyResult result = serviceWith(CURRENT_RATES).convert(
                new ConvertCurrencyCommand(USD, EUR, List.of(money("110.00"))));

        assertThat(result.amounts()).containsExactly(Map.entry(money("110.00"), money("100.00")));
    }

    @Test
    void convertsBetweenNonMainCurrenciesThroughUsd() {
        // ARS -> USD = 0.001 ; USD -> EGP = 50 ; ARS -> EGP = 0.05
        ConvertCurrencyResult result = serviceWith(CURRENT_RATES).convert(
                new ConvertCurrencyCommand(ARS, EGP, List.of(money("1000.00"))));

        assertThat(result.amounts()).containsExactly(Map.entry(money("1000.00"), money("50.00")));
    }

    @Test
    void emptyAmountsGiveEmptyResult() {
        ConvertCurrencyResult result = serviceWith(CURRENT_RATES).convert(
                new ConvertCurrencyCommand(EUR, USD, List.of()));

        assertThat(result.amounts()).isEmpty();
    }

    @Test
    void failsWhenThereAreNoStoredRates() {
        CurrencyConverterAppService service = serviceWith(List.of());

        assertThatThrownBy(() -> service.convert(new ConvertCurrencyCommand(EUR, EUR, List.of(money("1")))))
                .isInstanceOf(ConversionRatesNotAvailableException.class)
                .hasMessage("No conversion rates available");
    }

    @Test
    void failsWhenTheRepositoryReturnsRatesOfDifferentDates() {
        CurrencyConverterAppService service = serviceWith(List.of(
                rate(EUR, USD, "1.10", LATEST),
                rate(EUR, GBP, "0.50", LATEST.minusDays(1))));

        assertThatThrownBy(() -> service.convert(new ConvertCurrencyCommand(EUR, USD, List.of(money("1")))))
                .isInstanceOf(CorruptedConversionRatesException.class);
    }

    @Test
    void failsWhenTheRepositoryHasNoRateForThePair() {
        CurrencyConverterAppService service = serviceWith(List.of(rate(EUR, USD, "1.10", LATEST)));

        assertThatThrownBy(() -> service.convert(new ConvertCurrencyCommand(GBP, ARS, List.of(money("1")))))
                .isInstanceOf(ConversionRateNotFoundException.class)
                .hasMessage("No conversion rate found from GBP to ARS");
    }

    @Test
    void propagatesDomainValidationErrors() {
        CurrencyConverterAppService service = serviceWith(CURRENT_RATES);

        assertThatThrownBy(() -> service.convert(new ConvertCurrencyCommand(null, USD, List.of())))
                .isInstanceOf(InvalidCurrencyException.class)
                .hasMessage("From currency must not be null");
        assertThatThrownBy(() -> service.convert(new ConvertCurrencyCommand(EUR, USD, null)))
                .isInstanceOf(InvalidConversionRequestException.class)
                .hasMessage("Amounts must not be null");
    }
}
