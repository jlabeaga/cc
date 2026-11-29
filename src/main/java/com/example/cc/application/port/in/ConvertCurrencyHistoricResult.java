package com.example.cc.application.port.in;

import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Money;

import java.time.LocalDate;
import java.util.Map;

public record ConvertCurrencyHistoricResult(
  Currency from,
  Currency to,
  Map<Money, Money> amounts,
  LocalDate conversionRateEffectiveDate
) { }
