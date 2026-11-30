package com.example.cc.adapter.in.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.cc.TestcontainersConfiguration;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End to end test: REST controller, application services, JPA adapters and a real PostgreSQL database
 * with the Flyway schema. conversion_rates holds the latest rates, conversion_rates_historic all of them.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CurrencyConverterIntegrationTest {

  private static final LocalDate PREVIOUS = LocalDate.of(2026, 2, 1);
  private static final LocalDate LATEST = LocalDate.of(2026, 3, 1);

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private JdbcTemplate jdbc;

  @BeforeEach
  void setUp() {
    jdbc.update("delete from conversion_rates");
    jdbc.update("delete from conversion_rates_historic");

    // the latest rates are in both tables
    insertHistoric("EUR", "USD", "1.10", PREVIOUS);
    insertHistoric("EUR", "USD", "1.25", LATEST);
    insertHistoric("USD", "JPY", "100", LATEST);
    insertLatest("EUR", "USD", "1.25", LATEST);
    insertLatest("USD", "JPY", "100", LATEST);
  }

  private void insertLatest(String from, String to, String rate, LocalDate date) {
    jdbc.update("insert into conversion_rates (from_currency, to_currency, rate, rate_date) values (?, ?, ?::numeric, ?)",
      from, to, rate, date);
  }

  private void insertHistoric(String from, String to, String rate, LocalDate date) {
    jdbc.update(
      "insert into conversion_rates_historic (from_currency, to_currency, rate, rate_date) values (?, ?, ?::numeric, ?)",
      from, to, rate, date);
  }

  @Test
  void convertsWithTheLatestRates() throws Exception {
    mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "USD").param("amounts", "10", "0.5"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.from").value("EUR"))
      .andExpect(jsonPath("$.to").value("USD"))
      .andExpect(jsonPath("$.amounts['10.00']").value(12.50))
      .andExpect(jsonPath("$.amounts['0.50']").value(0.62))
      .andExpect(jsonPath("$.conversionRateEffectiveDate").value("2026-03-01"));
  }

  @Test
  void convertsViaUsdAndUsingInverseRates() throws Exception {
    mockMvc.perform(get("/api/cc").param("from", "JPY").param("to", "EUR").param("amounts", "1000"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.amounts['1000.00']").value(8.00));
  }

  @Test
  void latestEndpointReadsOnlyTheLatestTable() throws Exception {
    // rates only in the historic table are not visible to /api/cc
    jdbc.update("delete from conversion_rates");

    mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "USD").param("amounts", "10"))
      .andExpect(status().isNotFound());
  }

  @Test
  void historicConvertsWithTheRatesInForceOnTheRequestedDate() throws Exception {
    mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10")
        .param("conversionRequestDate", "2026-02-15"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.amounts['10.00']").value(11.00))
      .andExpect(jsonPath("$.conversionRateEffectiveDate").value("2026-02-01"));
  }

  @Test
  void historicWithoutDateUsesTheLatestRates() throws Exception {
    mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.amounts['10.00']").value(12.50))
      .andExpect(jsonPath("$.conversionRateEffectiveDate").value("2026-03-01"));
  }

  @Test
  void historicBeforeTheFirstRatesIsNotFound() throws Exception {
    mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10")
        .param("conversionRequestDate", "2020-01-01"))
      .andExpect(status().isNotFound());
  }

  @Test
  void historicInTheFutureIsABadRequest() throws Exception {
    mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "10")
        .param("conversionRequestDate", LocalDate.now().plusDays(1).toString()))
      .andExpect(status().isBadRequest());
  }

  @Test
  void unknownPairIsNotFound() throws Exception {
    mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "CHF").param("amounts", "10"))
      .andExpect(status().isNotFound());
  }

  @Test
  void invalidCurrencyIsABadRequest() throws Exception {
    mockMvc.perform(get("/api/cc").param("from", "XXY").param("to", "USD").param("amounts", "10"))
      .andExpect(status().isBadRequest());
  }
}
