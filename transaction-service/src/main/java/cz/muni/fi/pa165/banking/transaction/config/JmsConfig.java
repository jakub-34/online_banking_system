package cz.muni.fi.pa165.banking.transaction.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.jms.core.JmsTemplate;

import jakarta.jms.ConnectionFactory;

@Configuration
public class JmsConfig {

    @Bean
    @ConditionalOnBean(ConnectionFactory.class)
    public JmsTemplate jmsTemplate(
            @Qualifier("jmsConnectionFactory") ConnectionFactory connectionFactory,
            @Value("${app.jms.request-timeout-ms:5000}") long requestTimeoutMs,
            @Value("${app.jms.delivery-persistent:true}") boolean deliveryPersistent) {
        JmsTemplate jmsTemplate = new JmsTemplate(connectionFactory);
        jmsTemplate.setSessionTransacted(true);
        jmsTemplate.setReceiveTimeout(requestTimeoutMs);
        jmsTemplate.setExplicitQosEnabled(true);
        jmsTemplate.setDeliveryPersistent(deliveryPersistent);
        return jmsTemplate;
    }
}

