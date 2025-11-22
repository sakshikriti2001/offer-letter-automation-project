package com.oit.skillportal.test;

import com.oit.skillportal.constants.TemplateConstants;
import com.oit.skillportal.service.OfferService;
import com.oit.skillportal.utility.PDFEncryptionUtil;
import com.oit.skillportal.utility.SalaryCalculator;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.AllArgsConstructor;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.xwpf.usermodel.*;
import org.docx4j.convert.out.HTMLSettings;
import org.docx4j.convert.out.html.AbstractHtmlExporter;
import org.docx4j.convert.out.html.HtmlExporterNG2;
import org.docx4j.model.datastorage.migration.VariablePrepare;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.xml.transform.stream.StreamResult;
import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.oit.skillportal.utility.JwtUtil.decrypt;
import static com.oit.skillportal.utility.JwtUtil.encrypt;

@AllArgsConstructor
@Component
public class MyTest {
    public static void main(String[] args) throws Exception {
//        String encryptedSalary = "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJpYXQiOjE3NTMzMzcyNTgsImRhdGEiOnsiY3RjIjoiODUwMDAwIiwicGxpIjoiNTAwMDAiLCJsb2NhdGlvbiI6Ik11bWJhaSIsImNoaWxkcmVuIjoxLCJwZiI6IlkiLCJwZl9tYXgiOiJOIiwiZm9vZF9jYXJkIjoieSIsImFubnVhbF9ucHNfYW10IjoiMTA0OTc2IiwibWVkaWNhbF9pbnN1cmFuY2UiOiI0MDAwMDAifX0.zTC8RCt7qPlpuUFzsR2sz_pvkjX1QgH9_jo27zVP7To";
//        SalaryCalculator salaryCalculator = SalaryCalculator.salaryCalculator(encryptedSalary);

        String s = PDFEncryptionUtil.generateNewAES256KeyBase64();
        SecretKey key = PDFEncryptionUtil.generateSecureAES256Key();
        System.out.println("Generated AES-256 Key: " + key.getEncoded());
        System.out.println("Generated AES-256 Key: " + key);

    }


}
