package com.iconvert.jpaTest;
import com.github.f4b6a3.uuid.UuidCreator;
import com.iconvert.constants.SchedulerContants;
import com.iconvert.entity.Inbox;
import com.iconvert.entity.InboxStatus;
import com.iconvert.repository.InboxRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class InboxRepositoryTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");
    @Autowired
    private InboxRepository inboxRepository;
    @DynamicPropertySource
    static void configureDataBase(DynamicPropertyRegistry registry){
        registry.add("spring.datasource.url",postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password",postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl.auto",()->"create-drop");
    }
    @Test
    void findByStatusNewAndRetryLess(){
        String key = "key";
        String messageId = "hello";
        Inbox inbox = new Inbox(key,String.valueOf(UuidCreator.getTimeOrderedEpoch()),messageId, InboxStatus.NEW);
        inbox.setRetryCount(SchedulerContants.MAX_RETRY_COUNT-1);
        inboxRepository.save(inbox);
        var result = inboxRepository.findByStatusAndRetryCountLessThan(
                InboxStatus.NEW,SchedulerContants.MAX_RETRY_COUNT,SchedulerContants.PAGEABLE
        );
        assertEquals(1,result.size());
    }
    @Test
    void insertToInboxRepositoryWithOutConflict(){
        int result = inboxRepository.insertWithoutConflict("message_id","pay_load","key");
        assertEquals(1,result);
    }

}
