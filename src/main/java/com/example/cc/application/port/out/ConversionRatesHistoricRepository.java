package com.example.cc.application.port.out;

import com.example.cc.application.model.ConversionRate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ConversionRatesHistoricRepository {

  /**
   * @return the latest date with stored rates that is not after the given date,
   *         or empty if there are no rates on or before it
   */
  Optional<LocalDate> findConversionEffectiveDate(LocalDate conversionRequestDate);

  /**
   * @return all the rates of the given date
   */
  List<ConversionRate> findRates(LocalDate conversionEffectiveDate);
}
