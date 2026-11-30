package com.example.cc.adapter.config;

import com.example.cc.application.mapper.ConversionRatesMapper;
import com.example.cc.application.port.in.ConvertCurrencyHistoricUseCase;
import com.example.cc.application.port.in.ConvertCurrencyUseCase;
import com.example.cc.application.port.out.ConversionRatesHistoricRepository;
import com.example.cc.application.port.out.ConversionRatesRepository;
import com.example.cc.application.service.CurrencyConverterAppService;
import com.example.cc.application.service.CurrencyConverterHistoricAppService;
import com.example.cc.domain.service.CurrencyConverter;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the application services as Spring beans, keeping the application layer free of framework annotations.
 */
@Configuration
public class ApplicationConfig {

  @Bean
  public Clock clock() {
    return Clock.systemDefaultZone();
  }

  @Bean
  public ConversionRatesMapper conversionRatesMapper() {
    return new ConversionRatesMapper();
  }

  @Bean
  public ConvertCurrencyUseCase convertCurrencyUseCase(
    CurrencyConverter currencyConverter, ConversionRatesRepository repository, ConversionRatesMapper mapper) {
    return new CurrencyConverterAppService(currencyConverter, repository, mapper);
  }

  @Bean
  public ConvertCurrencyHistoricUseCase convertCurrencyHistoricUseCase(
    CurrencyConverter currencyConverter, ConversionRatesHistoricRepository repository,
    ConversionRatesMapper mapper, Clock clock) {
    return new CurrencyConverterHistoricAppService(currencyConverter, repository, mapper, clock);
  }
}
