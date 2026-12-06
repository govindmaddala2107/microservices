package com.gomad.kafkaconsumer.services;

import com.gomad.kafkaconsumer.models.RiderLocation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.function.Consumer;

@Configuration
@Slf4j
public class KafkaRiderConsumerStream {

    @Bean
    public Consumer<RiderLocation> riderLocationConsumer(){
        return location -> log.info("RiderLocation: {}", location.toString());
    }

    @Bean
    public Consumer<String> riderStatusConsumer(){
        return status -> log.info("Status- {}", status);
    }
}
