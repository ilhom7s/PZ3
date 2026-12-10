package com.iconvert.controllers;

import com.iconvert.entity.Status;
import com.iconvert.services.FileHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/convert")
public class FileController {
    private final FileHandlerService fileHandlerService;

    @PostMapping
    public ResponseEntity<UUID> fileToConvert(@RequestPart("file")MultipartFile file){
        //здесь будет получения настоящего id пользователя
        UUID userId = UUID.randomUUID();
        UUID fileId = fileHandlerService.fileToConvert(file,userId);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(fileId);
    }
    @GetMapping("/{id}/status")
    public ResponseEntity<Status> getConvertStatus(@PathVariable("id") UUID fileId){
        return ResponseEntity.status(HttpStatus.OK)
                .body(fileHandlerService.getFileConvertStatus(fileId));
    }
    @GetMapping("/{id}/result")
    public ResponseEntity<byte[]> getConvertedFile(@PathVariable("id") UUID fileId){
        return ResponseEntity.status(HttpStatus.OK)
                .body(fileHandlerService.getFinalConvertedFile(fileId));
    }
}
