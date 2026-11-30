package com.example.cc.adapter.in.rest;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

public record CurrencyConverterHistoricRequest(
  @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String from,
  @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String to,
  @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<BigDecimal> amounts,
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate conversionRequestDate
) { }
