package com.example.cc.application.service;

import com.example.cc.application.exception.ConversionRatesNotAvailableException;
import com.example.cc.application.exception.CorruptedConversionRatesException;
import com.example.cc.application.exception.InvalidConversionDateException;
import com.example.cc.application.mapper.ConversionRatesMapper;
import com.example.cc.application.model.ConversionRate;
import com.example.cc.application.model.DatedConversionRates;
import com.example.cc.application.port.in.ConvertCurrencyHistoricCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricResult;
import com.example.cc.application.port.in.ConvertCurrencyHistoricUseCase;
import com.example.cc.application.port.out.ConversionRatesHistoricRepository;
import com.example.cc.domain.service.CurrencyConverter;
import com.example.cc.domain.valueobject.CCInput;
import com.example.cc.domain.valueobject.CCOutput;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class CurrencyConverterHistoricAppService implements ConvertCurrencyHistoricUseCase {

  private final CurrencyConverter currencyConverter;
  private final ConversionRatesHistoricRepository repository;
  private final ConversionRatesMapper mapper;
  private final Clock clock;

  public CurrencyConverterHistoricAppService(
    CurrencyConverter currencyConverter,
    ConversionRatesHistoricRepository repository, ConversionRatesMapper mapper,
    Clock clock) {

    this.currencyConverter = currencyConverter;
    this.repository = repository;
    this.mapper = mapper;
    this.clock = clock;
  }

  /**
   * @throws InvalidConversionDateException       if the requested date is in the future
   * @throws ConversionRatesNotAvailableException if there are no rates on or before the requested date
   * @throws CorruptedConversionRatesException    if the stored rates of the effective date are inconsistent
   */
  @Override
  public ConvertCurrencyHistoricResult convert(ConvertCurrencyHistoricCommand command) {

    LocalDate intendedConversionDate = getIntendedConversionDate(command);
    LocalDate conversionEffectiveDate = repository.findConversionEffectiveDate(intendedConversionDate)
      .orElseThrow(() -> new ConversionRatesNotAvailableException(
        "No conversion rates available on or before " + intendedConversionDate));
    DatedConversionRates rates = findRates(conversionEffectiveDate);

    CCInput ccInput = new CCInput(command.from(), command.to(), command.amounts());
    CCOutput output = currencyConverter.convert(ccInput, rates.conversionRates());

    return
      new ConvertCurrencyHistoricResult(
        command.from(),
        command.to(),
        output.amounts(),
        conversionEffectiveDate);
  }

  private LocalDate getIntendedConversionDate(ConvertCurrencyHistoricCommand command) {
    LocalDate today = LocalDate.now(clock);
    LocalDate conversionDate = command.conversionRequestDate();
    if (conversionDate == null) {
      return today;
    }
    if (conversionDate.isAfter(today)) {
      throw new InvalidConversionDateException(
        "Conversion date " + conversionDate + " must not be in the future");
    }
    return conversionDate;
  }

  private DatedConversionRates findRates(LocalDate conversionEffectiveDate) {
    List<ConversionRate> rates = repository.findRates(conversionEffectiveDate);
    if (rates == null || rates.isEmpty()) {
      // the repository has just reported this date as having rates
      throw new CorruptedConversionRatesException(
        "No conversion rates found for effective date " + conversionEffectiveDate);
    }
    DatedConversionRates datedRates = mapper.toDatedConversionRates(rates);
    if (!datedRates.rateDate().equals(conversionEffectiveDate)) {
      throw new CorruptedConversionRatesException(
        "Conversion rates of " + datedRates.rateDate() + " returned for effective date " + conversionEffectiveDate);
    }
    return datedRates;
  }

}
