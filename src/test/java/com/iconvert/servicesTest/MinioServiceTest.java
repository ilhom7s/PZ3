package com.iconvert.servicesTest;
import com.iconvert.exceptions.FailedException;
import com.iconvert.exceptions.NotFoundException;
import com.iconvert.services.MinioService;
import io.minio.MinioClient;
import io.minio.GetObjectResponse;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.GetObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.ErrorResponse;
import okhttp3.Headers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
public class MinioServiceTest {
    @Mock
    private MinioClient minioClient;
    @InjectMocks
    private MinioService minioService;
    @Test
    void downloadFile() throws Exception{
        ReflectionTestUtils.setField(minioService, "bucket", "test-bucket");
        byte[] content = {1, 2, 3};
        GetObjectResponse response = new GetObjectResponse(
                Headers.of(), "test-bucket", null, "file.txt", new ByteArrayInputStream(content));
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(response);
        byte[] result = minioService.downloadFile("file.txt");
        assertArrayEquals(content,result);
    }
    @Test
    void downloadFileThrowsIllegalArgumentException()throws Exception{
        ReflectionTestUtils.setField(minioService, "bucket", "test-bucket");
        ErrorResponse errorResponse = mock(ErrorResponse.class);
        when(errorResponse.code()).thenReturn("NoSuchKey");
        ErrorResponseException exception = new ErrorResponseException(errorResponse,null,null);
        when(minioClient.getObject(any(GetObjectArgs.class))).thenThrow(exception);
        assertThatThrownBy(()->minioService.downloadFile("java.txt")).isInstanceOf(NotFoundException.class);
        verify(minioClient,times(1)).getObject(any(GetObjectArgs.class));
    }
    @Test
    void uploadFileThrowsException() throws Exception{
        ReflectionTestUtils.setField(minioService, "bucket", "test-bucket");
        byte[] content = "content".getBytes(StandardCharsets.UTF_8);
        ErrorResponse errorResponse = mock(ErrorResponse.class);
        when(errorResponse.code()).thenReturn("Hello");
        ErrorResponseException exception = new ErrorResponseException(errorResponse,null,null);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenThrow(exception);
        assertThatThrownBy(()->minioService.uploadFile("java.pdf",content,"application/pdf")).isInstanceOf(FailedException.class);
        verify(minioClient,times(1)).putObject(any(PutObjectArgs.class));
    }

    @Test
    void uploadFileSuccess() throws Exception{
        ReflectionTestUtils.setField(minioService, "bucket", "test-bucket");
        byte[] content = "content".getBytes(StandardCharsets.UTF_8);
        minioService.uploadFile("java.pdf",content,"application/pdf");
        ArgumentCaptor<PutObjectArgs> argumentCaptor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient,times(1)).putObject(argumentCaptor.capture());
        PutObjectArgs args = argumentCaptor.getValue();
        assertEquals("java.pdf",args.object());
        assertEquals("test-bucket",args.bucket());
        assertArrayEquals(content,args.stream().readAllBytes());
    }
    @Test
    void removeFile() throws Exception{
        ReflectionTestUtils.setField(minioService,"bucket","test-bucket");
        String filePath = String.valueOf(UUID.randomUUID());
        minioService.removeFile(filePath);
        ArgumentCaptor<RemoveObjectArgs> argsArgumentCaptor = ArgumentCaptor.forClass(RemoveObjectArgs.class);
        verify(minioClient,times(1)).removeObject(argsArgumentCaptor.capture());
        RemoveObjectArgs removeObjectArgs = argsArgumentCaptor.getValue();
        assertEquals("test-bucket",removeObjectArgs.bucket());
        assertEquals(filePath,removeObjectArgs.object());
    }
}
