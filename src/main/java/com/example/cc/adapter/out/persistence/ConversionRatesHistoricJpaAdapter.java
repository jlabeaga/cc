package com.example.cc.adapter.out.persistence;

import com.example.cc.application.model.ConversionRate;
import com.example.cc.application.port.out.ConversionRatesHistoricRepository;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Rate;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Output adapter reading the present and past rates from the conversion_rates_historic table.
 */
@Component
@Transactional(readOnly = true)
public class ConversionRatesHistoricJpaAdapter implements ConversionRatesHistoricRepository {

  private final ConversionRateHistoricJpaRepository repository;

  public ConversionRatesHistoricJpaAdapter(ConversionRateHistoricJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public Optional<LocalDate> findConversionEffectiveDate(LocalDate conversionRequestDate) {
    return repository.findLatestRateDateOnOrBefore(conversionRequestDate);
  }

  @Override
  public List<ConversionRate> findRates(LocalDate conversionEffectiveDate) {
    return repository.findByIdRateDate(conversionEffectiveDate).stream()
      .map(ConversionRatesHistoricJpaAdapter::toModel)
      .toList();
  }

  private static ConversionRate toModel(ConversionRateHistoricEntity entity) {
    ConversionRateHistoricId id = entity.getId();
    return new ConversionRate(
      Currency.of(id.fromCurrency()),
      Currency.of(id.toCurrency()),
      Rate.of(entity.getRate()),
      id.rateDate());
  }
}
