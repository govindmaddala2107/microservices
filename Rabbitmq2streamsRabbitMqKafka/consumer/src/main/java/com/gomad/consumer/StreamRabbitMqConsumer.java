package com.gomad.consumer;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.function.Consumer;

@Service
public class StreamRabbitMqConsumer {

//    @RabbitListener(queues = "${rabbitmq.queue.name}")
//    public void handleProducerEvent(Map<String, Object> event){
//        System.out.println("Producer queue message is " + event);
//    }

    @Bean
    public Consumer<Map<String, Object>> handleProducerEvent(){
        return event -> {
            System.out.println("Producer stream queue message from consumer is " + event);
        };
    }
}
