package com.oit.skillportal.constants;

public enum S3BucketDirs {
    OFFER_LETTER("/offer-letter/"),
    OFFER_TEMPLATE("/offer-template/"),
    GENERATED_OFFER_LETTERS("/generated_offer_letters/"),
    GENERATED_OFFER_LETTERS_DOCX("/generated_offer_letters_docx/");

    private final String dirName;

    S3BucketDirs(String dirName) {
        this.dirName = dirName;
    }

    public String getDirName() {
        return dirName;
    }
}
