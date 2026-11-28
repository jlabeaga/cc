package com.example.cc.domain.valueobject;

import java.util.Map;

public record CCOutput(
  Currency from,
  Currency to,
  Map<Money, Money> amounts
) {}
