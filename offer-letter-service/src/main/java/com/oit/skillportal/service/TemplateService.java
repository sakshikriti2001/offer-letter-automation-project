package com.oit.skillportal.service;

import com.oit.skillportal.constants.TemplateConstants;
import com.oit.skillportal.dto.TemplateDto;
import com.oit.skillportal.entity.Template;
import com.oit.skillportal.exception.ResourceAlreadyExistsException;
import com.oit.skillportal.repository.TemplateRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.Optional;

@AllArgsConstructor
@Service
@Slf4j
public class TemplateService {
    private TemplateRepository templateRepository;
    private ModelMapper modelMapper;
    private UploadService storageService;

    public String saveTemplate(TemplateDto templateDto){
        //need to handle with version as well while accessing
        String letter = templateDto.getLetter();
        TemplateConstants letterCons = TemplateConstants.fromValue(letter);
//        Optional<Template> existingLetter = templateRepository.findByLetterOrderByCreatedAtDesc(letterCons);
//        if(existingLetter.isPresent()){
//           log.error("TemplateService : saveTemplate() - Template with letter {} already exists", letter);
//           throw new ResourceAlreadyExistsException("Template with letter "+letter+" already exists");
//        }

        Template template = modelMapper.map(templateDto, Template.class);
        String url = storageService.uploadTemplate(templateDto.getFile());
        if (url == null || url.isBlank()){
            return url;
        }

        template.setLetter(letterCons);
        template.setUrl(url);
        templateRepository.save(template);
        return url;
    }

}
