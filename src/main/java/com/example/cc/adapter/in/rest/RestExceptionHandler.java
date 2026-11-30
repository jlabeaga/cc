package com.example.cc.adapter.in.rest;

import com.example.cc.application.exception.ConversionRatesNotAvailableException;
import com.example.cc.application.exception.CorruptedConversionRatesException;
import com.example.cc.application.exception.InvalidConversionDateException;
import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidConversionRatesException;
import com.example.cc.domain.exception.InvalidConversionRequestException;
import com.example.cc.domain.exception.InvalidCurrencyException;
import com.example.cc.domain.exception.InvalidMoneyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Translates the domain and application exceptions into RFC 9457 problem details.
 * <ul>
 *   <li>400: the request is wrong (invalid currency, amount, date...). Malformed parameters
 *       (e.g. a non numeric amount or a badly formatted date) are handled by the parent class.</li>
 *   <li>404: there are no rates to perform the requested conversion.</li>
 *   <li>500: the stored rates are inconsistent. The details are only logged, never returned.</li>
 * </ul>
 */
@RestControllerAdvice
public class RestExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

  @ExceptionHandler({
    InvalidCurrencyException.class,
    InvalidMoneyException.class,
    InvalidConversionRequestException.class,
    InvalidConversionDateException.class
  })
  public ProblemDetail handleBadRequest(RuntimeException e) {
    return problem(HttpStatus.BAD_REQUEST, "Invalid conversion request", e.getMessage());
  }

  @ExceptionHandler({
    ConversionRatesNotAvailableException.class,
    ConversionRateNotFoundException.class
  })
  public ProblemDetail handleNotFound(RuntimeException e) {
    return problem(HttpStatus.NOT_FOUND, "Conversion rates not found", e.getMessage());
  }

  @ExceptionHandler({
    CorruptedConversionRatesException.class,
    InvalidConversionRatesException.class
  })
  public ProblemDetail handleCorruptedRates(RuntimeException e) {
    log.error("Inconsistent conversion rates", e);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Conversion rates unavailable",
      "The conversion rates are temporarily unavailable");
  }

  private static ProblemDetail problem(HttpStatus status, String title, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    return problem;
  }
}
