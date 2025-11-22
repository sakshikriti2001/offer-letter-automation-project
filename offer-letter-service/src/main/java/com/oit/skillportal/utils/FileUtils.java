package com.oit.skillportal.utils;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Paragraph;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.docx4j.Docx4J;
import org.docx4j.Docx4jProperties;
import org.docx4j.convert.out.html.AbstractHtmlExporter;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Slf4j
@Component
public class FileUtils {
    private static final String FILE_UPLOAD_DIR = "offer-letter-service/src/main/resources/files";

    public static String saveMultiPartFile(MultipartFile file) throws IOException {
        File dir = new File(FILE_UPLOAD_DIR);
        if (!dir.exists()) {
            dir.mkdirs(); // creates folders recursively
        }
        String fileName = FilenameUtils.getName(file.getOriginalFilename());
        Path filePath = Paths.get(FILE_UPLOAD_DIR, fileName);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        return fileName;
    }

    public byte[] convertDocToPdf(byte[] fileBytes, String fileName) {
        File tempDocFile = null;

        try {

            String ext = fileName.toLowerCase().endsWith(".docx") ? ".docx" : ".doc";
            tempDocFile = File.createTempFile("resume-", ext);

            try (FileOutputStream fos = new FileOutputStream(tempDocFile)) {
                fos.write(fileBytes);
            }

            byte[] docxBytes;

            if (".doc".equals(ext)) {
                // Convert .doc to .docx
                try (HWPFDocument doc = new HWPFDocument(new FileInputStream(tempDocFile))) {
                    XWPFDocument xwpfDocument = new XWPFDocument();
                    Range range = doc.getRange();

                    for (int i = 0; i < range.numParagraphs(); i++) {
                        Paragraph para = range.getParagraph(i);
                        XWPFParagraph newPara = xwpfDocument.createParagraph();
                        XWPFRun run = newPara.createRun();
                        run.setText(para.text().replaceAll("\r", "").trim());
                    }

                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    xwpfDocument.write(out);
                    xwpfDocument.close();

                    docxBytes = out.toByteArray();
                }
            } else {
                // For .docx, read directly
                docxBytes = Files.readAllBytes(tempDocFile.toPath());
            }

            WordprocessingMLPackage wordMLPackage = WordprocessingMLPackage.load(new ByteArrayInputStream(docxBytes));

            // Set WordMLPackage to HtmlSettings
            AbstractHtmlExporter.HtmlSettings htmlSettings = new AbstractHtmlExporter.HtmlSettings();
            htmlSettings.setWmlPackage(wordMLPackage);

            ByteArrayOutputStream htmlOutStream = new ByteArrayOutputStream();
            Docx4jProperties.setProperty("docx4j.Convert.Out.HTML.OutputMethodXML", true);

            Docx4J.toHTML(htmlSettings, htmlOutStream, Docx4J.FLAG_EXPORT_PREFER_XSL);
            String htmlContent = htmlOutStream.toString(StandardCharsets.UTF_8);

            // Convert HTML to PDF
            ByteArrayOutputStream pdfOut = new ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(htmlContent, null);
            builder.toStream(pdfOut);
            builder.run();

            return pdfOut.toByteArray();

        } catch (Exception e) {
            log.error("Error converting file to PDF: {}", fileName, e);
            return null;
        } finally {
            if (tempDocFile != null && tempDocFile.exists()) {
                boolean deleted = tempDocFile.delete();
                if (!deleted) {
                    log.warn("Failed to delete temp file: {}", tempDocFile.getAbsolutePath());
                }
            }
        }
    }
}
