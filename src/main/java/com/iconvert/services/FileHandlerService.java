package com.iconvert.services;

import com.iconvert.constants.ConstantValues;
import com.iconvert.entity.FileRecord;
import com.iconvert.entity.OutBox;
import com.iconvert.entity.OutBoxStatus;
import com.iconvert.entity.Status;
import com.iconvert.exceptions.FailedException;
import com.iconvert.exceptions.NotFoundException;
import com.iconvert.repository.FileRecordRepository;
import com.iconvert.repository.OutBoxRepository;
import lombok.AllArgsConstructor;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

@Service
@AllArgsConstructor
public class FileHandlerService {
    private final MinioService minioService;
    private final Tika tika;
    private final OutBoxRepository outBoxRepository;
    private final FileRecordRepository fileRecordRepository;

    public Status getFileConvertStatus(UUID fileId){
        FileRecord fileRecord = fileRecordRepository.findById(fileId).orElseThrow(()->new NotFoundException("Не удалось найти файл"));
        return fileRecord.getStatus();
    }
    public byte[] getFinalConvertedFile(UUID fileId){
        FileRecord fileRecord = fileRecordRepository.findById(fileId).orElseThrow(()->new NotFoundException("Не удалось найти файл"));
        String minioFilePath = fileRecord.getConvertedPath();
        byte[] convertedFile = minioService.downloadFile(minioFilePath);
        return convertedFile;
    }

    public UUID fileToConvert(MultipartFile fileToConvert,UUID userId){
        byte[] data = null;
        try {
            data = fileToConvert.getBytes();
        } catch (IOException e) {
            throw new FailedException(String.format("Не удалось обработать файл",fileToConvert.getOriginalFilename()),e);
        }
        String fileName = fileToConvert.getOriginalFilename();
        String type = detect(data,fileName);
        if(!ConstantValues.SUPPORTED_TYPE.contains(type)){
            throw new IllegalArgumentException(String.format("Файл %s такого формата не поддерживается"));
        }

        String newFileNameToUpload = UUID.randomUUID()+ConstantValues.STRING_SLASH+fileName;
        minioService.uploadFile(newFileNameToUpload,data,type);

        try{
            return persistEntities(newFileNameToUpload,userId);
        } catch (Exception e) {
            minioService.removeFile(fileName);
            throw new FailedException(String.format("База данных не достпуна"),e);
        }
    }

    private UUID persistEntities(String fileName,UUID userId){
        FileRecord fileRecord = new FileRecord();
        String key = String.valueOf(UUID.randomUUID());
        fileRecord.setFileKey(key);
        fileRecord.setUserId(userId);
        fileRecord.setOriginalName(fileName);
        fileRecord.setStatus(Status.PROCESSING);
        fileRecord.setCreatedAt(Instant.now());
        OutBox outBox = new OutBox();
        outBox.setPayLoad(fileName);
        outBox.setKey(key);
        outBox.setStatus(OutBoxStatus.NEW);
        outBox.setCreatedAt(Instant.now());
        outBoxRepository.save(outBox);
        return fileRecordRepository.saveAndFlush(fileRecord).getId();
    }
    private String detect(byte[] data,String fileName){
        return tika.detect(data,fileName);
    }
}
