package com.example.cc.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.cc.application.port.in.ConvertCurrencyCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricResult;
import com.example.cc.application.port.in.ConvertCurrencyResult;
import com.example.cc.domain.exception.InvalidConversionRequestException;
import com.example.cc.domain.exception.InvalidCurrencyException;
import com.example.cc.domain.exception.InvalidMoneyException;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConvertCurrencyMapperTest {

  private static final LocalDate DATE = LocalDate.of(2026, 3, 6);

  private final ConvertCurrencyMapper mapper = new ConvertCurrencyMapper();

  private static Money money(String amount) {
    return Money.of(new BigDecimal(amount));
  }

  private static Map<Money, Money> amounts() {
    Map<Money, Money> amounts = new LinkedHashMap<>();
    amounts.put(money("10"), money("11"));
    amounts.put(money("3"), money("3.3"));
    amounts.put(money("1"), money("1.1"));
    return amounts;
  }

  @Test
  void mapsRequestToCommand() {
    ConvertCurrencyCommand command = mapper.toCommand(
      new CurrencyConverterRequest("eur", "USD", List.of(new BigDecimal("10"), new BigDecimal("2.555"))));

    assertThat(command.from()).isEqualTo(Currency.of("EUR"));
    assertThat(command.to()).isEqualTo(Currency.of("USD"));
    assertThat(command.amounts()).containsExactly(money("10.00"), money("2.56"));
  }

  @Test
  void mapsHistoricRequestToCommand() {
    ConvertCurrencyHistoricCommand command = mapper.toCommand(
      new CurrencyConverterHistoricRequest("EUR", "GBP", List.of(new BigDecimal("5")), DATE));

    assertThat(command.from()).isEqualTo(Currency.of("EUR"));
    assertThat(command.to()).isEqualTo(Currency.of("GBP"));
    assertThat(command.amounts()).containsExactly(money("5"));
    assertThat(command.conversionRequestDate()).isEqualTo(DATE);
  }

  @Test
  void keepsAMissingHistoricDateAsNull() {
    ConvertCurrencyHistoricCommand command = mapper.toCommand(
      new CurrencyConverterHistoricRequest("EUR", "GBP", List.of(new BigDecimal("5")), null));

    assertThat(command.conversionRequestDate()).isNull();
  }

  @Test
  void mapsResultToResponseKeepingTheOrder() {
    CurrencyConverterResponse response = mapper.toResponse(
      new ConvertCurrencyResult(Currency.of("EUR"), Currency.of("USD"), amounts(), DATE));

    assertThat(response.from()).isEqualTo("EUR");
    assertThat(response.to()).isEqualTo("USD");
    assertThat(response.conversionRateEffectiveDate()).isEqualTo(DATE);
    assertThat(response.amounts().entrySet()).extracting(Map.Entry::getKey, Map.Entry::getValue)
      .containsExactly(
        org.assertj.core.groups.Tuple.tuple(new BigDecimal("10.00"), new BigDecimal("11.00")),
        org.assertj.core.groups.Tuple.tuple(new BigDecimal("3.00"), new BigDecimal("3.30")),
        org.assertj.core.groups.Tuple.tuple(new BigDecimal("1.00"), new BigDecimal("1.10")));
  }

  @Test
  void mapsHistoricResultToResponse() {
    CurrencyConverterHistoricResponse response = mapper.toResponse(
      new ConvertCurrencyHistoricResult(Currency.of("EUR"), Currency.of("USD"), amounts(), DATE));

    assertThat(response.from()).isEqualTo("EUR");
    assertThat(response.to()).isEqualTo("USD");
    assertThat(response.conversionRateEffectiveDate()).isEqualTo(DATE);
    assertThat(response.amounts()).hasSize(3)
      .containsEntry(new BigDecimal("10.00"), new BigDecimal("11.00"));
  }

  @Test
  void rejectsNullRequests() {
    assertThatThrownBy(() -> mapper.toCommand((CurrencyConverterRequest) null))
      .isInstanceOf(InvalidConversionRequestException.class);
    assertThatThrownBy(() -> mapper.toCommand((CurrencyConverterHistoricRequest) null))
      .isInstanceOf(InvalidConversionRequestException.class);
  }

  @Test
  void rejectsMissingAmounts() {
    assertThatThrownBy(() -> mapper.toCommand(new CurrencyConverterRequest("EUR", "USD", null)))
      .isInstanceOf(InvalidConversionRequestException.class)
      .hasMessage("Amounts must not be null");
    assertThatThrownBy(() -> mapper.toCommand(new CurrencyConverterHistoricRequest("EUR", "USD", null, DATE)))
      .isInstanceOf(InvalidConversionRequestException.class);
  }

  @Test
  void rejectsNullAmountElements() {
    List<BigDecimal> amounts = Arrays.asList(new BigDecimal("1"), null);

    assertThatThrownBy(() -> mapper.toCommand(new CurrencyConverterRequest("EUR", "USD", amounts)))
      .isInstanceOf(InvalidMoneyException.class);
  }

  @Test
  void rejectsInvalidOrMissingCurrencies() {
    List<BigDecimal> amounts = List.of(BigDecimal.ONE);

    assertThatThrownBy(() -> mapper.toCommand(new CurrencyConverterRequest("XXY", "USD", amounts)))
      .isInstanceOf(InvalidCurrencyException.class);
    assertThatThrownBy(() -> mapper.toCommand(new CurrencyConverterRequest("EUR", null, amounts)))
      .isInstanceOf(InvalidCurrencyException.class);
    assertThatThrownBy(() -> mapper.toCommand(new CurrencyConverterHistoricRequest(null, "USD", amounts, DATE)))
      .isInstanceOf(InvalidCurrencyException.class);
  }
}
