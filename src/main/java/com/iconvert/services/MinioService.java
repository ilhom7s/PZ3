package com.iconvert.services;
import com.iconvert.constants.ConstantValues;
import com.iconvert.exceptions.FailedException;
import com.iconvert.exceptions.NotFoundException;
import io.minio.GetObjectArgs;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.MinioClient;
import io.minio.errors.ErrorResponseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

@Service
@Slf4j
@RequiredArgsConstructor
public class MinioService {
    @Value("${minio.bucket}")
    private String bucket;
    private final MinioClient minioClient;

    public void uploadFile(String fileName,byte[] data,String fileType){
        try(InputStream inputStream = new ByteArrayInputStream(data)){
            minioClient.putObject(PutObjectArgs.builder()
                    .contentType(fileType)
                    .stream(inputStream, data.length, ConstantValues.MINUS_ONE)
                    .bucket(bucket)
                    .object(fileName)
                    .build());
        } catch (ErrorResponseException exception){
            String code = exception.errorResponse().code();
            throw new FailedException(String.format("MinIO ошибка '%s' во время загрузки %s",code,fileName),exception);
        } catch (Exception e){
            throw new FailedException(String.format("Загрузка не удалась: %s",fileName),e);
        }
    }

    public byte[] downloadFile(String fileName){
        try(InputStream inputStream = minioClient.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(fileName)
                .build())){
            byte[] data = inputStream.readAllBytes();
            log.info("Файл '{}' из MinIO загружен",fileName);
            return data;
        } catch (ErrorResponseException e){
            if("NoSuchKey".equals(e.errorResponse().code())){
                throw new NotFoundException(String.format("Файл %s не найден",fileName),e);
            }
            throw new FailedException(String.format("Ошибка при скачивании файла %s",fileName),e);
        } catch (Exception e){
            throw new FailedException(String.format("Не удалось скачать файл %s", fileName), e);
        }
    }
    public void removeFile(String fileName){
        try {
            log.debug("Начало удаления файла '{}' из MinIO", fileName);
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(fileName)
                    .build());
            log.info("Файл '{}' удален из MinIO", fileName);
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                log.warn("Файл '{}' не найден в MinIO, удалять нечего", fileName);
            } else {
                log.error("MinIO вернул ошибку '{}' при удалении файла '{}'",
                        e.errorResponse().code(), fileName, e);
            }
        } catch (Exception e) {
            log.error("Не удалось удалить файл '{}'", fileName, e);
        }
    }
}

