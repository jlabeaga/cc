package com.example.cc.adapter.config;

import com.example.cc.domain.service.CurrencyConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the domain services as Spring beans, keeping the domain layer free of framework annotations.
 */
@Configuration
public class DomainConfig {

  @Bean
  public CurrencyConverter currencyConverter() {
    return new CurrencyConverter();
  }
}
