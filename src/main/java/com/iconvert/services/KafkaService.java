package com.iconvert.services;


import com.iconvert.entity.Inbox;
import com.iconvert.repository.InboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.dao.DataIntegrityViolationException;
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
        if(inboxRepository.existsByMessageId(messageId))return;
        Inbox inbox = new Inbox();
        inbox.setMessageId(messageId);
        inbox.setPayLoad(consumerRecord.value());
        inbox.setKey(consumerRecord.key());
        try{
            inboxRepository.save(inbox);
        }catch (DataIntegrityViolationException e){
            log.error("Сообщения уже есть в inbox");
        }

    }
}
