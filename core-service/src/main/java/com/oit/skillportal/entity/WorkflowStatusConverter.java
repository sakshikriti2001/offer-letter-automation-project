package com.oit.skillportal.entity;

import com.oit.skillportal.constants.WorkflowStatus;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

@Converter(autoApply = true)
public class WorkflowStatusConverter implements AttributeConverter<WorkflowStatus, String> {
    @Override
    public String convertToDatabaseColumn(WorkflowStatus attribute) {
        return attribute == null ? null : attribute.name();
    }

    @Override
    public WorkflowStatus convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return null; // or WorkflowStatus.PENDING as default
        }
        try {
            return WorkflowStatus.valueOf(dbData);
        } catch (IllegalArgumentException e) {
            // handle unknown values gracefully
            return null; // or log & return a default
        }
    }
}
