package com.iconvert.jpaTest;


import com.iconvert.entity.FileRecord;
import com.iconvert.entity.Status;
import com.iconvert.repository.FileRecordRepository;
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
import java.util.Optional;
import java.util.UUID;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class FileRecordRepositoryTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");
    @DynamicPropertySource
    static void configureDataBase(DynamicPropertyRegistry registry){
        registry.add("spring.datasource.url",postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password",postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl.auto",()->"create-drop");
    }
    @Autowired
    private FileRecordRepository fileRecordRepository;

    @Test
    void findByFileKey(){
        FileRecord fileRecord = new FileRecord(UUID.randomUUID(),"fileKey", Instant.now(), Status.PROCESSING,"originalName");
        fileRecordRepository.save(fileRecord);
        Optional<FileRecord> result = fileRecordRepository.findByFileKey("fileKey");
        assertEquals(fileRecord,result.get());
    }
}
