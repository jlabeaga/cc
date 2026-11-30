package com.example.cc.adapter.in.rest;

import com.example.cc.application.port.in.ConvertCurrencyCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricCommand;
import com.example.cc.application.port.in.ConvertCurrencyHistoricUseCase;
import com.example.cc.application.port.in.ConvertCurrencyUseCase;
import com.example.cc.application.service.CurrencyConverterAppService;
import com.example.cc.application.service.CurrencyConverterHistoricAppService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cc")
public class CurrencyConverterController {

  private final ConvertCurrencyUseCase convertCurrencyUseCase;
  private final ConvertCurrencyHistoricUseCase convertCurrencyHistoricUseCase;
  private final ConvertCurrencyMapper mapper;

  public CurrencyConverterController(
    ConvertCurrencyUseCase convertCurrencyUseCase, ConvertCurrencyHistoricUseCase convertCurrencyHistoricUseCase,
    ConvertCurrencyMapper mapper
    ) {
    this.convertCurrencyUseCase = convertCurrencyUseCase;
    this.convertCurrencyHistoricUseCase = convertCurrencyHistoricUseCase;
    this.mapper = mapper;
  }

  @GetMapping
  public CurrencyConverterResponse convert(@ParameterObject CurrencyConverterRequest request){
    ConvertCurrencyCommand command = mapper.toCommand(request);
    return mapper.toResponse(convertCurrencyUseCase.convert(command));
  }

  @GetMapping("/historic")
  public CurrencyConverterHistoricResponse convert(@ParameterObject CurrencyConverterHistoricRequest request){
    ConvertCurrencyHistoricCommand command = mapper.toCommand(request);
    return mapper.toResponse(convertCurrencyHistoricUseCase.convert(command));
  }

}
