package com.example.cc.application.service;

import com.example.cc.application.mapper.ConversionRatesMapper;
import com.example.cc.application.model.DatedConversionRates;
import com.example.cc.application.port.in.ConvertCurrencyCommand;
import com.example.cc.application.port.in.ConvertCurrencyResult;
import com.example.cc.application.port.in.ConvertCurrencyUseCase;
import com.example.cc.application.port.out.ConversionRatesRepository;
import com.example.cc.domain.service.CurrencyConverter;
import com.example.cc.domain.valueobject.CCInput;
import com.example.cc.domain.valueobject.CCOutput;

public class CurrencyConverterAppService implements ConvertCurrencyUseCase {

  private final CurrencyConverter currencyConverter;
  private final ConversionRatesRepository repository;
  private final ConversionRatesMapper mapper;

  public CurrencyConverterAppService(
    CurrencyConverter currencyConverter,
    ConversionRatesRepository repository, ConversionRatesMapper mapper) {

    this.currencyConverter = currencyConverter;
    this.repository = repository;
    this.mapper = mapper;
  }

  @Override
  public ConvertCurrencyResult convert(ConvertCurrencyCommand command) {

    DatedConversionRates currentRates = mapper.toDatedConversionRates(repository.findRates());

    CCInput ccInput = new CCInput(command.from(), command.to(), command.amounts());
    CCOutput output = currencyConverter.convert(ccInput, currentRates.conversionRates());

    return
      new ConvertCurrencyResult(
        command.from(),
        command.to(),
        output.amounts(),
        currentRates.rateDate());
  }
}
