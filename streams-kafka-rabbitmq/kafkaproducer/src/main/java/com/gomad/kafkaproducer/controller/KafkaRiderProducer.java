package com.gomad.kafkaproducer.controller;

import com.gomad.kafkaproducer.models.RiderLocation;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rider/producer")
@RequiredArgsConstructor
public class KafkaRiderProducer {

    private final KafkaTemplate<String, RiderLocation> kafkaTemplate;

    @PostMapping("/send")
    public String sendMessage(@RequestBody RiderLocation location){
        kafkaTemplate.send("riders", location);
        return String.format("Message sent is %s", location.getRiderId());
    }
}
