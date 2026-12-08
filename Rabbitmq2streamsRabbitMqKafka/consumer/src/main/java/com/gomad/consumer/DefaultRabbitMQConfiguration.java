//package com.gomad.consumer;
//
//// Import RabbitMQ core classes such as Queue, Exchange, Binding,
//// QueueBuilder, ExchangeBuilder and BindingBuilder.
//import org.springframework.amqp.core.*;
//
//// Provides the connection between Spring Boot and RabbitMQ.
//import org.springframework.amqp.rabbit.connection.ConnectionFactory;
//
//// Used to declare RabbitMQ queues, exchanges and bindings automatically.
//import org.springframework.amqp.rabbit.core.RabbitAdmin;
//
//// Used to send messages from the Spring Boot application to RabbitMQ.
//import org.springframework.amqp.rabbit.core.RabbitTemplate;
//
//// Converts Java objects into JSON messages and vice versa.
//import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
//import org.springframework.amqp.support.converter.MessageConverter;
//
//// Injects values from application.properties or application.yml.
//import org.springframework.beans.factory.annotation.Value;
//
//// Marks this class as a Spring configuration class.
//// Spring scans this class and registers its @Bean methods in the application context.
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//@Configuration
//public class DefaultRabbitMQConfiguration {
//
//    // Reads the queue name from application.properties / application.yml.
//    // Example: rabbitmq.queue.name=consumer-queue
//    @Value("${rabbitmq.queue.name}")
//    private String queueName;
//
//    // Reads the exchange name from application.properties / application.yml.
//    // Example: rabbitmq.exchange.name=consumer-exchange
//    @Value("${rabbitmq.exchange.name}")
//    private String exchangeName;
//
//    // Reads the routing key used to route messages from exchange to queue.
//    // Example: rabbitmq.routing.name=consumer.routing.key
//    @Value("${rabbitmq.routing.key}")
//    private String routingKey;
//
//
//    // Creates and registers a RabbitMQ queue as a Spring Bean.
//    @Bean
//    public Queue queue() {
//
//        return QueueBuilder
//                // Creates a durable queue.
//                // Durable queues survive RabbitMQ broker restarts.
//                .durable(queueName)
//
//                // Builds and returns the Queue definition.
//                .build();
//    }
//
//
//    // Creates and registers a Topic Exchange as a Spring Bean.
//    @Bean
//    public TopicExchange exchange() {
//
//        return ExchangeBuilder
//
//                // Creates a topic exchange with the configured name.
//                // Topic exchanges route messages using routing key patterns.
//                // Example patterns: order.*, order.#, user.created
//                .topicExchange(exchangeName)
//
//                // Makes the exchange durable.
//                // The exchange survives RabbitMQ broker restarts.
//                .durable(true)
//
//                // Builds and returns the TopicExchange definition.
//                .build();
//    }
//
//
//    // Connects the queue to the exchange using the configured routing key.
//    @Bean
//    public Binding binding() {
//
//        return BindingBuilder
//
//                // Specifies the queue that should receive messages.
//                .bind(queue())
//
//                // Specifies the exchange to which the queue is connected.
//                .to(exchange())
//
//                // Defines the routing key used for message routing.
//                // The routing key must match for the message to reach this queue.
//                .with(routingKey);
//    }
//
//
//    // Creates RabbitAdmin to manage RabbitMQ resources programmatically.
//    // It can declare queues, exchanges and bindings on the RabbitMQ broker.
//    @Bean
//    public AmqpAdmin amqpAdmin(ConnectionFactory connectionFactory) {
//
//        // Creates RabbitAdmin using the application's RabbitMQ connection.
//        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
//
//        // Enables automatic declaration of RabbitMQ resources
//        // when the application starts and a connection is established.
//        admin.setAutoStartup(true);
//
//        // Returns RabbitAdmin as an AmqpAdmin Spring Bean.
//        return admin;
//    }
//
//
//    // Creates a JSON message converter.
//    // It converts Java objects into JSON before sending them to RabbitMQ.
//    // It also converts incoming JSON messages back into Java objects
//    // when the receiving listener is configured with compatible types.
//    @Bean
//    public MessageConverter messageConverter() {
//
//        return new JacksonJsonMessageConverter();
//    }
//
//
//    // Creates and configures RabbitTemplate.
//    // RabbitTemplate is the main Spring AMQP component used
//    // to publish/send messages to RabbitMQ.
//    @Bean
//    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
//
//        // Creates RabbitTemplate using the RabbitMQ connection factory.
//        RabbitTemplate template = new RabbitTemplate(connectionFactory);
//
//        // Configures JSON conversion for messages sent and received
//        // through this RabbitTemplate.
//        template.setMessageConverter(messageConverter());
//
//        // Sets the default exchange for message publishing.
//        // Messages sent without explicitly specifying an exchange
//        // will use this configured exchange.
//        template.setExchange(exchangeName);
//
//        // Returns the configured RabbitTemplate Spring Bean.
//        return template;
//    }
//
//}
//
