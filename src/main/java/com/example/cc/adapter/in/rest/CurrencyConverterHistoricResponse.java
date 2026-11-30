package com.example.cc.adapter.in.rest;

import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record CurrencyConverterHistoricResponse(
  String from,
  String to,
  Map<BigDecimal, BigDecimal> amounts,
  LocalDate conversionRateEffectiveDate
) { }
