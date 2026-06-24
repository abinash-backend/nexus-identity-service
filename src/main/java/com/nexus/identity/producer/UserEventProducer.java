package com.nexus.identity.producer;

import com.nexus.identity.common.KafkaTopics;
import com.nexus.identity.event.UserLoggedInEvent;
import com.nexus.identity.event.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishUserRegisteredEvent(
            UserRegisteredEvent event
    ) {

        kafkaTemplate.send(
                KafkaTopics.USER_EVENTS,
                event.userId(),
                event
        );

        log.info(
                "Published UserRegisteredEvent for userId={}",
                event.userId()
        );
    }

    public void publishUserLoggedInEvent(
            UserLoggedInEvent event
    ) {

        kafkaTemplate.send(
                KafkaTopics.USER_EVENTS,
                event.userId(),
                event
        );

        log.info(
                "Published UserLoggedInEvent for userId={}",
                event.userId()
        );
    }
}