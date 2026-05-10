package cz.muni.fi.pa165.banking.currency.listeners;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.currency.integration.dto.CurrencyOperationRequest;
import cz.muni.fi.pa165.banking.currency.integration.dto.CurrencyOperationResponse;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
public class CurrencyOperationMessageListener {

    private static final Logger log = LoggerFactory.getLogger(CurrencyOperationMessageListener.class);
    private static final String OPERATION_GET_EXCHANGE_RATE = "GET_EXCHANGE_RATE";
    private static final String OPERATION_CONVERT_AMOUNT = "CONVERT_AMOUNT";

    private final ExchangeRateService exchangeRateService;
    private final ObjectMapper objectMapper;

    public CurrencyOperationMessageListener(ExchangeRateService exchangeRateService,
                                            ObjectMapper objectMapper) {
        this.exchangeRateService = exchangeRateService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @JmsListener(destination = "${currency.queue.operations}")
    public String onMessage(String messageJson) {
        log.info("Received currency operation message: {}", messageJson);
        try {
            CurrencyOperationRequest request = objectMapper.readValue(messageJson, CurrencyOperationRequest.class);
            CurrencyOperationResponse response = processRequest(request);
            response.setSuccess(true);
            String responseJson = objectMapper.writeValueAsString(response);
            log.info("Sending currency operation response: {}", responseJson);
            return responseJson;
        } catch (ResourceNotFoundException | IllegalArgumentException e) {
            log.warn("Currency operation failed with known error: {}", e.getMessage());
            return serializeError(e.getMessage());
        } catch (Exception e) {
            log.error("Failed to process currency operation message: {}", e.getMessage(), e);
            return serializeError("Internal error processing currency operation");
        }
    }

    private String serializeError(String message) {
        try {
            return objectMapper.writeValueAsString(CurrencyOperationResponse.error(message));
        } catch (Exception e) {
            log.error("Failed to serialize error response: {}", e.getMessage(), e);
            return "{\"success\":false,\"error_message\":\"Internal serialization error\"}";
        }
    }

    private CurrencyOperationResponse processRequest(CurrencyOperationRequest request) {
        if (OPERATION_GET_EXCHANGE_RATE.equals(request.getOperation())) {
            return buildExchangeRateResponse(request);
        }
        if (OPERATION_CONVERT_AMOUNT.equals(request.getOperation())) {
            return buildConvertAmountResponse(request);
        }
        throw new IllegalArgumentException("Unsupported currency operation: " + request.getOperation());
    }

    private CurrencyOperationResponse buildExchangeRateResponse(CurrencyOperationRequest request) {
        ExchangeRate exchangeRate = exchangeRateService.findByFromAndTo(
                request.getFromCurrencyCode(),
                request.getToCurrencyCode());

        CurrencyOperationResponse response = new CurrencyOperationResponse();
        response.setOperation(OPERATION_GET_EXCHANGE_RATE);
        response.setFromCurrencyCode(exchangeRate.getFromCurrencyCode());
        response.setToCurrencyCode(exchangeRate.getToCurrencyCode());
        response.setRate(exchangeRate.getRate());
        return response;
    }

    private CurrencyOperationResponse buildConvertAmountResponse(CurrencyOperationRequest request) {
        CurrencyOperationResponse response = new CurrencyOperationResponse();
        response.setOperation(OPERATION_CONVERT_AMOUNT);
        response.setFromCurrencyCode(request.getFromCurrencyCode());
        response.setToCurrencyCode(request.getToCurrencyCode());
        response.setConvertedAmount(exchangeRateService.convert(
                request.getFromCurrencyCode(),
                request.getToCurrencyCode(),
                request.getAmount()));
        return response;
    }
}
