package com.example.cc.application.exception;

/**
 * The conversion rates returned by a repository are inconsistent
 * (mixed dates, duplicated pairs, missing fields...). It points to a data or adapter bug,
 * not to a wrong request.
 */
public class CorruptedConversionRatesException extends RuntimeException {

    public CorruptedConversionRatesException(String message) {
        super(message);
    }
}
