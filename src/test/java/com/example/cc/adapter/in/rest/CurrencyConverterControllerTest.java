package com.example.cc.adapter.in.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.cc.application.exception.ConversionRatesNotAvailableException;
import com.example.cc.application.exception.CorruptedConversionRatesException;
import com.example.cc.application.exception.InvalidConversionDateException;
import com.example.cc.application.port.in.ConvertCurrencyCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricResult;
import com.example.cc.application.port.in.ConvertCurrencyHistoricUseCase;
import com.example.cc.application.port.in.ConvertCurrencyResult;
import com.example.cc.application.port.in.ConvertCurrencyUseCase;
import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CurrencyConverterController.class)
@Import({ConvertCurrencyMapper.class, RestExceptionHandler.class})
class CurrencyConverterControllerTest {

  private static final LocalDate DATE = LocalDate.of(2026, 3, 6);

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private ConvertCurrencyUseCase convertCurrencyUseCase;

  @MockitoBean
  private ConvertCurrencyHistoricUseCase convertCurrencyHistoricUseCase;

  private static Money money(String amount) {
    return Money.of(new BigDecimal(amount));
  }

  @Nested
  class Latest {

    @Test
    void convertsAmounts() throws Exception {
      when(convertCurrencyUseCase.convert(any())).thenReturn(new ConvertCurrencyResult(
        Currency.of("EUR"), Currency.of("USD"), Map.of(money("10"), money("11")), DATE));

      mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "USD").param("amounts", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.from").value("EUR"))
        .andExpect(jsonPath("$.to").value("USD"))
        .andExpect(jsonPath("$.amounts['10.00']").value(11.00))
        .andExpect(jsonPath("$.conversionRateEffectiveDate").value("2026-03-06"));
    }

    @Test
    void passesTheRequestToTheUseCase() throws Exception {
      when(convertCurrencyUseCase.convert(any())).thenReturn(new ConvertCurrencyResult(
        Currency.of("EUR"), Currency.of("USD"), Map.of(), DATE));

      mockMvc.perform(get("/api/cc").param("from", "eur").param("to", "USD").param("amounts", "10", "2.5"))
        .andExpect(status().isOk());

      ArgumentCaptor<ConvertCurrencyCommand> captor = ArgumentCaptor.forClass(ConvertCurrencyCommand.class);
      verify(convertCurrencyUseCase).convert(captor.capture());
      org.assertj.core.api.Assertions.assertThat(captor.getValue()).isEqualTo(new ConvertCurrencyCommand(
        Currency.of("EUR"), Currency.of("USD"), java.util.List.of(money("10"), money("2.5"))));
    }

    @Test
    void acceptsCommaSeparatedAmounts() throws Exception {
      when(convertCurrencyUseCase.convert(any())).thenReturn(new ConvertCurrencyResult(
        Currency.of("EUR"), Currency.of("USD"), Map.of(), DATE));

      mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "USD").param("amounts", "10,2.5"))
        .andExpect(status().isOk());

