package com.iconvert.servicesTest;
import com.github.f4b6a3.uuid.UuidCreator;
import com.iconvert.repository.InboxRepository;
import com.iconvert.services.KafkaService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
public class KafkaServiceTest {
    @Mock
    InboxRepository inboxRepository;
    @InjectMocks
    private KafkaService kafkaService;

    @Test
    void receiveEventTest(){
        var consumerRecord = new ConsumerRecord<>("convert-success",0,42L,"key",String.valueOf(UuidCreator.getTimeOrderedEpoch()));
        when(inboxRepository.insertWithoutConflict(any(),any(),any())).thenReturn(1);
        kafkaService.receivedConvertedFiles(consumerRecord);
        verify(inboxRepository,times(1)).insertWithoutConflict(any(),any(),any());
    }
}
