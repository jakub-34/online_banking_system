package cz.muni.fi.pa165.banking.currency.listeners;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.integration.dto.CurrencyOperationRequest;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrencyOperationMessageListenerTest {

    @Mock
    private ExchangeRateService exchangeRateService;

    @Mock
    private JmsTemplate jmsTemplate;

    private ObjectMapper objectMapper;
    private CurrencyOperationMessageListener listener;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        listener = new CurrencyOperationMessageListener(
                exchangeRateService,
                jmsTemplate,
                objectMapper,
                "currency.responses.queue");
    }

    @Test
    void getExchangeRateRequest_sendsRateResponse() throws Exception {
        CurrencyOperationRequest request = new CurrencyOperationRequest();
        request.setOperation("GET_EXCHANGE_RATE");
        request.setFromCurrencyCode("CZK");
        request.setToCurrencyCode("EUR");

        ExchangeRate exchangeRate = new ExchangeRate();
        exchangeRate.setFromCurrencyCode("CZK");
        exchangeRate.setToCurrencyCode("EUR");
        exchangeRate.setRate(new BigDecimal("0.04"));

        when(exchangeRateService.findByFromAndTo("CZK", "EUR")).thenReturn(exchangeRate);

        listener.onMessage(objectMapper.writeValueAsString(request));

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(jmsTemplate).convertAndSend(eq("currency.responses.queue"), payloadCaptor.capture());

        String response = payloadCaptor.getValue();
        assertThat(response).contains("\"operation\":\"GET_EXCHANGE_RATE\"");
        assertThat(response).contains("\"fromCurrencyCode\":\"CZK\"");
        assertThat(response).contains("\"toCurrencyCode\":\"EUR\"");
        assertThat(response).contains("\"rate\":0.04");
    }

    @Test
    void convertAmountRequest_sendsConvertedAmountResponse() throws Exception {
        CurrencyOperationRequest request = new CurrencyOperationRequest();
        request.setOperation("CONVERT_AMOUNT");
        request.setFromCurrencyCode("CZK");
        request.setToCurrencyCode("EUR");
        request.setAmount(new BigDecimal("1000.00"));

        when(exchangeRateService.convert("CZK", "EUR", new BigDecimal("1000.00")))
                .thenReturn(new BigDecimal("40.00"));

        listener.onMessage(objectMapper.writeValueAsString(request));

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(jmsTemplate).convertAndSend(eq("currency.responses.queue"), payloadCaptor.capture());

        String response = payloadCaptor.getValue();
        assertThat(response).contains("\"operation\":\"CONVERT_AMOUNT\"");
        assertThat(response).contains("\"convertedAmount\":40.00");
    }

    @Test
    void unsupportedOperation_throwsAndDoesNotSendResponse() throws Exception {
        CurrencyOperationRequest request = new CurrencyOperationRequest();
        request.setOperation("UNKNOWN");
        request.setFromCurrencyCode("CZK");
        request.setToCurrencyCode("EUR");

        assertThatThrownBy(() -> listener.onMessage(objectMapper.writeValueAsString(request)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Error processing currency JMS message");

        verify(jmsTemplate, never()).convertAndSend(eq("currency.responses.queue"), org.mockito.ArgumentMatchers.anyString());
    }
}
