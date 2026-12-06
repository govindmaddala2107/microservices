package com.gomad.kafkaproducer.controller;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController 
@RequestMapping("/api/producer")
public class KafkaProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaProducer(KafkaTemplate<String, String> kafkaTemplate){
        this.kafkaTemplate = kafkaTemplate;
    }

    @PostMapping("/send")
    public String sendMessage(@RequestParam String message){
        kafkaTemplate.send("new-topic", message);
        return String.format("Message sent is %s", message);

    }

    @GetMapping("/send-2")
    public String sendMessage2(@RequestParam String message){
        kafkaTemplate.send("new-topic-2", message);
        return String.format("Message sent is %s", message);
    }

    @Value("${spring.kafka.producer.bootstrap-servers}")
    private String bootstrapServers;

    public boolean createNewTopic(
            String topic,
            int partitionCount,
            int replicationCount) {

        Map<String, Object> config = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        try (AdminClient adminClient = AdminClient.create(config)) {

            NewTopic newTopic = new NewTopic(
                    topic,
                    partitionCount,
                    (short) replicationCount
            );

            adminClient.createTopics(
                    java.util.Collections.singleton(newTopic)
            ).all().get();

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


    @GetMapping("/create-topic")
    public String createTopic(@RequestParam String topic,@RequestParam int partitionCount,@RequestParam int replicationCount){
        boolean status = createNewTopic(topic, partitionCount, replicationCount);
        return status ? "Created topic" : "Error in topic creation";
    }

}
