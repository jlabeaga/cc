package com.example.cc.domain.valueobject;

import java.util.List;

public record CCInput(
  Currency from,
  Currency to,
  List<Money> amounts
) {}
