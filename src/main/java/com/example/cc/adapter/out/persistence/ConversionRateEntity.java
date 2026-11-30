package com.example.cc.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/** A row of conversion_rates: the latest rate of a currency pair. */
@Entity
@Table(name = "conversion_rates")
public class ConversionRateEntity {

  @EmbeddedId
  private ConversionRateId id;

  @Column(name = "rate", nullable = false, precision = 22, scale = 12)
  private BigDecimal rate;

  @Column(name = "rate_date", nullable = false)
  private LocalDate rateDate;

  protected ConversionRateEntity() {
    // required by JPA
  }

  public ConversionRateEntity(ConversionRateId id, BigDecimal rate, LocalDate rateDate) {
    this.id = id;
    this.rate = rate;
    this.rateDate = rateDate;
  }

  public ConversionRateId getId() {
    return id;
  }

  public BigDecimal getRate() {
    return rate;
  }

  public LocalDate getRateDate() {
    return rateDate;
  }
}
