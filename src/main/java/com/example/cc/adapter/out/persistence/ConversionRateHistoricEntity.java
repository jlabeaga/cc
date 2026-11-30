package com.example.cc.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** A row of conversion_rates_historic: the rate of a currency pair on a given date. */
@Entity
@Table(name = "conversion_rates_historic")
public class ConversionRateHistoricEntity {

  @EmbeddedId
  private ConversionRateHistoricId id;

  @Column(name = "rate", nullable = false, precision = 22, scale = 12)
  private BigDecimal rate;

  protected ConversionRateHistoricEntity() {
    // required by JPA
  }

  public ConversionRateHistoricEntity(ConversionRateHistoricId id, BigDecimal rate) {
    this.id = id;
    this.rate = rate;
  }

  public ConversionRateHistoricId getId() {
    return id;
  }

  public BigDecimal getRate() {
    return rate;
  }
}
