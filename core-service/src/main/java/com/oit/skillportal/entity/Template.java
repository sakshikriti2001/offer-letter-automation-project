package com.oit.skillportal.entity;

import com.oit.skillportal.constants.TemplateConstants;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Data
@Entity
@AllArgsConstructor
@NoArgsConstructor
public class Template extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String description;
    private String url;
    @Enumerated(EnumType.STRING)
    private TemplateConstants letter;
}
