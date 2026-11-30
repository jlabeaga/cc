package com.example.cc.adapter.in.rest;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

public record CurrencyConverterRequest(
  @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String from,
  @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String to,
  @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<BigDecimal> amounts
) { }
