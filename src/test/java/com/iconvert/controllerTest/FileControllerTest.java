package com.iconvert.controllerTest;
import com.iconvert.controllers.FileController;
import com.iconvert.entity.Status;
import com.iconvert.services.FileHandlerService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(controllers = FileController.class)
public class FileControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private FileHandlerService fileHandlerService;
    @Autowired
    private JsonMapper jsonMapper;
    @Test
    void fileToConvert() throws Exception {
        MockMultipartFile multipartFile = new MockMultipartFile(
                "file",
                "file.txt",
                MediaType.TEXT_PLAIN_VALUE,
                new byte[]{1, 2, 3, 4}
        );
        UUID fileId = UUID.randomUUID();

        when(fileHandlerService.fileToConvert(any(MultipartFile.class), any(UUID.class)))
                .thenReturn(fileId);

        mockMvc.perform(multipart("/api/v1/converter/convert").file(multipartFile))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$").value(fileId.toString()));

        ArgumentCaptor<MultipartFile> fileCaptor = ArgumentCaptor.forClass(MultipartFile.class);
        verify(fileHandlerService).fileToConvert(fileCaptor.capture(), any(UUID.class));

        MultipartFile passed = fileCaptor.getValue();
        assertEquals("file.txt", passed.getOriginalFilename());
        assertArrayEquals(new byte[]{1, 2, 3, 4}, passed.getBytes());
    }
    @Test
    void getConvertStatus() throws Exception {
        UUID fileId = UUID.randomUUID();
        when(fileHandlerService.getFileConvertStatus(fileId)).thenReturn(Status.SUCCESS);
        mockMvc.perform(get("/api/v1/converter/{id}/status", fileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value("SUCCESS"));
        verify(fileHandlerService,times(1)).getFileConvertStatus(fileId);
    }
    @Test
    void getFile() throws Exception {
        byte[] file = new byte[]{1,2,3,4};
        UUID fileId = UUID.randomUUID();
        when(fileHandlerService.getFinalConvertedFile(fileId)).thenReturn(file);
        mockMvc.perform(get("/api/v1/converter/{id}/result",fileId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(file));
        verify(fileHandlerService).getFinalConvertedFile(fileId);


    }
}
