package com.iconvert.servicesTest;
import com.github.f4b6a3.uuid.UuidCreator;
import com.iconvert.entity.FileRecord;
import com.iconvert.entity.OutBox;
import com.iconvert.entity.Status;
import com.iconvert.repository.FileRecordRepository;
import com.iconvert.repository.OutBoxRepository;
import com.iconvert.services.FileHandlerService;
import com.iconvert.services.MinioService;
import org.apache.tika.Tika;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class FileHandlerServiceTest {


    @Mock
    MinioService minioService;
    @Mock
    Tika tika;
    @InjectMocks
    private FileHandlerService fileHandlerService;
    @Mock
    OutBoxRepository outBoxRepository;
    @Mock
    FileRecordRepository fileRecordRepository;
    private FileRecord fileRecord;


    @BeforeEach
    void setUp(){
        fileRecord = new FileRecord(UuidCreator.getTimeOrderedEpoch(),"KEY", Instant.now(), Status.PROCESSING,"Name");
    }

    @Test
    void fileConvertStatus(){
        when(fileRecordRepository.findById(fileRecord.getId())).thenReturn(Optional.of(fileRecord));
        var status = fileHandlerService.getFileConvertStatus(fileRecord.getId());
        assertEquals(Status.PROCESSING,status);
        verify(fileRecordRepository,times(1)).findById(any());
    }
    @Test
    void getFinalConvertedFile(){
        fileRecord.setMinioPath("path");
        when(fileRecordRepository.findById(fileRecord.getId())).thenReturn(Optional.of(fileRecord));
        when(minioService.downloadFile(any())).thenReturn(new byte[]{1,2,3,4});
        byte[] result = fileHandlerService.getFinalConvertedFile(fileRecord.getId());
        assertArrayEquals(new byte[]{1,2,3,4},result);
    }
    @Test
    void fileToConvert(){
        MultipartFile multipartFile = new MockMultipartFile("file.txt",new byte[]{1,2,3,4});
        when(tika.detect(eq(new byte[]{1,2,3,4}),any())).thenReturn("text/plain");
        doNothing().when(minioService).uploadFile(any(),eq(new byte[]{1,2,3,4}),any());
        when(outBoxRepository.save(any())).thenReturn(new OutBox());
        when(fileRecordRepository.saveAndFlush(any())).thenReturn(fileRecord);
        UUID fileToConvertUUID = fileHandlerService.fileToConvert(multipartFile,UuidCreator.getTimeOrderedEpoch());
        assertEquals(fileRecord.getId(),fileToConvertUUID);
    }

}
