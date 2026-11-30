package com.example.cc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Connection;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The manual script scripts/sample_rates.sql must run against the Flyway schema and load rates the application can use.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SampleRatesScriptTest {

  @Autowired
  private DataSource dataSource;

  @Autowired
  private JdbcTemplate jdbc;

  @Autowired
  private MockMvc mockMvc;

  @BeforeEach
  void loadScript() throws Exception {
    clean();
    try (Connection connection = dataSource.getConnection()) {
      ScriptUtils.executeSqlScript(connection, new FileSystemResource("scripts/sample_rates.sql"));
    }
  }

  @AfterEach
  void clean() {
    jdbc.update("delete from conversion_rates");
    jdbc.update("delete from conversion_rates_historic");
  }

  private int count(String sql) {
    return jdbc.queryForObject(sql, Integer.class);
  }

  @Test
  void loadsTheLatestRatesOfASingleDate() {
    assertThat(count("select count(*) from conversion_rates")).isEqualTo(291);
    assertThat(count("select count(distinct rate_date) from conversion_rates")).isEqualTo(1);
    assertThat(count("select count(*) from conversion_rates where rate_date = date '2026-12-01'")).isEqualTo(291);
  }

  @Test
  void loadsFourDatesInTheHistoricTableIncludingTheLatestRates() {
    assertThat(count("select count(distinct rate_date) from conversion_rates_historic")).isEqualTo(4);
    assertThat(count("select count(*) from conversion_rates_historic")).isEqualTo(4 * 291);
    assertThat(count("""
      select count(*) from conversion_rates c
      join conversion_rates_historic h using (from_currency, to_currency, rate_date, rate)
      """)).isEqualTo(291);
  }

  @Test
  void canBeRunSeveralTimes() throws Exception {
    try (Connection connection = dataSource.getConnection()) {
      ScriptUtils.executeSqlScript(connection, new FileSystemResource("scripts/sample_rates.sql"));
    }

    assertThat(count("select count(*) from conversion_rates")).isEqualTo(291);
    assertThat(count("select count(*) from conversion_rates_historic")).isEqualTo(4 * 291);
  }

  @Test
  void ratesCanBeUsedToConvertBetweenAnyCurrencies() throws Exception {
    // a main currency pair, a currency routed via USD and the historic endpoint
    mockMvc.perform(get("/api/cc").param("from", "EUR").param("to", "JPY").param("amounts", "100"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.conversionRateEffectiveDate").value("2026-12-01"));
    mockMvc.perform(get("/api/cc").param("from", "ARS").param("to", "EGP").param("amounts", "1000"))
      .andExpect(status().isOk());
    mockMvc.perform(get("/api/cc/historic").param("from", "EUR").param("to", "USD").param("amounts", "100")
        .param("conversionRequestDate", "2026-10-15"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.conversionRateEffectiveDate").value("2026-10-01"));
  }
}
