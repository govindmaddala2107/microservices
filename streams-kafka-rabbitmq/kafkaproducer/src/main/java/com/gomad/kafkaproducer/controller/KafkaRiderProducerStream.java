package com.gomad.kafkaproducer.controller;

import com.gomad.kafkaproducer.models.RiderLocation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;

import java.util.Random;
import java.util.function.Supplier;

@Component
@Slf4j
public class KafkaRiderProducerStream {

    @Bean
    public Supplier<RiderLocation> sendRiderLocation(){
        Random random = new Random();
        return () -> {
            double latitude = -90 + (180 * random.nextDouble());
            double longitude = -180 + (360 * random.nextDouble());
            String riderId = "rider-" + random.nextInt(50);

            RiderLocation location = new RiderLocation(riderId, latitude, longitude);
            log.info("Sending location for {}", location.getRiderId());
            return location;
        };
    }

    @Bean
    public Supplier<Message<String>> sendRiderStatus(){
        Random random = new Random();
        return () -> {
            String riderId = "rider-" + random.nextInt(50);
            String status = random.nextBoolean() ? "ride started": "ride completed";

            log.info("Status for {} is {}", riderId, status);
            return MessageBuilder.withPayload(riderId + ":" + status)
                    .setHeader(KafkaHeaders.KEY, riderId.getBytes())
                    .setHeader(MessageHeaders.CONTENT_TYPE, MimeTypeUtils.TEXT_PLAIN)
                    .build();
        };
    }
}
