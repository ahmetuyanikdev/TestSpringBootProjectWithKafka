package org.example.testspringbootproject.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.example.testspringbootproject.dto.UserDTO;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumerService {
    private final KafkaTemplate<String, Object> kafkaTemplate;
    ObjectMapper objectMapper;

    public KafkaConsumerService(KafkaTemplate<String, Object> kafkaTemplate1) {
        this.kafkaTemplate = kafkaTemplate1;
        objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_IGNORED_PROPERTIES, false);
    }

    @KafkaListener(topics = "test-topic", groupId = "sample-group")
    public void listen(UserDTO userDTO,
                       Acknowledgment ack,
                       ConsumerRecord<String, String> record) throws JsonProcessingException {
        boolean isSuccess = false;
        if (isSuccess) {
            System.out.println("Message sent successfully");
            ack.acknowledge();
        } else {
            System.out.println("Message sent failed");
            kafkaTemplate.send("test-topic-retry", userDTO);
            ack.acknowledge();
        }
    }

    @KafkaListener(topics = "test-topic-retry", groupId = "sample-group")
    @RetryableTopic(attempts = "3",
            backOff = @BackOff(delay = 5000),
            autoCreateTopics = "true",
            dltTopicSuffix = "-dlt")
    public void listenRetry(UserDTO userDTO,
                            Acknowledgment ack,
                            ConsumerRecord<String, String> record) throws JsonProcessingException {
        boolean isSuccess = false;
        System.out.println("---- Running retry ---- ");
        userDTO.incrementRetryCount();
        if (isSuccess) {
            System.out.println("Message sent successfully");
            ack.acknowledge();
        } else {
            System.out.println("Message sent failed in retry topic");
            throw new RuntimeException("Message sent failed in retry topic");
        }
    }

    @DltHandler
    public void listenDlt(UserDTO userDTO,
                          Acknowledgment ack,
                          ConsumerRecord<String, String> record) throws JsonProcessingException {

        System.out.println("----- DLT message received ----");
        ack.acknowledge();
    }
}
