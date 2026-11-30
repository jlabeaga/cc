package com.example.cc.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cc.TestcontainersConfiguration;
import com.example.cc.application.model.ConversionRate;
import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Rate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, ConversionRatesJpaAdapter.class})
class ConversionRatesJpaAdapterTest {

  private static final LocalDate DATE = LocalDate.of(2026, 3, 6);

  @Autowired
  private ConversionRatesJpaAdapter adapter;

  @Autowired
  private ConversionRateJpaRepository jpaRepository;

  @BeforeEach
  void setUp() {
    jpaRepository.deleteAll();
  }

  private void save(String from, String to, String rate) {
    jpaRepository.saveAndFlush(
      new ConversionRateEntity(new ConversionRateId(from, to), new BigDecimal(rate), DATE));
  }

  @Test
  void findRatesReturnsAllTheStoredRates() {
    save("EUR", "USD", "1.200000000012");
    save("EUR", "GBP", "0.80");

    List<ConversionRate> rates = adapter.findRates();

    assertThat(rates).containsExactlyInAnyOrder(
      new ConversionRate(Currency.of("EUR"), Currency.of("USD"), Rate.of(new BigDecimal("1.200000000012")), DATE),
      new ConversionRate(Currency.of("EUR"), Currency.of("GBP"), Rate.of(new BigDecimal("0.80")), DATE));
  }

  @Test
  void findRatesReturnsEmptyWhenThereAreNoRates() {
    assertThat(adapter.findRates()).isEmpty();
  }
}
