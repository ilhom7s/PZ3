package com.iconvert.servicesTest;
import com.iconvert.constants.SchedulerContants;
import com.iconvert.entity.Inbox;
import com.iconvert.entity.OutBox;
import com.iconvert.entity.OutBoxStatus;
import com.iconvert.entity.FileRecord;
import com.iconvert.entity.InboxStatus;
import com.iconvert.entity.Status;
import com.iconvert.repository.FileRecordRepository;
import com.iconvert.repository.InboxRepository;
import com.iconvert.repository.OutBoxRepository;
import com.iconvert.services.scheduler.SchedulerService;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.eq;
@ExtendWith(MockitoExtension.class)
public class SchedulerServiceTest {
    @Mock
    OutBoxRepository outBoxRepository;
    @Mock
    KafkaTemplate<String,String> kafkaTemplate;
    @Mock
    FileRecordRepository fileRecordRepository;
    @Mock
    InboxRepository inboxRepository;
    @Mock
    TransactionTemplate transactionTemplate;
    @InjectMocks
    private SchedulerService schedulerService;



    @BeforeEach
    void setUp(){
        ReflectionTestUtils.setField(schedulerService,"outBoxTopic","topic");
    }
    @Test
    void sendToConvertService(){
        when(outBoxRepository.findByStatusAndRetryCountLessThan(OutBoxStatus.NEW, SchedulerContants.MAX_RETRY_COUNT,SchedulerContants.PAGEABLE)).thenReturn(List.of(new OutBox(Instant.now(), OutBoxStatus.NEW,"key","payLoad")));
        var metadata = new RecordMetadata(new TopicPartition("convert-topic", 0), 0, 0, 0L, 0, 0);
        var sendResult = new SendResult<String, String>(new ProducerRecord<>("convert-topic", "v"), metadata);
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
        when(outBoxRepository.save(any())).thenReturn(new OutBox());
        schedulerService.sendToConverterService();
        verify(outBoxRepository,times(1)).save(any());
    }
    @Test
    void markFailed(){
        when(outBoxRepository.findByStatusNewAndRetryCountGreaterThan(any(),eq(SchedulerContants.MAX_RETRY_COUNT),eq(SchedulerContants.PAGEABLE)))
                .thenReturn(List.of(new OutBox(Instant.now(),OutBoxStatus.NEW,"key","payLoad")));
        doNothing().when(transactionTemplate).executeWithoutResult(any());
        schedulerService.markFailed();
        verify(outBoxRepository,times(1)).findByStatusNewAndRetryCountGreaterThan(any(),eq(SchedulerContants.MAX_RETRY_COUNT),eq(SchedulerContants.PAGEABLE));
    }
    @Test
    void processInbox(){
        Inbox inbox = new Inbox();
        inbox.setMessageId("messageId");
        inbox.setKey("key");
        when(inboxRepository.findByStatusAndRetryCountLessThan(InboxStatus.NEW,5,SchedulerContants.PAGEABLE)).thenReturn(List.of(inbox));
        FileRecord fileRecord = new FileRecord(UUID.randomUUID(),"key",Instant.now(), Status.PROCESSING,"name");
        when(fileRecordRepository.findByFileKey("key"))
                .thenReturn(Optional.of(fileRecord));
        doNothing().when(transactionTemplate).executeWithoutResult(any());
        schedulerService.processInbox();
        verify(fileRecordRepository,times(1)).findByFileKey(any());
    }


}
