package com.iconvert.jpaTest;

import com.iconvert.constants.ConstantValues;
import com.iconvert.entity.Inbox;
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

import java.time.Instant;
import java.util.UUID;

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
    void findByProceedFalseAndRetryLess(){
        Inbox inbox = new Inbox();
        inbox.setProceed(false);
        inbox.setRetryCount(ConstantValues.MAX_RETRY_COUNT-1);
        String messageId = "hello";
        inbox.setMessageId(messageId);
        String key = "key";
        inbox.setKey(key);
        inbox.setReceivedAt(Instant.now());
        inbox.setPayLoad(String.valueOf(UUID.randomUUID()));
        inboxRepository.save(inbox);
        var result = inboxRepository.findByProceedFalseAndRetryCountLessThan(ConstantValues.MAX_RETRY_COUNT,ConstantValues.PAGEABLE);
        assertEquals(1,result.size());
    }
    @Test
    void insertToInboxRepositoryWithOutConflict(){
        int result = inboxRepository.insertWithoutConflict("message_id","pay_load","key");
        assertEquals(1,result);
    }

}
