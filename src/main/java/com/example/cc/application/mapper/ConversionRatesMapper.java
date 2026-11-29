package com.example.cc.application.mapper;

import com.example.cc.application.exception.ConversionRatesNotAvailableException;
import com.example.cc.application.exception.CorruptedConversionRatesException;
import com.example.cc.application.model.ConversionRate;
import com.example.cc.application.model.DatedConversionRates;
import com.example.cc.domain.valueobject.ConversionRates;
import com.example.cc.domain.valueobject.CurrencyPair;
import com.example.cc.domain.valueobject.Factor;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConversionRatesMapper {

  /**
   * Builds the domain {@link ConversionRates} from the rates returned by a repository,
   * checking that they form a consistent set: every rate is complete, all of them belong
   * to the same date and no (from, to) pair appears twice.
   *
   * @throws ConversionRatesNotAvailableException if the list is null or empty
   * @throws CorruptedConversionRatesException    if the rates are not a consistent set
   */
  public DatedConversionRates toDatedConversionRates(List<ConversionRate> rates) {
    if (rates == null || rates.isEmpty()) {
      throw new ConversionRatesNotAvailableException("No conversion rates available");
    }

    LocalDate rateDate = null;
    Map<CurrencyPair, Factor> ratesMap = new HashMap<>();
    for (ConversionRate rate : rates) {
      checkComplete(rate);
      if (rateDate == null) {
        rateDate = rate.rateDate();
      } else if (!rateDate.equals(rate.rateDate())) {
        throw new CorruptedConversionRatesException(
          "Conversion rates of different dates found: " + rateDate + " and " + rate.rateDate());
      }
      CurrencyPair pair = new CurrencyPair(rate.from(), rate.to());
      if (ratesMap.put(pair, rate.rate()) != null) {
        throw new CorruptedConversionRatesException(
          "Duplicated conversion rate from " + rate.from().code() + " to " + rate.to().code()
            + " on " + rate.rateDate());
      }
    }
    return new DatedConversionRates(rateDate, new ConversionRates(ratesMap));
  }

  private static void checkComplete(ConversionRate rate) {
    if (rate == null) {
      throw new CorruptedConversionRatesException("Conversion rates must not contain null elements");
    }
    if (rate.from() == null || rate.to() == null || rate.rate() == null || rate.rateDate() == null) {
      throw new CorruptedConversionRatesException("Incomplete conversion rate: " + rate);
    }
  }

}
