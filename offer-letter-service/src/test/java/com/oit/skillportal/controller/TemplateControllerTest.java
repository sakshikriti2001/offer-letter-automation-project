package com.oit.skillportal.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oit.skillportal.config.TestSecurityConfig;
import com.oit.skillportal.dto.PasswordDto;
import com.oit.skillportal.service.PasswordService;
import com.oit.skillportal.service.TemplateService;
import com.oit.skillportal.service.UploadService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@Import(TestSecurityConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(SpringExtension.class)
@WebMvcTest(TemplateController.class)
class TemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UploadService storageService;

    @MockBean
    private TemplateService templateService;

    private MockMultipartFile validFile;

    @BeforeAll
    void setUp() {
        validFile = new MockMultipartFile(
                "file",
                "template.docx",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                "dummy content".getBytes()
        );
    }

    @Test
    @DisplayName("POST /api/offer/template/save - should return FAIL when file is null or empty")
    void testUploadTemplate_ReturnsFailWhenFileMissing() throws Exception {
        var result = mockMvc.perform(multipart("/api/offer/template/save"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value("FAIL"))
                .andExpect(jsonPath("$.message").value("File not found."))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("\"error\":\"FAIL\"");
        assertThat(responseBody).contains("\"message\":\"File not found.\"");
    }

    @Test
    @DisplayName("POST /api/offer/template/save - should return FAIL when unsupported file format is uploaded")
    void testUploadTemplate_UnsupportedFormat() throws Exception {
        MockMultipartFile unsupportedFile = new MockMultipartFile(
                "file",
                "template.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "some text content".getBytes()
        );

        var result = mockMvc.perform(multipart("/api/offer/template/save")
                        .file(unsupportedFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value("FAIL"))
                .andExpect(jsonPath("$.message").value("format not supported : supported formats .docx/.pdf"))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("\"error\":\"FAIL\"");
        assertThat(responseBody).contains("format not supported");
    }

    @Test
    @DisplayName("POST /api/offer/template/save - should return FAIL when templateService returns null or blank URL")
    void testUploadTemplate_SaveFails() throws Exception {
        when(templateService.saveTemplate(any())).thenReturn("");

        var result = mockMvc.perform(multipart("/api/offer/template/save")
                        .file(validFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Error while uploading the file"))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("\"error\":\"FAIL\"");
        assertThat(responseBody).contains("Error while uploading the file");
    }

    @Test
    @DisplayName("POST /api/offer/template/save - should return SUCCESS with file URL when upload succeeds")
    void testUploadTemplate_Success() throws Exception {
        String dummyUrl = "https://example.com/templates/template.docx";
        when(templateService.saveTemplate(any())).thenReturn(dummyUrl);

        var result = mockMvc.perform(multipart("/api/offer/template/save")
                        .file(validFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Successful"))
                .andExpect(jsonPath("$.data").value(dummyUrl))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("\"message\":\"Successful\"");
        assertThat(responseBody).contains(dummyUrl);
    }
}

