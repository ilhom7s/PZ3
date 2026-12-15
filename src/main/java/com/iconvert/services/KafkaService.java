package com.iconvert.services;


import com.iconvert.repository.InboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaService {
    private final InboxRepository inboxRepository;
    @KafkaListener(topics = "${app.kafka.topics.convert-success-topic}",groupId = "${spring.kafka.consumer-group-id}")
    public void receivedConvertedFiles(ConsumerRecord<String,String> consumerRecord ){
        String messageId = String.format("%s - %s - %s",consumerRecord.topic(),consumerRecord.partition(),consumerRecord.offset());
        if(inboxRepository.insertWithoutConflict(messageId, consumerRecord.value(), consumerRecord.value()) == 0){
            return;
        }
    }
}
