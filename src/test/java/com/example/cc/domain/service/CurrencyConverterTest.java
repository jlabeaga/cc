package com.example.cc.domain.service;

import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidConversionRatesException;
import com.example.cc.domain.exception.InvalidConversionRequestException;
import com.example.cc.domain.exception.InvalidCurrencyException;
import com.example.cc.domain.valueobject.CCInput;
import com.example.cc.domain.valueobject.CCOutput;
import com.example.cc.domain.valueobject.ConversionRates;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.CurrencyPair;
import com.example.cc.domain.valueobject.Factor;
import com.example.cc.domain.valueobject.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrencyConverterTest {

    private static final Currency EUR = Currency.of("EUR");
    private static final Currency USD = Currency.of("USD");
    private static final Currency GBP = Currency.of("GBP");
    private static final Currency CHF = Currency.of("CHF");

    private final CurrencyConverter converter = new CurrencyConverter();

    private final ConversionRates rates = new ConversionRates(Map.of(
            CurrencyPair.of(EUR, USD), factor("1.10"),
            CurrencyPair.of(USD, EUR), factor("0.90"),
            CurrencyPair.of(EUR, GBP), factor("0.50")
    ));

    private static Factor factor(String value) {
        return Factor.of(new BigDecimal(value));
    }

    private static Money money(String amount) {
        return Money.of(new BigDecimal(amount));
    }

    @Test
    void convertsSingleAmount() {
        CCOutput output = converter.convert(new CCInput(EUR, USD, List.of(money("100.00"))), rates);

        assertThat(output.amounts()).containsExactly(Map.entry(money("100.00"), money("110.00")));
    }

    @Test
    void convertsAllAmountsMappingEachOriginalToItsResult() {
        CCOutput output = converter.convert(
                new CCInput(EUR, USD, List.of(money("1.00"), money("10.50"), money("200"))), rates);

        assertThat(output.amounts()).containsExactly(
                Map.entry(money("1.00"), money("1.10")),
                Map.entry(money("10.50"), money("11.55")),
                Map.entry(money("200.00"), money("220.00")));
    }

    @Test
    void outputKeepsFromAndToCurrencies() {
        CCOutput output = converter.convert(new CCInput(EUR, USD, List.of(money("1"))), rates);

        assertThat(output.from()).isEqualTo(EUR);
        assertThat(output.to()).isEqualTo(USD);
    }

    @Test
    void preservesInputOrder() {
        CCOutput output = converter.convert(
                new CCInput(EUR, USD, List.of(money("3"), money("1"), money("2"))), rates);

        assertThat(output.amounts().keySet()).containsExactly(money("3"), money("1"), money("2"));
    }

    @Test
    void usesDirectionOfThePair() {
        Money hundred = money("100");

        assertThat(converter.convert(new CCInput(EUR, USD, List.of(hundred)), rates).amounts())
                .containsEntry(hundred, money("110.00"));
        assertThat(converter.convert(new CCInput(USD, EUR, List.of(hundred)), rates).amounts())
                .containsEntry(hundred, money("90.00"));
    }

    @Test
    void roundsEachResultHalfEven() {
        CCOutput output = converter.convert(
                new CCInput(EUR, GBP, List.of(money("0.05"), money("0.15"), money("0.07"))), rates);

        assertThat(output.amounts()).containsExactly(
                Map.entry(money("0.05"), money("0.02")),   // 0.025 -> 0.02
                Map.entry(money("0.15"), money("0.08")),   // 0.075 -> 0.08
                Map.entry(money("0.07"), money("0.04")));  // 0.035 -> 0.04
    }

    @Test
    void convertsZeroAndNegativeAmounts() {
        CCOutput output = converter.convert(
                new CCInput(EUR, USD, List.of(money("0"), money("-10"))), rates);

        assertThat(output.amounts()).containsExactly(
                Map.entry(money("0.00"), money("0.00")),
                Map.entry(money("-10.00"), money("-11.00")));
    }

    @Test
    void emptyAmountsGiveEmptyResult() {
        CCOutput output = converter.convert(new CCInput(EUR, USD, List.of()), rates);

        assertThat(output.amounts()).isEmpty();
    }

    @Test
    void duplicateAmountsCollapseIntoOneEntry() {
        CCOutput output = converter.convert(
                new CCInput(EUR, USD, List.of(money("10"), money("10.00"))), rates);

        assertThat(output.amounts()).containsExactly(Map.entry(money("10.00"), money("11.00")));
    }

    @Test
    void sameCurrencyReturnsSameAmounts() {
        CCOutput output = converter.convert(new CCInput(EUR, EUR, List.of(money("42.42"))), rates);

        assertThat(output.amounts()).containsExactly(Map.entry(money("42.42"), money("42.42")));
    }

    @Test
    void usesInverseRateWhenDirectRateIsMissing() {
        // GBP -> EUR is not in the table (only EUR -> GBP = 0.50 is), so 1 / 0.50 = 2 is used
        CCOutput output = converter.convert(
                new CCInput(GBP, EUR, List.of(money("10.00"), money("0.25"))), rates);

        assertThat(output.amounts()).containsExactly(
                Map.entry(money("10.00"), money("20.00")),
                Map.entry(money("0.25"), money("0.50")));
    }

    @Test
    void roundsAmountsConvertedWithNonTerminatingInverseRate() {
        ConversionRates threeToOne = new ConversionRates(Map.of(CurrencyPair.of(EUR, USD), factor("3")));

        CCOutput output = converter.convert(
                new CCInput(USD, EUR, List.of(money("10.00"), money("20.00"))), threeToOne);

        // 1/3 = 0.3333333333
        assertThat(output.amounts()).containsExactly(
                Map.entry(money("10.00"), money("3.33")),
                Map.entry(money("20.00"), money("6.67")));
    }

    @Test
    void convertsThroughUsdWhenNeitherDirectNorInverseRateExists() {
        ConversionRates viaUsd = new ConversionRates(Map.of(
                CurrencyPair.of(EUR, USD), factor("1.25"),
                CurrencyPair.of(USD, CHF), factor("0.80")));

        // EUR -> USD = 1.25 ; USD -> CHF = 0.80 ; EUR -> CHF = 1.00
        CCOutput output = converter.convert(
                new CCInput(EUR, CHF, List.of(money("100.00"), money("33.33"))), viaUsd);

        assertThat(output.amounts()).containsExactly(
                Map.entry(money("100.00"), money("100.00")),
                Map.entry(money("33.33"), money("33.33")));
    }

    @Test
    void convertsThroughUsdUsingInverseLegs() {
        ConversionRates viaUsd = new ConversionRates(Map.of(
                CurrencyPair.of(EUR, USD), factor("1.25"),
                CurrencyPair.of(USD, CHF), factor("0.50")));

        // CHF -> USD = 1/0.50 = 2 ; USD -> EUR = 1/1.25 = 0.8 ; CHF -> EUR = 1.6
        CCOutput output = converter.convert(new CCInput(CHF, EUR, List.of(money("10.00"))), viaUsd);

        assertThat(output.amounts()).containsExactly(Map.entry(money("10.00"), money("16.00")));
    }

    @Test
    void sameConverterWorksWithDifferentRatesOnEachCall() {
        ConversionRates otherRates = new ConversionRates(Map.of(CurrencyPair.of(EUR, USD), factor("2")));
        CCInput input = new CCInput(EUR, USD, List.of(money("10.00")));

        assertThat(converter.convert(input, rates).amounts())
                .containsExactly(Map.entry(money("10.00"), money("11.00")));
        assertThat(converter.convert(input, otherRates).amounts())
                .containsExactly(Map.entry(money("10.00"), money("20.00")));
    }

    @Test
    void failsWhenNoDirectInverseOrUsdRoute() {
        assertThatThrownBy(() -> converter.convert(new CCInput(GBP, CHF, List.of(money("1"))), rates))
                .isInstanceOf(ConversionRateNotFoundException.class)
                .hasMessage("No conversion rate found from GBP to CHF");
    }

    @Test
    void failsOnNullInput() {
        assertThatThrownBy(() -> converter.convert(null, rates))
                .isInstanceOf(InvalidConversionRequestException.class)
                .hasMessage("Conversion input must not be null");
    }

    @Test
    void failsOnNullCurrencies() {
        assertThatThrownBy(() -> converter.convert(new CCInput(null, USD, List.of()), rates))
                .isInstanceOf(InvalidCurrencyException.class)
                .hasMessage("From currency must not be null");
        assertThatThrownBy(() -> converter.convert(new CCInput(EUR, null, List.of()), rates))
                .isInstanceOf(InvalidCurrencyException.class)
                .hasMessage("To currency must not be null");
    }

    @Test
    void failsOnNullAmountsList() {
        assertThatThrownBy(() -> converter.convert(new CCInput(EUR, USD, null), rates))
                .isInstanceOf(InvalidConversionRequestException.class)
                .hasMessage("Amounts must not be null");
    }

    @Test
    void failsOnNullAmountElement() {
        List<Money> amounts = Arrays.asList(money("1"), null);

        assertThatThrownBy(() -> converter.convert(new CCInput(EUR, USD, amounts), rates))
                .isInstanceOf(InvalidConversionRequestException.class)
                .hasMessage("Amounts must not contain null elements");
    }

    @Test
    void failsOnNullRates() {
        assertThatThrownBy(() -> converter.convert(new CCInput(EUR, USD, List.of(money("1"))), null))
                .isInstanceOf(InvalidConversionRatesException.class)
                .hasMessage("Conversion rates must not be null");
    }
}
