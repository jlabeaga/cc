package com.example.cc.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.time.LocalDate;

/** Primary key of conversion_rates_historic: one rate per currency pair and date. */
@Embeddable
public record ConversionRateHistoricId(
  @Column(name = "from_currency", length = 3, nullable = false) String fromCurrency,
  @Column(name = "to_currency", length = 3, nullable = false) String toCurrency,
  @Column(name = "rate_date", nullable = false) LocalDate rateDate
) implements Serializable { }
