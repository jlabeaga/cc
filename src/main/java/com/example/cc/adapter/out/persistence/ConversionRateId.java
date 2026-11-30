package com.example.cc.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;

/** Primary key of conversion_rates: there is a single row per currency pair (the latest rate). */
@Embeddable
public record ConversionRateId(
  @Column(name = "from_currency", length = 3, nullable = false) String fromCurrency,
  @Column(name = "to_currency", length = 3, nullable = false) String toCurrency
) implements Serializable { }
