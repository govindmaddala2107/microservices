//package com.gomad.producer;
//
//import lombok.RequiredArgsConstructor;
//import org.springframework.amqp.rabbit.core.RabbitTemplate;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RestController;
//
//import java.util.Map;
//
//@RestController
//@RequiredArgsConstructor
//@RequestMapping("/api/rabbitmq")
//public class DefaultRabbitMqProducer {
//
//    @Value("${server.port}")
//    private String port;
//
//    private final String instanceId = java.util.UUID.randomUUID().toString();
//
//    private final RabbitTemplate rabbitTemplate;
//
//    @Value("${rabbitmq.exchange.name}")
//    private String exchangeName;
//
//    @Value("${rabbitmq.routing.key}")
//    private String routingKey;
//
//    @GetMapping("/default")
//    public String getInstanceInfo(){
//        System.out.printf("Request received at instance running on port: %s\n", port);
//        rabbitTemplate.convertAndSend(exchangeName, routingKey, Map.of("id", instanceId, "status", "true"));
//        return String.format("Instance served by PORT: %s. Instance ID: %s", port, instanceId);
//    }
//}
