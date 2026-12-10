package com.iconvert.services.scheduler;

import com.iconvert.constants.ConstantValues;
import com.iconvert.entity.OutBox;
import com.iconvert.entity.Inbox;
import com.iconvert.entity.FileRecord;
import com.iconvert.entity.OutBoxStatus;
import com.iconvert.entity.Status;
import com.iconvert.exceptions.NotFoundException;
import com.iconvert.repository.FileRecordRepository;
import com.iconvert.repository.InboxRepository;
import com.iconvert.repository.OutBoxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
@Slf4j
public class SchedulerService {
    private final OutBoxRepository outBoxRepository;
    private final KafkaTemplate<String,String> kafkaTemplate;
    private final FileRecordRepository fileRecordRepository;
    private final InboxRepository inboxRepository;
    @Value("${app.kafka.topics.convert-request-topic}")
    private String outBoxTopic;

    @Scheduled(fixedDelayString = "")
    @SchedulerLock(name = "sendToConverterService",lockAtLeastFor = "PT30S",lockAtMostFor = "PT1S")
    public void sendToConverterService(){
        List<OutBox> listOfOutbox = outBoxRepository.findByStatusAndRetryCountLessThan(OutBoxStatus.NEW,ConstantValues.MAX_RETRY_COUNT,ConstantValues.PAGEABLE);
        for(OutBox outbox: listOfOutbox){
            try{
                kafkaTemplate.send(outBoxTopic,outbox.getKey(),outbox.getPayLoad()).get(5, TimeUnit.SECONDS);
                outbox.setStatus(OutBoxStatus.SENT);
                outbox.setSentAt(Instant.now());
                outBoxRepository.save(outbox);
            }catch (InterruptedException e){
                Thread.currentThread().interrupt();
                markRetry(outbox);
                return;
            }catch (ExecutionException | TimeoutException e){
                markRetry(outbox);
                log.error("Не удалось отправить события пользователя");
            }
        }
    }

    @Scheduled
    @Transactional
    public void markFailed(){
        List<OutBox> outBoxes = outBoxRepository.findByStatusNewAndRetryCountGreaterThan(OutBoxStatus.NEW,ConstantValues.MAX_RETRY_COUNT,ConstantValues.PAGEABLE);
        for(OutBox outBox : outBoxes){
            outBox.setStatus(OutBoxStatus.FAILED);
            FileRecord fileRecord = fileRecordRepository.findByFileKey(outBox.getKey()).orElseThrow();
            fileRecord.setStatus(Status.FAILED);
        }
    }

    @Transactional
    private void markRetry(OutBox outBox){
        outBox.setRetryCount(outBox.getRetryCount()+1);
        outBox.setLastRetryAttempt(Instant.now());
    }

    @Scheduled
    public void markFileRecord(){
        List<OutBox> outBoxList = outBoxRepository.findByStatusIsSent(OutBoxStatus.SENT,ConstantValues.PAGEABLE);
        for(OutBox outBox : outBoxList){
            FileRecord fileRecord = new FileRecord();
            fileRecord.setOriginalName(outBox.getPayLoad());
            fileRecord.setCreatedAt(Instant.now());
            fileRecord.setUserId(outBox.getUserId());
            fileRecord.setStatus(Status.PROCESSING);
            try{
                fileRecordRepository.save(fileRecord);
            }catch (DataIntegrityViolationException e){
                log.error("Не удалось сохранить сообщения",e);
            }
        }
    }

    @Scheduled
    public void proceesInbox(){
        List<Inbox> inboxList = inboxRepository.findByProceedFalseAndRetryCountLessThan(ConstantValues.MAX_RETRY_COUNT,ConstantValues.PAGEABLE);
        for(Inbox inbox: inboxList){
            try {
                String key = inbox.getKey();
                FileRecord fileRecord = fileRecordRepository.findByFileKey(key).orElseThrow(() -> new NotFoundException(""));
                fileRecord.setConvertedPath(inbox.getPayLoad());
                fileRecord.setUpdatedAt(Instant.now());
                fileRecordRepository.save(fileRecord);
                inbox.setProceedAt(Instant.now());
                inbox.setProceed(true);
                inboxRepository.save(inbox);
            }catch (NotFoundException | DataIntegrityViolationException e){
                log.error("Не удалось найти запись {} в FileRecord и обработать. Выброшено NotFoundException");
            }
        }
    }
}
