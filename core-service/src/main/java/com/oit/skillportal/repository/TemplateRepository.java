package com.oit.skillportal.repository;

import com.oit.skillportal.constants.TemplateConstants;
import com.oit.skillportal.entity.Template;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TemplateRepository extends JpaRepository<Template, Long> {
//    Optional<Template> findByLetter(TemplateConstants letter);
    Optional<Template> findFirstByLetterOrderByCreatedAtDesc(TemplateConstants letter);

}
