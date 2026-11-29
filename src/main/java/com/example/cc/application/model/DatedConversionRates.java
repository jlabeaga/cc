package com.example.cc.application.model;

import com.example.cc.domain.valueobject.ConversionRates;

import java.time.LocalDate;

/**
 * The conversion rates of a single date, together with that date.
 */
public record DatedConversionRates(
  LocalDate rateDate,
  ConversionRates conversionRates
) { }
