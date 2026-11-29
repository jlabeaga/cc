package com.example.cc.application.port.out;

import com.example.cc.application.model.ConversionRate;

import java.util.List;

public interface ConversionRatesRepository {

  /**
   * @return all the rates of the most recent date with stored rates; all of them share the same date
   */
  List<ConversionRate> findRates();
}
