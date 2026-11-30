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
@Import({TestcontainersConfiguration.class, ConversionRatesHistoricJpaAdapter.class})
class ConversionRatesHistoricJpaAdapterTest {

  private static final LocalDate MONDAY = LocalDate.of(2026, 3, 2);
  private static final LocalDate FRIDAY = LocalDate.of(2026, 3, 6);

  @Autowired
  private ConversionRatesHistoricJpaAdapter adapter;

  @Autowired
  private ConversionRateHistoricJpaRepository jpaRepository;

  @BeforeEach
  void setUp() {
    jpaRepository.deleteAll();
    save("EUR", "USD", "1.10", MONDAY);
    save("EUR", "USD", "1.200000000012", FRIDAY);
    save("EUR", "GBP", "0.80", FRIDAY);
  }

  private void save(String from, String to, String rate, LocalDate date) {
    jpaRepository.saveAndFlush(
      new ConversionRateHistoricEntity(new ConversionRateHistoricId(from, to, date), new BigDecimal(rate)));
  }

  @Test
  void effectiveDateIsTheLatestDateNotAfterTheRequestedOne() {
    assertThat(adapter.findConversionEffectiveDate(LocalDate.of(2026, 3, 4))).contains(MONDAY);
    assertThat(adapter.findConversionEffectiveDate(FRIDAY)).contains(FRIDAY);
    assertThat(adapter.findConversionEffectiveDate(LocalDate.of(2026, 4, 1))).contains(FRIDAY);
  }

  @Test
  void effectiveDateIsEmptyWhenThereAreNoRatesOnOrBefore() {
    assertThat(adapter.findConversionEffectiveDate(MONDAY.minusDays(1))).isEmpty();
  }

  @Test
  void findRatesReturnsOnlyTheRatesOfTheGivenDate() {
    List<ConversionRate> rates = adapter.findRates(FRIDAY);

    assertThat(rates).containsExactlyInAnyOrder(
      new ConversionRate(Currency.of("EUR"), Currency.of("USD"), Rate.of(new BigDecimal("1.200000000012")), FRIDAY),
      new ConversionRate(Currency.of("EUR"), Currency.of("GBP"), Rate.of(new BigDecimal("0.80")), FRIDAY));
  }

  @Test
  void findRatesReturnsEmptyForUnknownDate() {
    assertThat(adapter.findRates(LocalDate.of(2026, 3, 3))).isEmpty();
  }
}
