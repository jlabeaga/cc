package com.example.cc.application.exception;

/**
 * There are no conversion rates to perform the conversion with
 * (e.g. the requested date is earlier than the first stored rates).
 */
public class ConversionRatesNotAvailableException extends RuntimeException {

    public ConversionRatesNotAvailableException(String message) {
        super(message);
    }
}