      ArgumentCaptor<ConvertCurrencyCommand> captor = ArgumentCaptor.forClass(ConvertCurrencyCommand.class);
      verify(convertCurrencyUseCase).convert(captor.capture());
      org.assertj.core.api.Assertions.assertThat(captor.getValue().amounts())
        .containsExactly(money("10"), money("2.5"));
    }

    @Test
    void rejectsAnInvalidCurrency() throws Exception {
      mockMvc.perform(get("/api/cc").param("from", "XXY").param("to", "USD").param("amounts", "10"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.title").value("Invalid conversion request"))
        .andExpect(jsonPath("$.detail").value("Invalid ISO 4217 currency code: 'XXY'"));
      verifyNoInteractions(convertCurrencyUseCase);
    }

    @Test
    void rejectsAMissingCurrency() throws Exception {
      mockMvc.perform(get("/api/cc").param("to", "USD").param("amounts", "10"))
        .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMissingAmounts() throws Exception {
      mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "USD"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Amounts must not be null"));
    }

    @Test
    void rejectsANonNumericAmount() throws Exception {
      mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "USD").param("amounts", "abc"))
        .andExpect(status().isBadRequest());
      verifyNoInteractions(convertCurrencyUseCase);
    }

    @Test
    void returnsNotFoundWhenThereIsNoRateForThePair() throws Exception {
      when(convertCurrencyUseCase.convert(any()))
        .thenThrow(new ConversionRateNotFoundException("No conversion rate found from EUR to JPY"));

      mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "JPY").param("amounts", "10"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Conversion rates not found"))
        .andExpect(jsonPath("$.detail").value("No conversion rate found from EUR to JPY"));
    }

    @Test
    void doesNotLeakTheDetailsOfCorruptedRates() throws Exception {
      when(convertCurrencyUseCase.convert(any()))
        .thenThrow(new CorruptedConversionRatesException("mixed dates 2026-03-06 and 2026-02-01"));

      mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "USD").param("amounts", "10"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.status").value(500))
        .andExpect(jsonPath("$.detail").value("The conversion rates are temporarily unavailable"));
    }
  }

  @Nested
  class Historic {

    @Test
    void convertsAmounts() throws Exception {
      when(convertCurrencyHistoricUseCase.convert(any())).thenReturn(new ConvertCurrencyHistoricResult(
        Currency.of("EUR"), Currency.of("USD"), Map.of(money("10"), money("11")), DATE));

      mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10")
          .param("conversionRequestDate", "2026-03-08"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.from").value("EUR"))
        .andExpect(jsonPath("$.to").value("USD"))
        .andExpect(jsonPath("$.amounts['10.00']").value(11.00))
        .andExpect(jsonPath("$.conversionRateEffectiveDate").value("2026-03-06"));

      ArgumentCaptor<ConvertCurrencyHistoricCommand> captor =
        ArgumentCaptor.forClass(ConvertCurrencyHistoricCommand.class);
      verify(convertCurrencyHistoricUseCase).convert(captor.capture());
      org.assertj.core.api.Assertions.assertThat(captor.getValue().conversionRequestDate())
        .isEqualTo(LocalDate.of(2026, 3, 8));
    }

    @Test
    void theDateIsOptional() throws Exception {
      when(convertCurrencyHistoricUseCase.convert(any())).thenReturn(new ConvertCurrencyHistoricResult(
        Currency.of("EUR"), Currency.of("USD"), Map.of(), DATE));

      mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10"))
        .andExpect(status().isOk());

      ArgumentCaptor<ConvertCurrencyHistoricCommand> captor =
        ArgumentCaptor.forClass(ConvertCurrencyHistoricCommand.class);
      verify(convertCurrencyHistoricUseCase).convert(captor.capture());
      org.assertj.core.api.Assertions.assertThat(captor.getValue().conversionRequestDate()).isNull();
    }

    @Test
    void rejectsAMalformedDate() throws Exception {
      mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10")
          .param("conversionRequestDate", "06/03/2026"))
        .andExpect(status().isBadRequest());
      verifyNoInteractions(convertCurrencyHistoricUseCase);
    }

    @Test
    void rejectsADateInTheFuture() throws Exception {
      when(convertCurrencyHistoricUseCase.convert(any()))
        .thenThrow(new InvalidConversionDateException("Conversion date 2999-01-01 must not be in the future"));

      mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10")
          .param("conversionRequestDate", "2999-01-01"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Conversion date 2999-01-01 must not be in the future"));
    }

    @Test
    void returnsNotFoundWhenThereAreNoRatesOnOrBeforeTheDate() throws Exception {
      when(convertCurrencyHistoricUseCase.convert(any()))
        .thenThrow(new ConversionRatesNotAvailableException("No conversion rates available on or before 2000-01-01"));

      mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10")
          .param("conversionRequestDate", "2000-01-01"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("No conversion rates available on or before 2000-01-01"));
    }

    @Test
    void rejectsAnInvalidCurrency() throws Exception {
      mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "??").param("amounts", "10"))
        .andExpect(status().isBadRequest());
    }
  }
}
