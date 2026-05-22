package com.spendsmart.summary.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit   //enables RabbitMQ listener support
public class RabbitMQConfig {

    //Entry point for messages
    public static final String EXPENSE_ACTIVITY_EXCHANGE = "analytics.exchange";
    //Stores messages until consumed
    public static final String EXPENSE_ACTIVITY_QUEUE = "analytics.activity.queue";
    //decide which queue should receive the message
    public static final String EXPENSE_ACTIVITY_ROUTING_KEY = "analytics.expense.created";

    //create an exchange
    @Bean
    public TopicExchange expenseActivityExchange() {
        return new TopicExchange(EXPENSE_ACTIVITY_EXCHANGE);
    }

    //create a durable queue
    @Bean
    public Queue expenseActivityQueue() {
        return new Queue(EXPENSE_ACTIVITY_QUEUE, true);
    }

    //create a binding between queue and exchange based on routing key
    @Bean
    public Binding expenseActivityBinding(Queue expenseActivityQueue, TopicExchange expenseActivityExchange) {
        return BindingBuilder.bind(expenseActivityQueue)
                .to(expenseActivityExchange)
                .with(EXPENSE_ACTIVITY_ROUTING_KEY);
    }

    //Used to convert messages(java objects) to JSON format
    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    //Used to send messages to RabbitMQ server
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jackson2JsonMessageConverter());
        return rabbitTemplate;
    }

    //create a listener container ; used to consume messages from queues
    //connects listener to RabbitMQ server
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jackson2JsonMessageConverter());
        return factory;
    }
}
