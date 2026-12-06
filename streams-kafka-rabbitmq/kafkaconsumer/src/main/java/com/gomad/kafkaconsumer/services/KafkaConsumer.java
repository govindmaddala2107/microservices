package com.gomad.kafkaconsumer.services;

import com.gomad.kafkaconsumer.models.RiderLocation;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component 
public class KafkaConsumer {

    @KafkaListener(topics = "new-topic", groupId = "my-group")
    public void listen(String message){
        System.out.println("Message from topic is " + message);
    }

    @KafkaListener(topics = "riders", groupId = "my-group")
    public void listen2(RiderLocation location){
        System.out.println("Rider message is " + location.toString());
    }

}
