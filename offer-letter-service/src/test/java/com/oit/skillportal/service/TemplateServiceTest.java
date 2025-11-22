package com.oit.skillportal.service;

import com.oit.skillportal.constants.TemplateConstants;
import com.oit.skillportal.dto.TemplateDto;
import com.oit.skillportal.entity.Template;
import com.oit.skillportal.repository.TemplateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(MockitoExtension.class)
class TemplateServiceTest {

    @InjectMocks
    private TemplateService templateService;

    @Mock
    private TemplateRepository templateRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private UploadService storageService;

    private TemplateDto templateDto;
    private Template template;

    /*@BeforeEach
    void setUp() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "template.docx",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                "dummy content".getBytes()
        );

        templateDto = new TemplateDto();
        templateDto.setFile(file);
        templateDto.setLetter(TemplateConstants.OFFER_LETTER_WITH_JOINING_BONUS.getTemplate());

        template = new Template();
        template.setLetter(TemplateConstants.OFFER_LETTER_WITH_JOINING_BONUS_WITH_PLI);
        template.setUrl("https://example.com/template.docx");
    }*/
/*
    @Test
    @DisplayName("saveTemplate should return URL and save template when upload is successful")
    void testSaveTemplate_Success() {
        String expectedUrl = "https://example.com/template.docx";

        when(modelMapper.map(templateDto, Template.class)).thenReturn(template);
        when(storageService.uploadTemplate(templateDto.getFile())).thenReturn(expectedUrl);

        String result = templateService.saveTemplate(templateDto);

        assertThat(result).isEqualTo(expectedUrl);
        verify(templateRepository, times(1)).save(any(Template.class));
    }*/

   /* @Test
    @DisplayName("saveTemplate should return null, empty, or blank URL and skip saving")
    void testSaveTemplate_FailureWhenUrlIsNullOrBlank() {
        List<String> badUrls = Arrays.asList(null, "", " ");

        for (String badUrl : badUrls) {
            when(modelMapper.map(templateDto, Template.class)).thenReturn(template);
            when(storageService.uploadTemplate(templateDto.getFile())).thenReturn(badUrl);

            String result = templateService.saveTemplate(templateDto);

            assertThat(result).isEqualTo(badUrl);
            verify(templateRepository, never()).save(any(Template.class));
        }
    }
*/


}

