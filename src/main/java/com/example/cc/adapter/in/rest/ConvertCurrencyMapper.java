package com.example.cc.adapter.in.rest;

import com.example.cc.application.port.in.ConvertCurrencyCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricResult;
import com.example.cc.application.port.in.ConvertCurrencyResult;
import com.example.cc.domain.exception.InvalidConversionRequestException;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Money;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Maps between the REST DTOs (primitive types) and the application layer objects (domain types).
 * Invalid currency codes or amounts are rejected by the domain value objects.
 */
@Component
public class ConvertCurrencyMapper {

  ConvertCurrencyCommand toCommand(CurrencyConverterRequest request) {
    requireRequest(request);
    return new ConvertCurrencyCommand(
        Currency.of(request.from()),
        Currency.of(request.to()),
        toMoneyList(request.amounts()));
  }

  CurrencyConverterResponse toResponse(ConvertCurrencyResult result) {
    return new CurrencyConverterResponse(
        result.from().code(),
        result.to().code(),
        toAmountsMap(result.amounts()),
        result.conversionRateEffectiveDate());
  }

  ConvertCurrencyHistoricCommand toCommand(CurrencyConverterHistoricRequest request) {
    requireRequest(request);
    return new ConvertCurrencyHistoricCommand(
        Currency.of(request.from()),
        Currency.of(request.to()),
        toMoneyList(request.amounts()),
        request.conversionRequestDate());
  }

  CurrencyConverterHistoricResponse toResponse(ConvertCurrencyHistoricResult result) {
    return new CurrencyConverterHistoricResponse(
        result.from().code(),
        result.to().code(),
        toAmountsMap(result.amounts()),
        result.conversionRateEffectiveDate());
  }

  private static void requireRequest(Object request) {
    if (request == null) {
      throw new InvalidConversionRequestException("Request must not be null");
    }
  }

  private static List<Money> toMoneyList(List<BigDecimal> amounts) {
    if (amounts == null) {
      throw new InvalidConversionRequestException("Amounts must not be null");
    }
    return amounts.stream().map(Money::of).toList();
  }

  /** Keeps the iteration order of the result. */
  private static Map<BigDecimal, BigDecimal> toAmountsMap(Map<Money, Money> amounts) {
    Map<BigDecimal, BigDecimal> response = new LinkedHashMap<>();
    amounts.forEach((source, converted) -> response.put(source.getAmount(), converted.getAmount()));
    return response;
  }
}
