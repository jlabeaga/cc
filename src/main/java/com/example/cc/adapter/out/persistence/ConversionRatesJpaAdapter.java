package com.example.cc.adapter.out.persistence;

import com.example.cc.application.model.ConversionRate;
import com.example.cc.application.port.out.ConversionRatesRepository;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Rate;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Output adapter reading the latest rates from the conversion_rates table,
 * which only holds the rates of the most recent date.
 */
@Component
@Transactional(readOnly = true)
public class ConversionRatesJpaAdapter implements ConversionRatesRepository {

  private final ConversionRateJpaRepository repository;

  public ConversionRatesJpaAdapter(ConversionRateJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public List<ConversionRate> findRates() {
    return repository.findAll().stream()
      .map(ConversionRatesJpaAdapter::toModel)
      .toList();
  }

  private static ConversionRate toModel(ConversionRateEntity entity) {
    ConversionRateId id = entity.getId();
    return new ConversionRate(
      Currency.of(id.fromCurrency()),
      Currency.of(id.toCurrency()),
      Rate.of(entity.getRate()),
      entity.getRateDate());
  }
}
