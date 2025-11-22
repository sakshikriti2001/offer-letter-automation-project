package com.oit.skillportal.constants;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;

public enum TemplateConstants {
    OFFER_LETTER_WITH_JOINING_BONUS_WITH_PLI("offer_letter_with_joining_bonus_with_pli"),
    OFFER_LETTER_WITHOUT_JOINING_BONUS_WITH_PLI("offer_letter_without_joining_bonus_with_pli"),
    OFFER_LETTER_WITHOUT_JOINING_BONUS_WITHOUT_PLI("offer_letter_without_joining_bonus_without_pli"),
    OFFER_LETTER_WITH_JOINING_BONUS_WITHOUT_PLI("offer_letter_with_joining_bonus_without_pli");

    private String template;

    TemplateConstants(String template){
        this.template = template;
    }

    @JsonValue
    public String getTemplate() {
        return template;
    }

    public static TemplateConstants fromValue(String template) {
        return Arrays.stream(values())
                .filter(s -> s.template.equalsIgnoreCase(template))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid template: " + template));
    }
}
