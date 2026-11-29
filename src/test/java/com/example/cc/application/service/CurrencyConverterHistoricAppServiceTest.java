package com.example.cc.application.service;

import com.example.cc.application.exception.ConversionRatesNotAvailableException;
import com.example.cc.application.exception.CorruptedConversionRatesException;
import com.example.cc.application.exception.InvalidConversionDateException;
import com.example.cc.application.mapper.ConversionRatesMapper;
import com.example.cc.application.model.ConversionRate;
import com.example.cc.application.port.in.ConvertCurrencyHistoricCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricResult;
import com.example.cc.application.port.out.ConversionRatesHistoricRepository;
import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidCurrencyException;
import com.example.cc.domain.service.CurrencyConverter;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Factor;
import com.example.cc.domain.valueobject.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrencyConverterHistoricAppServiceTest {

    private static final Currency EUR = Currency.of("EUR");
    private static final Currency USD = Currency.of("USD");
    private static final Currency GBP = Currency.of("GBP");

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 29);
    private static final Clock CLOCK = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 23);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 11, 25);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 11, 27);

    private static Factor factor(String value) {
        return Factor.of(new BigDecimal(value));
    }

    private static Money money(String amount) {
        return Money.of(new BigDecimal(amount));
    }

    /**
     * Fake repository holding rates per date. The effective date is the latest date with rates
     * that is not after the requested date (e.g. a Sunday resolves to the previous Friday).
     * It records every date it is asked for, so the tests can check what the service queried.
     * {@link #returningForEveryDate} simulates a broken adapter that ignores the date in findRates.
     */
    private static final class FakeHistoricRepository implements ConversionRatesHistoricRepository {
        private final NavigableMap<LocalDate, List<ConversionRate>> ratesByDate = new TreeMap<>();
        private final List<LocalDate> requestedDates = new ArrayList<>();
        private final List<LocalDate> ratesQueriedFor = new ArrayList<>();
        private List<ConversionRate> brokenRates;

        FakeHistoricRepository with(LocalDate date, Currency from, Currency to, String rate) {
            ratesByDate.computeIfAbsent(date, d -> new ArrayList<>())
                    .add(new ConversionRate(from, to, factor(rate), date));
            return this;
        }

        FakeHistoricRepository returningForEveryDate(List<ConversionRate> rates) {
            this.brokenRates = rates;
            return this;
        }

        @Override
        public Optional<LocalDate> findConversionEffectiveDate(LocalDate conversionRequestDate) {
            requestedDates.add(conversionRequestDate);
            return Optional.ofNullable(ratesByDate.floorKey(conversionRequestDate));
        }

        @Override
        public List<ConversionRate> findRates(LocalDate conversionEffectiveDate) {
            ratesQueriedFor.add(conversionEffectiveDate);
            if (brokenRates != null) {
                return brokenRates;
            }
            return ratesByDate.getOrDefault(conversionEffectiveDate, List.of());
        }
    }

    private static CurrencyConverterHistoricAppService serviceWith(FakeHistoricRepository repository) {
        return new CurrencyConverterHistoricAppService(
                new CurrencyConverter(), repository, new ConversionRatesMapper(), CLOCK);
    }

    private static FakeHistoricRepository mondayAndFridayRates() {
        return new FakeHistoricRepository()
                .with(MONDAY, EUR, USD, "1.10")
                .with(FRIDAY, EUR, USD, "1.20")
                .with(FRIDAY, EUR, GBP, "0.80");
    }

    @Test
    void convertsWithTheRatesOfTheRequestedDate() {
        ConvertCurrencyHistoricResult result = serviceWith(mondayAndFridayRates()).convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("100.00")), MONDAY));

        assertThat(result.amounts()).containsExactly(Map.entry(money("100.00"), money("110.00")));
        assertThat(result.conversionRateEffectiveDate()).isEqualTo(MONDAY);
    }

    @Test
    void differentDatesUseDifferentRates() {
        CurrencyConverterHistoricAppService service = serviceWith(mondayAndFridayRates());
        List<Money> amounts = List.of(money("100.00"));

        assertThat(service.convert(new ConvertCurrencyHistoricCommand(EUR, USD, amounts, MONDAY)).amounts())
                .containsExactly(Map.entry(money("100.00"), money("110.00")));
        assertThat(service.convert(new ConvertCurrencyHistoricCommand(EUR, USD, amounts, FRIDAY)).amounts())
                .containsExactly(Map.entry(money("100.00"), money("120.00")));
    }

    @Test
    void usesTheEffectiveDateResolvedByTheRepository() {
        FakeHistoricRepository repository = mondayAndFridayRates();

        ConvertCurrencyHistoricResult result = serviceWith(repository).convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("10.00")), WEDNESDAY));

        assertThat(repository.requestedDates).containsExactly(WEDNESDAY);
        assertThat(repository.ratesQueriedFor).containsExactly(MONDAY);
        assertThat(result.conversionRateEffectiveDate()).isEqualTo(MONDAY);
        assertThat(result.amounts()).containsExactly(Map.entry(money("10.00"), money("11.00")));
    }

    @Test
    void usesTodayFromTheClockWhenNoDateIsRequested() {
        FakeHistoricRepository repository = mondayAndFridayRates();

        ConvertCurrencyHistoricResult result = serviceWith(repository).convert(
                new ConvertCurrencyHistoricCommand(EUR, GBP, List.of(money("10.00")), null));

        assertThat(repository.requestedDates).containsExactly(TODAY);
        assertThat(result.conversionRateEffectiveDate()).isEqualTo(FRIDAY);
        assertThat(result.amounts()).containsExactly(Map.entry(money("10.00"), money("8.00")));
    }

    @Test
    void acceptsTodayAsRequestedDate() {
        ConvertCurrencyHistoricResult result = serviceWith(mondayAndFridayRates()).convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("1.00")), TODAY));

        assertThat(result.conversionRateEffectiveDate()).isEqualTo(FRIDAY);
    }

    @Test
    void resultKeepsFromAndToCurrencies() {
        ConvertCurrencyHistoricResult result = serviceWith(mondayAndFridayRates()).convert(
                new ConvertCurrencyHistoricCommand(EUR, GBP, List.of(money("1")), FRIDAY));

        assertThat(result.from()).isEqualTo(EUR);
        assertThat(result.to()).isEqualTo(GBP);
    }

    @Test
    void failsOnFutureDateWithoutQueryingTheRepository() {
        FakeHistoricRepository repository = mondayAndFridayRates();
        CurrencyConverterHistoricAppService service = serviceWith(repository);

        assertThatThrownBy(() -> service.convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("1")), TODAY.plusDays(1))))
                .isInstanceOf(InvalidConversionDateException.class)
                .hasMessage("Conversion date 2026-11-30 must not be in the future");
        assertThat(repository.requestedDates).isEmpty();
        assertThat(repository.ratesQueriedFor).isEmpty();
    }

    @Test
    void failsWhenThereAreNoRatesOnOrBeforeTheRequestedDate() {
        FakeHistoricRepository repository = mondayAndFridayRates();
        CurrencyConverterHistoricAppService service = serviceWith(repository);

        assertThatThrownBy(() -> service.convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("1")), MONDAY.minusDays(1))))
                .isInstanceOf(ConversionRatesNotAvailableException.class)
                .hasMessage("No conversion rates available on or before 2026-11-22");
        assertThat(repository.ratesQueriedFor).isEmpty();
    }

    @Test
    void failsWhenTheEffectiveDateHasNoRates() {
        CurrencyConverterHistoricAppService service = serviceWith(
                mondayAndFridayRates().returningForEveryDate(List.of()));

        assertThatThrownBy(() -> service.convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("1")), FRIDAY)))
                .isInstanceOf(CorruptedConversionRatesException.class)
                .hasMessage("No conversion rates found for effective date 2026-11-27");
    }

    @Test
    void failsWhenTheRepositoryReturnsRatesOfAnotherDate() {
        CurrencyConverterHistoricAppService service = serviceWith(mondayAndFridayRates().returningForEveryDate(
                List.of(new ConversionRate(EUR, USD, factor("1.10"), MONDAY))));

        assertThatThrownBy(() -> service.convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("1")), FRIDAY)))
                .isInstanceOf(CorruptedConversionRatesException.class)
                .hasMessage("Conversion rates of 2026-11-23 returned for effective date 2026-11-27");
    }

    @Test
    void failsWhenTheRepositoryReturnsRatesOfDifferentDates() {
        CurrencyConverterHistoricAppService service = serviceWith(mondayAndFridayRates().returningForEveryDate(
                List.of(new ConversionRate(EUR, USD, factor("1.20"), FRIDAY),
                        new ConversionRate(EUR, GBP, factor("0.80"), MONDAY))));

        assertThatThrownBy(() -> service.convert(
                new ConvertCurrencyHistoricCommand(EUR, USD, List.of(money("1")), FRIDAY)))
                .isInstanceOf(CorruptedConversionRatesException.class)
                .hasMessage("Conversion rates of different dates found: 2026-11-27 and 2026-11-23");
    }

    @Test
    void failsWhenTheRatesOfThatDateDoNotContainThePair() {
        // EUR -> GBP exists only on Friday
        CurrencyConverterHistoricAppService service = serviceWith(mondayAndFridayRates());

        assertThatThrownBy(() -> service.convert(
                new ConvertCurrencyHistoricCommand(EUR, GBP, List.of(money("1")), MONDAY)))
                .isInstanceOf(ConversionRateNotFoundException.class)
                .hasMessage("No conversion rate found from EUR to GBP");
    }

    @Test
    void propagatesDomainValidationErrors() {
        CurrencyConverterHistoricAppService service = serviceWith(mondayAndFridayRates());

        assertThatThrownBy(() -> service.convert(
                new ConvertCurrencyHistoricCommand(EUR, null, List.of(), FRIDAY)))
                .isInstanceOf(InvalidCurrencyException.class)
                .hasMessage("To currency must not be null");
    }
}
