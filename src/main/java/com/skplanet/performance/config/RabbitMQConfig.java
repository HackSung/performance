package com.skplanet.performance.config;

import com.skplanet.performance.async.service.AsyncSubscriptionService;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // 기존 Performance 큐
    public static final String QUEUE_NAME = "performance.queue";
    public static final String EXCHANGE_NAME = "performance.exchange";
    public static final String ROUTING_KEY = "performance.routing.key";

    @Bean
    public Queue queue() {
        return QueueBuilder.durable(QUEUE_NAME).build();
    }

    @Bean
    public DirectExchange exchange() {
        return new DirectExchange(EXCHANGE_NAME);
    }

    @Bean
    public Binding binding(Queue queue, DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
    }

    // ========================================
    // 구독(가입/해지) 비동기 처리용 큐
    // ========================================

    @Bean
    public Queue subscriptionQueue() {
        return QueueBuilder.durable(AsyncSubscriptionService.SUBSCRIPTION_QUEUE).build();
    }

    @Bean
    public DirectExchange subscriptionExchange() {
        return new DirectExchange(AsyncSubscriptionService.SUBSCRIPTION_EXCHANGE);
    }

    @Bean
    public Binding subscriptionBinding(Queue subscriptionQueue, DirectExchange subscriptionExchange) {
        return BindingBuilder
                .bind(subscriptionQueue)
                .to(subscriptionExchange)
                .with(AsyncSubscriptionService.SUBSCRIPTION_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new SimpleMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(messageConverter);
        return rabbitTemplate;
    }
}
