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

    @Scheduled(fixedDelayString = "${app.scheduler.rate-seconds}",timeUnit = TimeUnit.SECONDS)
    @SchedulerLock(name = "sendToConverterService",lockAtLeastFor = "PT30S",lockAtMostFor = "PT1S")
    public void sendToConverterService(){
        List<OutBox> listOfOutbox = outBoxRepository.findByStatusAndRetryCountLessThan(OutBoxStatus.NEW,ConstantValues.MAX_RETRY_COUNT,ConstantValues.PAGEABLE);
        for(OutBox outbox: listOfOutbox){
            try{
                kafkaTemplate.send(outBoxTopic,outbox.getKey(),outbox.getPayLoad()).get(ConstantValues.KAFKA_TIME_OUT_SECONDS, TimeUnit.SECONDS);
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

    @Scheduled(fixedDelayString = "${app.scheduler.rate-seconds-mark-failed}")
    @Transactional
    @SchedulerLock(name = "markFailedOutbox", lockAtLeastFor = "PT5S",lockAtMostFor = "PT10S")
    public void markFailed(){
        List<OutBox> outBoxes = outBoxRepository.findByStatusNewAndRetryCountGreaterThan(OutBoxStatus.NEW,ConstantValues.MAX_RETRY_COUNT,ConstantValues.PAGEABLE);
        for(OutBox outBox : outBoxes){
            outBox.setStatus(OutBoxStatus.FAILED);
            FileRecord fileRecord = fileRecordRepository.findByFileKey(outBox.getKey()).orElseThrow();
            fileRecord.setStatus(Status.FAILED);
        }
    }


    private void markRetry(OutBox outBox){
        outBox.setRetryCount(outBox.getRetryCount()+1);
        outBox.setLastRetryAttempt(Instant.now());
        outBoxRepository.save(outBox);
    }



    @Scheduled(fixedDelayString = "${app.scheduler.rate-seconds-procees-inbox}")
    @SchedulerLock(name = "processInbox",lockAtLeastFor = "PT10S",lockAtMostFor = "PT20S")
    public void proceesInbox(){
        List<Inbox> inboxList = inboxRepository.findByProceedFalseAndRetryCountLessThan(ConstantValues.MAX_RETRY_COUNT,ConstantValues.PAGEABLE);
        for(Inbox inbox: inboxList){
            try {
                String key = inbox.getKey();
                FileRecord fileRecord = fileRecordRepository.findByFileKey(key).orElseThrow(
                        () -> new NotFoundException(String.format("Не удалось найти запись с ключом %s",key)));
                fileRecord.setConvertedPath(inbox.getPayLoad());
                fileRecord.setUpdatedAt(Instant.now());
                fileRecordRepository.save(fileRecord);
                inbox.setProceedAt(Instant.now());
                inbox.setProceed(true);
                inboxRepository.save(inbox);
            } catch (NotFoundException e) {
            log.warn("FileRecord с fileKey={} не найден, сообщение Inbox id={} не обработано",
                    inbox.getKey(), inbox.getId());
            } catch (DataIntegrityViolationException e) {
            log.error("Ошибка целостности данных при обработке Inbox id={}, fileKey={}",
                    inbox.getId(), inbox.getKey(), e);
            }
        }
    }
}
