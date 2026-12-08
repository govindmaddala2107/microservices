//package com.gomad.consumer;
//
//import org.springframework.amqp.rabbit.annotation.RabbitListener;
//import org.springframework.stereotype.Service;
//
//import java.util.Map;
//
//@Service
//public class DefaultRabbitMqConsumer {
//
//    @RabbitListener(queues = "${rabbitmq.queue.name}")
//    public void handleProducerEvent(Map<String, Object> event){
//        System.out.println("Producer queue message is " + event);
//    }
//}
