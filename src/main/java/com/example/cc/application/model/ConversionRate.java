package com.example.cc.application.model;

import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Rate;

import java.time.LocalDate;

public record ConversionRate(
  Currency from,
  Currency to,
  Rate rate,
  LocalDate rateDate
) {
}
