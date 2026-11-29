package com.example.cc.application.port.in;

import com.example.cc.domain.valueobject.Currency;
import com.example.cc.domain.valueobject.Money;

import java.util.List;

public record ConvertCurrencyCommand(
  Currency from,
  Currency to,
  List<Money> amounts
) { }
