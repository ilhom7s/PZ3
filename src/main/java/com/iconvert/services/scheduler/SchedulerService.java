package com.iconvert.services.scheduler;
import com.iconvert.constants.SchedulerContants;
import com.iconvert.entity.FileRecord;
import com.iconvert.entity.Inbox;
import com.iconvert.entity.OutBox;
import com.iconvert.entity.InboxStatus;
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
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;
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
    private final TransactionTemplate transactionTemplate;
    @Value("${app.kafka.topics.convert-request-topic}")
    private String outBoxTopic;

    @Scheduled(fixedDelayString = "${app.scheduler.rate-seconds}",timeUnit = TimeUnit.SECONDS)
    @SchedulerLock(name = "sendToConverterService",lockAtLeastFor = "PT30S",lockAtMostFor = "PT1S")
    public void sendToConverterService(){
        List<OutBox> listOfOutbox = outBoxRepository.findByStatusAndRetryCountLessThan(OutBoxStatus.NEW,SchedulerContants.MAX_RETRY_COUNT,SchedulerContants.PAGEABLE);
        for(OutBox outbox: listOfOutbox){
            try{
                kafkaTemplate.send(outBoxTopic,outbox.getKey(),outbox.getPayLoad()).get(SchedulerContants.KAFKA_TIME_OUT_SECONDS, TimeUnit.SECONDS);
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
    private void markRetry(OutBox outBox){
        outBox.setStatus(OutBoxStatus.NEW);
        outBox.setSentAt(null);
        outBox.setRetryCount(outBox.getRetryCount()+1);
        outBox.setLastRetryAttempt(Instant.now());
        outBoxRepository.save(outBox);
    }

    @Scheduled(fixedDelayString = "${app.scheduler.rate-seconds-mark-failed}")
    @SchedulerLock(name = "markFailedOutbox", lockAtLeastFor = "PT5S", lockAtMostFor = "PT10S")
    public void markFailed() {
        List<OutBox> outBoxes = outBoxRepository.findByStatusNewAndRetryCountGreaterThan(
                OutBoxStatus.NEW, SchedulerContants.MAX_RETRY_COUNT, SchedulerContants.PAGEABLE);
        for (OutBox outBox : outBoxes) {
            try {
                transactionTemplate.executeWithoutResult(status -> markOneFailed(outBox));
            } catch (TransientDataAccessException e) {
                log.warn("Временная ошибка БД, OutBox id={} будет повторён в следующем запуске",
                        outBox.getId(), e);
            } catch (DataAccessException e) {
                log.error("Ошибка БД при пометке FAILED OutBox id={}, fileKey={}",
                        outBox.getId(), outBox.getKey(), e);
            } catch (TransactionException e) {
                log.error("Ошибка транзакции при пометке FAILED OutBox id={}", outBox.getId(), e);
            } catch (Exception e) {
                log.error("Неожиданная ошибка при пометке FAILED OutBox id={}", outBox.getId(), e);
            }
        }
    }

    private void markOneFailed(OutBox outBox) {
        outBox.setStatus(OutBoxStatus.FAILED);
        outBoxRepository.save(outBox);

        fileRecordRepository.findByFileKey(outBox.getKey())
                .ifPresentOrElse(
                        fr -> {
                            fr.setStatus(Status.FAILED);
                            fileRecordRepository.save(fr);
                        },
                        () -> log.warn("FileRecord с fileKey={} не найден, OutBox id={} помечен FAILED без него",
                                outBox.getKey(), outBox.getId()));
    }




    @Scheduled(fixedDelayString = "${app.scheduler.rate-seconds-procees-inbox}")
    @SchedulerLock(name = "processInbox",lockAtLeastFor = "PT10S",lockAtMostFor = "PT20S")
    public void processInbox(){
        List<Inbox> inboxList = inboxRepository.findByStatusAndRetryCountLessThan(
                InboxStatus.NEW,SchedulerContants.MAX_RETRY_COUNT,SchedulerContants.PAGEABLE
        );
        for(Inbox inbox: inboxList){
            try {
                String key = inbox.getKey();
                FileRecord fileRecord = fileRecordRepository.findByFileKey(key).orElseThrow(
                        () -> new NotFoundException(String.format("Не удалось найти запись с ключом %s",key)));
                fileRecord.setConvertedPath(inbox.getPayLoad());
                fileRecord.setUpdatedAt(Instant.now());
                inbox.setProceedAt(Instant.now());
                inbox.setStatus(InboxStatus.PROCEED);
                transactionTemplate.executeWithoutResult(status->saveInboxAndFileRecord(inbox,fileRecord));
            } catch (NotFoundException e) {
                log.warn("FileRecord с fileKey={} не найден, сообщение Inbox id={} не обработано", inbox.getKey(), inbox.getId());
                inbox.setStatus(InboxStatus.FAILED);
                inboxRepository.save(inbox);
            } catch (DataIntegrityViolationException e) {
                log.error("Ошибка целостности данных при обработке Inbox id={}, fileKey={}", inbox.getId(), inbox.getKey(), e);
                markInboxRetry(inbox);
            } catch (Exception e) {
                log.error("Ошибка при обработке Inbox id={}, fileKey={}", inbox.getId(), inbox.getKey(), e);
                markInboxRetry(inbox);
            }
        }
    }

    private void saveInboxAndFileRecord(Inbox inbox,FileRecord fileRecord){
        inboxRepository.save(inbox);
        fileRecordRepository.save(fileRecord);
    }

    private void markInboxRetry(Inbox inbox){
        inbox.setLastRetryAttempt(Instant.now());
        inbox.setRetryCount(inbox.getRetryCount()+1);
        inbox.setStatus(InboxStatus.NEW);
        inbox.setProceedAt(null);
        inboxRepository.save(inbox);
    }

    @Scheduled(fixedDelayString = "${app.scheduler.rate-seconds-procees-inbox}")
    @SchedulerLock(name = "markFailedInbox",lockAtLeastFor = "PT10S",lockAtMostFor = "PT20S")
    public void markFailedFileWhenInboxFailed(){
        List<Inbox> inboxList = inboxRepository.findByStatusAndRetryCountGreaterThan(
                InboxStatus.NEW,SchedulerContants.MAX_RETRY_COUNT,SchedulerContants.PAGEABLE
        );
        for(Inbox inbox: inboxList){
            try{
                inbox.setStatus(InboxStatus.FAILED);
                FileRecord fileRecord = fileRecordRepository.findByFileKey(inbox.getKey()).orElseThrow(
                        () -> new NotFoundException(String.format("Не удалось найти запись с ключом %s",inbox.getKey())));
                fileRecord.setStatus(Status.FAILED);
                transactionTemplate.executeWithoutResult(status->saveInboxAndFileRecord(inbox,fileRecord));
            } catch (NotFoundException e){
                log.warn("FileRecord с fileKey={} не найден, при попытке пометить статус на  {}", inbox.getKey(), Status.FAILED);
                inboxRepository.save(inbox);
            } catch (DataIntegrityViolationException e) {
                log.error("Ошибка целостности данных при обработке Inbox id={}, fileKey={}", inbox.getId(), inbox.getKey(), e);
            } catch (Exception e) {
                log.error("Ошибка при обработке Inbox id={}, fileKey={}", inbox.getId(), inbox.getKey(), e);
            }
        }
    }
}
