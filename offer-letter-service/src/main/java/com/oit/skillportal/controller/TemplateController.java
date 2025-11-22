package com.oit.skillportal.controller;

import com.oit.skillportal.dto.TemplateDto;
import com.oit.skillportal.service.TemplateService;
import com.oit.skillportal.service.UploadService;
import com.oit.skillportal.utility.OfferMessageResult;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@AllArgsConstructor
@RequestMapping(path = "/api/offer/template", produces = {MediaType.APPLICATION_JSON_VALUE})
@Slf4j
public class TemplateController {
    private TemplateService templateService;
    private static final String ALLOWED_TEMPLATE_FORMAT = ".docx";

    @PostMapping("/save")
    public OfferMessageResult uploadTemplate(@ModelAttribute TemplateDto templateDto) {
        log.info("OfferController : uploadTemplate() ");
        if (templateDto.getFile() == null || templateDto.getFile().isEmpty()) {
            return OfferMessageResult.error("FAIL", "File not found.");
        }

        String fileName = FilenameUtils.getName(templateDto.getFile().getOriginalFilename());
        String suffix = fileName.substring(fileName.lastIndexOf("."), fileName.length());

        if (!ALLOWED_TEMPLATE_FORMAT.contains(suffix.trim().toLowerCase())) {
            return OfferMessageResult.error("FAIL", "format not supported : supported formats .docx/.pdf");
        }

        String url = templateService.saveTemplate(templateDto);

        if (url == null || url.isBlank()) {
            return OfferMessageResult.error("FAIL", "Error while uploading the file");
        }
        return OfferMessageResult.dataFound(url);
    }
}
