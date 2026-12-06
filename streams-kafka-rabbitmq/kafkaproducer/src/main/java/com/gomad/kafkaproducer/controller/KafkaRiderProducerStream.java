package com.gomad.kafkaproducer.controller;

import com.gomad.kafkaproducer.models.RiderLocation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
@Slf4j
public class KafkaRiderProducerStream {

    @Bean
    public Supplier<RiderLocation> sendRiderLocation(){
        return () -> {
            RiderLocation location = new RiderLocation("rider123", 34.56, 145.67);
            log.info("Sending location for {}", location.getRiderId());
            return location;
        };
    }
}
