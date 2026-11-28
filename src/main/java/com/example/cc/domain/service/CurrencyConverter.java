package com.example.cc.domain.service;

import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidConversionRatesException;
import com.example.cc.domain.exception.InvalidConversionRequestException;
import com.example.cc.domain.exception.InvalidCurrencyException;
import com.example.cc.domain.valueobject.CCInput;
import com.example.cc.domain.valueobject.CCOutput;
import com.example.cc.domain.valueobject.ConversionRates;
import com.example.cc.domain.valueobject.Factor;
import com.example.cc.domain.valueobject.Money;

import java.util.LinkedHashMap;
import java.util.Map;

public class CurrencyConverter {

  private final ConversionRates conversionRates;

  /**
   * @throws InvalidConversionRatesException if the rates are null
   */
  public CurrencyConverter(ConversionRates conversionRates) {
    if (conversionRates == null) {
      throw new InvalidConversionRatesException("Conversion rates must not be null");
    }
    this.conversionRates = conversionRates;
  }

  /**
   * Converts every amount of the input from the "from" currency to the "to" currency.
   * The result maps each original amount to its converted amount, preserving input order.
   * The rate is resolved as described in {@link ConversionRates#rateFor}.
   *
   * @throws InvalidConversionRequestException if the input, its amounts or any amount is null
   * @throws InvalidCurrencyException          if the from or to currency is null
   * @throws ConversionRateNotFoundException   if no rate can be resolved for the (from, to) pair
   */
  public CCOutput convert(CCInput ccInput) {
    if (ccInput == null) {
      throw new InvalidConversionRequestException("Conversion input must not be null");
    }
    if (ccInput.from() == null) {
      throw new InvalidCurrencyException("From currency must not be null");
    }
    if (ccInput.to() == null) {
      throw new InvalidCurrencyException("To currency must not be null");
    }
    if (ccInput.amounts() == null) {
      throw new InvalidConversionRequestException("Amounts must not be null");
    }

    Factor factor = conversionRates.rateFor(ccInput.from(), ccInput.to());

    Map<Money, Money> converted = new LinkedHashMap<>();
    for (Money amount : ccInput.amounts()) {
      if (amount == null) {
        throw new InvalidConversionRequestException("Amounts must not contain null elements");
      }
      converted.put(amount, Factor.multiply(amount, factor));
    }
    return new CCOutput(ccInput.from(), ccInput.to(), converted);
  }
}
