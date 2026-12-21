package com.iconvert.jpaTest;
import com.iconvert.constants.SchedulerContants;
import com.iconvert.entity.OutBox;
import com.iconvert.entity.OutBoxStatus;
import com.iconvert.repository.OutBoxRepository;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.Instant;
import java.util.List;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class OutBoxRepositoryTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");
    @DynamicPropertySource
    static void configureDataBase(DynamicPropertyRegistry registry){
        registry.add("spring.datasource.url",postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password",postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto",()->"create-drop");
    }
    @Autowired
    private OutBoxRepository outBoxRepository;
    private OutBox outBox;
    @BeforeEach
    void setUp(){
        outBox = new OutBox(Instant.now(), OutBoxStatus.NEW,"key","payLoad");
    }

    @Test
    void findNewAndRetryCountLess(){
        outBox.setRetryCount(5);
        outBoxRepository.save(outBox);
        List<OutBox> outBoxList = outBoxRepository.findByStatusAndRetryCountLessThan(OutBoxStatus.NEW, SchedulerContants.MAX_RETRY_COUNT,SchedulerContants.PAGEABLE);
        assertEquals(1,outBoxList.size());
    }
    @Test
    void findNewOutBoxMarkFailed(){
        outBox.setRetryCount(5);
        outBoxRepository.save(outBox);
        List<OutBox> outBoxes = outBoxRepository.findByStatusNewAndRetryCountGreaterThan(OutBoxStatus.NEW,5,SchedulerContants.PAGEABLE);
        assertEquals(0,outBoxes.size());
    }
    @Test
    void findOutBoxesStatusIsSent(){
        outBox.setStatus(OutBoxStatus.SENT);
        outBoxRepository.save(outBox);
        List<OutBox> outBoxes = outBoxRepository.findByStatusIsSent(OutBoxStatus.SENT,SchedulerContants.PAGEABLE);
        assertEquals(1,outBoxes.size());
    }
}
