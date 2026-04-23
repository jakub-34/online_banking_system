package cz.muni.fi.pa165.banking.currency.listeners;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.integration.dto.CurrencyOperationRequest;
import cz.muni.fi.pa165.banking.currency.integration.dto.CurrencyOperationResponse;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
public class CurrencyOperationMessageListener {

    private static final Logger log = LoggerFactory.getLogger(CurrencyOperationMessageListener.class);
    private static final String OPERATION_GET_EXCHANGE_RATE = "GET_EXCHANGE_RATE";
    private static final String OPERATION_CONVERT_AMOUNT = "CONVERT_AMOUNT";

    private final ExchangeRateService exchangeRateService;
    private final JmsTemplate jmsTemplate;
    private final ObjectMapper objectMapper;
    private final String responseQueue;

    public CurrencyOperationMessageListener(ExchangeRateService exchangeRateService,
                                            JmsTemplate jmsTemplate,
                                            ObjectMapper objectMapper,
                                            @Value("${currency.queue.responses}") String responseQueue) {
        this.exchangeRateService = exchangeRateService;
        this.jmsTemplate = jmsTemplate;
        this.objectMapper = objectMapper;
        this.responseQueue = responseQueue;
    }

    @Transactional
    @JmsListener(destination = "${currency.queue.operations}")
    public void onMessage(String messageJson) {
        log.info("Received currency operation message: {}", messageJson);
        try {
            CurrencyOperationRequest request = objectMapper.readValue(messageJson, CurrencyOperationRequest.class);
            CurrencyOperationResponse response = processRequest(request);
            String responseJson = objectMapper.writeValueAsString(response);
            jmsTemplate.convertAndSend(responseQueue, responseJson);
            log.info("Sent currency operation response to queue '{}': {}", responseQueue, responseJson);
        } catch (Exception e) {
            log.error("Failed to process currency operation message: {}", e.getMessage(), e);
            throw new RuntimeException("Error processing currency JMS message, triggering rollback", e);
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
