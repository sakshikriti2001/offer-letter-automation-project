package com.oit.skillportal.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.oit.skillportal.constants.*;
import com.oit.skillportal.dto.*;
import com.oit.skillportal.entity.*;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.*;
import com.oit.skillportal.utility.JwtUtil;
import com.oit.skillportal.utility.PDFEncryptionUtil;
import com.oit.skillportal.utility.SalaryCalculator;
import com.oit.skillportal.utils.IndianNumberFormatHelper;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.poi.xwpf.usermodel.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.freemarker.FreeMarkerTemplateUtils;
import org.springframework.util.StringUtils;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ServerErrorException;

import javax.crypto.SecretKey;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.oit.skillportal.utility.JwtUtil.decrypt;
import static com.oit.skillportal.utility.JwtUtil.encrypt;

@Slf4j
@Service
@AllArgsConstructor
@NoArgsConstructor
public class OfferService {
    @Autowired
    private OfferRepository offerRepository;
    @Autowired
    private PositionTrackerRepository positionTrackerRepository;
    @Autowired
    private PasswordRepository passwordRepository;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private  ObjectMapper objectMapper;
    @Autowired
    private SendEmailService sendEmailService;
    @Autowired
    private JavaMailSender mailSender;
    @Autowired
    private Configuration config;
    @Autowired
    private TemplateRepository templateRepository;
    @Autowired
    private UploadService storageService;
    @Autowired
    private PasswordService passwordService;
    @Autowired
    private AuditLogService auditLogService;
    @Autowired
    private OfferFileMetadataRepository offerFileMetadataRepository;
    @Autowired
    private WorkFlowStateRepository workFlowStateRepository;
    @Autowired
    private WorkflowRepository workflowRepository;


    private static final String AES_SECRET_KEY = "yXojH+zptH7te3MIQNTCfRhcRxYuG6x0sjT7ujiMMcI=";

    private static final String ALLOWED_FILE_EXT = ".pdf,.docx,.doc";


    private static final DateTimeFormatter formatterYMDT =  DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss");

    public OfferService(OfferRepository offerRepository, PasswordRepository passwordRepository, ModelMapper modelMapper, ObjectMapper objectMapper, SendEmailService sendEmailService, JavaMailSender mailSender, Configuration config, TemplateRepository templateRepository, UploadService storageService, PasswordService passwordService, AuditLogService auditLogService, OfferFileMetadataRepository offerFileMetadataRepository, String mail) {
    }


    @Transactional(rollbackFor = { Exception.class })
    public CreateOfferDto editOfferLetter(CreateOfferDto offerDto, long offerId, String loginUser) {
        log.info("*************  Start editOfferLetter by LoginUser={} ************", loginUser);
        Offer offer=offerRepository.findById(offerId).orElseThrow(
                ()->new RuntimeException("Offer is not found with Offer Id : "+offerId)
        );
        log.info("OfferService: editOfferLetter()");
        if(offerDto == null){
            log.error("OfferService: createOffer() OfferDto is null.");
            throw new RuntimeException("Offer is null");
        }

// Get positionId from the offer
        String positionId = offer.getPositionId();

// Fetch requested designation and initial budget from offerDto
        String requestDesignation = offerDto.getDesignation();
        Double requestInitialBudget = offerDto.getInitialBudget();

// Only update and save if requested designation or initial budget is different
        boolean isUpdated = false;

// Update designation if it differs from the current offer's designation
        if (requestDesignation != null && !requestDesignation.equals(offer.getDesignation())) {
            offer.setDesignation(requestDesignation);
            isUpdated = true;
            log.debug("Designation updated from request: {}", requestDesignation);
        }

// Update initial budget if it differs from the current offer's initial budget
        if (requestInitialBudget != null && !requestInitialBudget.equals(offer.getInitialBudget())) {
            offer.setInitialBudget(requestInitialBudget);
            isUpdated = true;
            log.debug("Initial Budget updated from request: {}", requestInitialBudget);
        }

// If there was any update, save the offer
        if (isUpdated) {
            offerRepository.save(offer);
            log.info("Offer saved with updated designation and initial budget for positionId {}: designation={}, budget={}",
                    positionId, offer.getDesignation(), offer.getInitialBudget());
        } else {
            log.debug("No changes detected for positionId {}: designation={}, budget={}", positionId, offer.getDesignation(), offer.getInitialBudget());
        }


        // 2. Fetch workflow states for this offer
        List<WorkflowState> workflowStates = workFlowStateRepository.findByOfferId(offerId);
        if (workflowStates.isEmpty()) {
            throw new RuntimeException("WorkflowState not found for offerId: " + offerId);
        }

        // Pick the first state's workflow (or filter for active one if needed)

        WorkflowState workflowState = workflowStates.get(0);
        Long originalWorkflowId = workflowState.getWorkflow().getId();
        Long newWorkflowId = offerDto.getWorkflowId();

        boolean isWorkflowUpdated = false;

        if (newWorkflowId != null && !newWorkflowId.equals(originalWorkflowId)) {
            log.info("Workflow ID is updated from {} to {}", originalWorkflowId, newWorkflowId);
            isWorkflowUpdated = true;
        } else {
            log.info("No new Workflow ID provided. Retaining existing Workflow ID: {}", originalWorkflowId);
            newWorkflowId = originalWorkflowId;
        }

        OfferStatus previousStatus=offer.getStatus();
        offer.setName(offerDto.getName());
        offer.setEmail(offerDto.getEmail());
        offer.setAddress(offerDto.getAddress());
        offer.setOfferDate(offerDto.getOfferDate());
        offer.setJoiningDate(offerDto.getJoiningDate());
        offer.setSkills(offerDto.getSkills());
        offer.setPositionId(offerDto.getPositionId());
        offer.setDesignation(offerDto.getDesignation());
        offer.setAbortReason(offerDto.getAbortReason());
        offer.setVersion(offer.getVersion()+1);
        String resume = offerDto.getResume();
        List<String> feedbackList=offerDto.getFeedbackFileUrls();
        Map<String,Object> map=validateAndExtractFiles(resume, feedbackList, List.of("pdf", "doc", "docx"));

        String secret = offerDto.getSecret();

        offer.setStatus(OfferStatus.OFFER_INITIATED);


        List<String> feedbackUrls = (List<String>) map.get("feedback");
        offer.setFeedbackFileUrlList(feedbackUrls);
        offer.setResume(map.get("resume").toString());

        String encKey = PasswordConstants.ENCRYPTION_KEY.getName();

        Optional<Password> password = passwordRepository.findByName(encKey);
        if(password.isEmpty()){
            log.error("OfferService: editOfferLetter() Password not exits.");
            throw new RuntimeException("Password not exits.");
        }
        String encryptedPassword = password.get().getPassword();
        String decryptedPassword = decrypt(encryptedPassword, encKey);
        if(!secret.equals(decryptedPassword)){
            log.error("OfferService: editOfferLetter() Secret is not matching.");
            throw new RuntimeException("Secret is not matching!");
        }

        // Encrypt salary
        SalaryInfoDto rawSalary = offerDto.getSalaryInfo();
        String encryptedSalary = encrypt(rawSalary, encKey);
        offer.setSalary(encryptedSalary);

        try{
            String json = objectMapper.writeValueAsString(offerDto.getAdditionalInfo());
            offer.setAdditionalInfo(json);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        Offer savedOffer = offerRepository.save(offer);
        log.info("Offer updated successfully for offerId={}", offerId);

    // ✅ Update workflow state if workflowId is changed


        if (isWorkflowUpdated) {
            log.info("Updating workflow state for offerId={} with new workflowId={}", offerId, newWorkflowId);
            final Long workflowIdToFetch = newWorkflowId; // ✅ make effectively final
            workflowState.setWorkflow(
                    workflowRepository.findById(workflowIdToFetch)
                            .orElseThrow(() -> new RuntimeException("New workflow not found for workflowId: " + workflowIdToFetch))
            );
            workFlowStateRepository.save(workflowState);
            log.info("WorkflowState updated successfully for offerId={} with workflowId={}", offerId, newWorkflowId);
        } else {
            log.info("WorkflowState remains unchanged for offerId={} with workflowId={}", offerId, newWorkflowId);
        }


        String candidateName = offerDto.getName();

        log.info("Creating offer for candidate: {}", candidateName);
        try{

            Map<String, String> placeholders = getOfferPlaceholders(offerDto, encryptedSalary);
            TemplateConstants offerLetter = null;

            if (offerDto.getSalaryInfo().getPli() == null && offerDto.getSalaryInfo().getPli().trim().isEmpty()) {
                throw new Exception("pli is empty");
            }
            double pli = Double.parseDouble(offerDto.getSalaryInfo().getPli());
            // temp condition Determine the correct offer letter template

            String bonusStr = offerDto.getSalaryInfo().getBonus();
            // Default to "without joining bonus"
            if (bonusStr != null && !bonusStr.trim().isEmpty()) {
                try {
                    double bonus = Double.parseDouble(bonusStr.trim());
                    if (bonus > 0 && pli>0) {
                        offerLetter = TemplateConstants.OFFER_LETTER_WITH_JOINING_BONUS_WITH_PLI;
                    } else if((bonus > 0) && (pli<=0)){
                        offerLetter = TemplateConstants.OFFER_LETTER_WITH_JOINING_BONUS_WITHOUT_PLI;
                    }else if((bonus <= 0) && (pli<=0)){
                        offerLetter = TemplateConstants.OFFER_LETTER_WITHOUT_JOINING_BONUS_WITHOUT_PLI;
                    }else if((bonus <= 0) && (pli>0)){
                        offerLetter = TemplateConstants.OFFER_LETTER_WITHOUT_JOINING_BONUS_WITH_PLI;
                    }
                } catch (NumberFormatException e) {
                    // Handle invalid numeric string
                    offerLetter = TemplateConstants.OFFER_LETTER_WITHOUT_JOINING_BONUS_WITHOUT_PLI;
                }
            } else {
                throw new Exception("bonus is empty");
            }

            // Fetch the template from the repository
            Optional<com.oit.skillportal.entity.Template> templateOpt = templateRepository.findFirstByLetterOrderByCreatedAtDesc(offerLetter);

            if (templateOpt.isEmpty()) {
                log.error("Template not found for letter: {}", offerLetter.getTemplate());
                throw new ResourceNotFoundException("Template", "letter", offerLetter.getTemplate());
            }

            com.oit.skillportal.entity.Template template = templateOpt.get();

            // Generate the offer letter using the template URL
            Map<String, File> generatedOfferLetterDocPdf = generateOfferLetter(placeholders, template.getUrl(), candidateName);
            //pdf offer generator
            File generatedOfferLetter =  generatedOfferLetterDocPdf.get("pdf");
            byte[] originalPdfBytes = Files.readAllBytes(generatedOfferLetter.toPath());
            SecretKey secretKey = PDFEncryptionUtil.getAESKeyFromBase64(AES_SECRET_KEY);
            byte[] encryptedBytes = PDFEncryptionUtil.encrypt(originalPdfBytes, secretKey);
            File encryptedFile = new File(generatedOfferLetter.getParent(), "encrypted_" + generatedOfferLetter.getName());
            Files.write(encryptedFile.toPath(), encryptedBytes);

            // Extract file type from file name
            String fileType = encryptedFile.getName().substring(encryptedFile.getName().lastIndexOf('.') + 1);

            // Create and populate metadata
            OfferFileMetadata offerFileMetadata = new OfferFileMetadata();
            offerFileMetadata.setFileName(encryptedFile.getName());
            offerFileMetadata.setFileType(fileType);
            offerFileMetadata.setOffer(savedOffer);
            offerFileMetadata.setTemplate(template); // optional if needed

            String url = storageService.uploadOfferLetter(encryptedFile, S3BucketDirs.GENERATED_OFFER_LETTERS);

            offerFileMetadata.setUrl(url);

            // Add to offer and persist
            if (savedOffer.getOfferFileMetadataList() == null) {
                savedOffer.setOfferFileMetadataList(new ArrayList<>());
            }
            savedOffer.getOfferFileMetadataList().add(offerFileMetadata);

            // Save the offer again to persist metadata (if not already managed)
            offerFileMetadataRepository.save(offerFileMetadata);

/// /////////////////  doc offer generator
            File generatedOfferLetterDoc =  generatedOfferLetterDocPdf.get("docx");
            byte[] originalPdfBytesDoc = Files.readAllBytes(generatedOfferLetterDoc.toPath());
            SecretKey secretKeyDoc = PDFEncryptionUtil.getAESKeyFromBase64(AES_SECRET_KEY);
            byte[] encryptedBytesDoc = PDFEncryptionUtil.encrypt(originalPdfBytesDoc, secretKeyDoc);
            File encryptedFileDoc = new File(generatedOfferLetterDoc.getParent(), "encrypted_" + generatedOfferLetterDoc.getName());
            Files.write(encryptedFileDoc.toPath(), encryptedBytesDoc);

            // Extract file type from file name
            String fileTypeDoc = encryptedFileDoc.getName().substring(encryptedFileDoc.getName().lastIndexOf('.') + 1);

            // Create and populate metadata
            OfferFileMetadata offerFileMetadataDoc = new OfferFileMetadata();
            offerFileMetadataDoc.setFileName(encryptedFileDoc.getName());
            offerFileMetadataDoc.setFileType(fileTypeDoc);
            offerFileMetadataDoc.setOffer(savedOffer);
            offerFileMetadataDoc.setTemplate(template); // optional if needed

            String urlDoc = storageService.uploadOfferLetter(encryptedFileDoc, S3BucketDirs.GENERATED_OFFER_LETTERS);

            offerFileMetadataDoc.setUrl(urlDoc);

            // Add to offer and persist
            if (savedOffer.getOfferFileMetadataList() == null) {
                savedOffer.setOfferFileMetadataList(new ArrayList<>());
            }
            savedOffer.getOfferFileMetadataList().add(offerFileMetadataDoc);
            auditLogService.logAction(
                    offerId,
                    originalWorkflowId,
                    AuditActionType.EDITED,
                    loginUser,
                    "Offer edited and reset to "+OfferStatus.OFFER_INITIATED,
                    previousStatus,
                    OfferStatus.OFFER_INITIATED,
                    offerDto.getAbortReason()
            );

            // Save the offer again to persist metadata (if not already managed)
            offerFileMetadataRepository.save(offerFileMetadata);
            log.info("Workflow ID for offer {} is {}", offerId, originalWorkflowId);
        }
        catch (Exception e){
            log.error("Error while saving offer letter: {}", e);
            throw new RuntimeException(e.getMessage());
        }
        // 9) Build response DTO (include workflow_id)
        CreateOfferDto responseDto = modelMapper.map(savedOffer, CreateOfferDto.class);
//        responseDto.setWorkflowId(originalWorkflowId); // <-- ensure it’s present in response
        responseDto.setWorkflowId(newWorkflowId);
        log.info("workflow id in edit api is******-->"+ newWorkflowId);

        log.info("*************  End editOfferLetter ************");
        return responseDto;
    }

    @Transactional(rollbackFor = { Exception.class })
    public CreateOfferDto createOffer(CreateOfferDto offerDto , String loginUser) {
        log.info("OfferService: createOffer() triggered by LoginUser={}", loginUser);

        if(offerDto == null){
            log.error("OfferService: createOffer() OfferDto is null. User={}", loginUser);
            throw new RuntimeException("Offer is null");
        }
        String resume = offerDto.getResume();
        List<String> feedbackList = offerDto.getFeedbackFileUrls();

        Map<String,Object> map=validateAndExtractFiles(resume, feedbackList, List.of("pdf", "doc", "docx"));

        String secret = offerDto.getSecret();
        if (offerDto.getStatus() == null) {
            offerDto.setStatus(OfferStatus.OFFER_INITIATED);
        }

        Offer offer = modelMapper.map(offerDto, Offer.class);



        // Fetch budget & designation
        if (offerDto.getPositionId() != null && !offerDto.getPositionId().trim().isEmpty()) {
            try {
                // Fetch the budget and designation from the offerDto
                Double budgetFromRequest = offerDto.getInitialBudget();
                String designationFromRequest = offerDto.getDesignation();

                // Set the budget (if provided, otherwise default to 0.0)
                Double budget = (budgetFromRequest != null && budgetFromRequest != 0.0)
                        ? budgetFromRequest : 0.0;
                offer.setInitialBudget(budget);

                // Set the designation (if provided, otherwise set it to a default value, or leave it as null)
                if (designationFromRequest != null && !designationFromRequest.trim().isEmpty()) {
                    offer.setDesignation(designationFromRequest);
                } else {
                    offer.setDesignation(null);
                }

                // Save the updated offer
                offerRepository.save(offer);
                log.info("Offer saved with updated designation and initial budget for jobId {}: designation={}, budget={}",
                        offerDto.getPositionId(), offer.getDesignation(), offer.getInitialBudget());

            } catch (Exception ex) {
                log.error("Failed to process offer for jobId {}: {}", offerDto.getPositionId(), ex.getMessage(), ex);
                throw new RuntimeException("Failed to process offer", ex);  // Rethrow a runtime exception for any errors
            }
        } else {
            log.error("PositionId is missing or invalid in the offerDto");
            throw new IllegalArgumentException("PositionId is required in the offerDto");  // Throw exception if positionId is missing
        }





        @SuppressWarnings("unchecked")
        List<String> feedbackUrls = (List<String>) map.get("feedback");
        offer.setFeedbackFileUrlList(feedbackUrls);
        offer.setResume(map.get("resume").toString());

//        offer.setFeedback(feedback); // full URL
//        offer.setResume(resume);
        offer.setVersion(1);
        String encKey = PasswordConstants.ENCRYPTION_KEY.getName();

        Optional<Password> password = passwordRepository.findByName(encKey);
        if(password.isEmpty()){
            log.error("OfferService: createOffer() Password not exits.");
            throw new RuntimeException("Password not exits.");
        }
        String encryptedPassword = password.get().getPassword();
        String decryptedPassword = decrypt(encryptedPassword, encKey);
        if(!secret.equals(decryptedPassword)){
            log.error("OfferService: createOffer() Secret is not matching.");
            throw new RuntimeException("Secret is not matching!");
        }

        // Encrypt salary
        SalaryInfoDto rawSalary = offerDto.getSalaryInfo();
        String encryptedSalary = encrypt(rawSalary, encKey);
        offer.setSalary(encryptedSalary);

        try{
            String json = objectMapper.writeValueAsString(offerDto.getAdditionalInfo());
            offer.setAdditionalInfo(json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }

        Offer savedOffer = offerRepository.save(offer);
        String candidateName = offerDto.getName();

        log.info("Creating offer for candidate: {}", candidateName);
        try{

            Map<String, String> placeholders = getOfferPlaceholders(offerDto, encryptedSalary);
            TemplateConstants offerLetter = null;

            if (offerDto.getSalaryInfo().getPli() == null && offerDto.getSalaryInfo().getPli().trim().isEmpty()) {
                throw new Exception("pli is empty");
            }
            double pli = Double.parseDouble(offerDto.getSalaryInfo().getPli());
            // temp condition Determine the correct offer letter template

            String bonusStr = offerDto.getSalaryInfo().getBonus();
        // Default to "without joining bonus"
            if (bonusStr != null && !bonusStr.trim().isEmpty()) {
                try {
                    double bonus = Double.parseDouble(bonusStr.trim());
                    if (bonus > 0 && pli>0) {
                        offerLetter = TemplateConstants.OFFER_LETTER_WITH_JOINING_BONUS_WITH_PLI;
                    } else if((bonus > 0) && (pli<=0)){
                        offerLetter = TemplateConstants.OFFER_LETTER_WITH_JOINING_BONUS_WITHOUT_PLI;
                    }else if((bonus <= 0) && (pli<=0)){
                        offerLetter = TemplateConstants.OFFER_LETTER_WITHOUT_JOINING_BONUS_WITHOUT_PLI;
                    }else if((bonus <= 0) && (pli>0)){
                        offerLetter = TemplateConstants.OFFER_LETTER_WITHOUT_JOINING_BONUS_WITH_PLI;
                    }
                } catch (NumberFormatException e) {
                    // Handle invalid numeric string
                    offerLetter = TemplateConstants.OFFER_LETTER_WITHOUT_JOINING_BONUS_WITHOUT_PLI;
                }
            } else {
                throw new Exception("bonus is empty");
            }


            // Fetch the template from the repository
            Optional<com.oit.skillportal.entity.Template> templateOpt = templateRepository.findFirstByLetterOrderByCreatedAtDesc(offerLetter);

            if (templateOpt.isEmpty()) {
                log.error("Template not found for letter: {}", offerLetter.getTemplate());
                throw new ResourceNotFoundException("Template", "letter", offerLetter.getTemplate());
            }

            com.oit.skillportal.entity.Template template = templateOpt.get();

            // Generate the offer letter using the template URL
            Map<String, File> generatedOfferLetterDocPdf = generateOfferLetter(placeholders, template.getUrl(), candidateName);
//            String base64Secret = PDFEncryptionUtil.generateNewAES256KeyBase64();
//            System.out.println("Generated AES-256 key: " + base64Secret);
        //pdf offer generator
           File generatedOfferLetter =  generatedOfferLetterDocPdf.get("pdf");
            byte[] originalPdfBytes = Files.readAllBytes(generatedOfferLetter.toPath());
            SecretKey secretKey = PDFEncryptionUtil.getAESKeyFromBase64(AES_SECRET_KEY);
            byte[] encryptedBytes = PDFEncryptionUtil.encrypt(originalPdfBytes, secretKey);
            File encryptedFile = new File(generatedOfferLetter.getParent(), "encrypted_" + generatedOfferLetter.getName());
            Files.write(encryptedFile.toPath(), encryptedBytes);

            // Extract file type from file name
            String fileType = encryptedFile.getName().substring(encryptedFile.getName().lastIndexOf('.') + 1);

            // Create and populate metadata
            OfferFileMetadata offerFileMetadata = new OfferFileMetadata();
            offerFileMetadata.setFileName(encryptedFile.getName());
            offerFileMetadata.setFileType(fileType);
            offerFileMetadata.setOffer(savedOffer);
            offerFileMetadata.setTemplate(template); // optional if needed

            String url = storageService.uploadOfferLetter(encryptedFile, S3BucketDirs.GENERATED_OFFER_LETTERS);

            offerFileMetadata.setUrl(url);

            // Add to offer and persist
            if (savedOffer.getOfferFileMetadataList() == null) {
                savedOffer.setOfferFileMetadataList(new ArrayList<>());
            }
            savedOffer.getOfferFileMetadataList().add(offerFileMetadata);

            // Save the offer again to persist metadata (if not already managed)
            offerFileMetadataRepository.save(offerFileMetadata);

/// /////////////////  doc offer generator
            File generatedOfferLetterDoc =  generatedOfferLetterDocPdf.get("docx");
            byte[] originalPdfBytesDoc = Files.readAllBytes(generatedOfferLetterDoc.toPath());
            SecretKey secretKeyDoc = PDFEncryptionUtil.getAESKeyFromBase64(AES_SECRET_KEY);
            byte[] encryptedBytesDoc = PDFEncryptionUtil.encrypt(originalPdfBytesDoc, secretKeyDoc);
            File encryptedFileDoc = new File(generatedOfferLetterDoc.getParent(), "encrypted_" + generatedOfferLetterDoc.getName());
            Files.write(encryptedFileDoc.toPath(), encryptedBytesDoc);

            // Extract file type from file name
            String fileTypeDoc = encryptedFileDoc.getName().substring(encryptedFileDoc.getName().lastIndexOf('.') + 1);

            // Create and populate metadata
            OfferFileMetadata offerFileMetadataDoc = new OfferFileMetadata();
            offerFileMetadataDoc.setFileName(encryptedFileDoc.getName());
            offerFileMetadataDoc.setFileType(fileTypeDoc);
            offerFileMetadataDoc.setOffer(savedOffer);
            offerFileMetadataDoc.setTemplate(template); // optional if needed

            String urlDoc = storageService.uploadOfferLetter(encryptedFileDoc, S3BucketDirs.GENERATED_OFFER_LETTERS);

            offerFileMetadataDoc.setUrl(urlDoc);

            // Add to offer and persist
            if (savedOffer.getOfferFileMetadataList() == null) {
                savedOffer.setOfferFileMetadataList(new ArrayList<>());
            }
            savedOffer.getOfferFileMetadataList().add(offerFileMetadataDoc);

            // Save the offer again to persist metadata (if not already managed)
            offerFileMetadataRepository.save(offerFileMetadataDoc);
            auditLogService.logAction(
                    savedOffer.getId(),
//                    Long.valueOf(offerDto.getWorkFlowId()),
                    offerDto.getWorkflowId(),
                    AuditActionType.CREATED,
                    loginUser,
                    "Offer created for candidate: " + candidateName,
                    null,
                    OfferStatus.OFFER_INITIATED,
                    null
            );

        }
        catch (Exception e){
            log.error("Error while saving offer letter: {}", e);
            throw new RuntimeException(e.getMessage());
        }
        return modelMapper.map(savedOffer, CreateOfferDto.class);
    }

    private Map<String,Object> validateAndExtractFiles(String resumeUrl, List<String> feedbackUrls, List<String> allowedFileExt) {
        // Null/empty checks
        Map<String,Object> map=new HashMap<>();
        if (resumeUrl == null || resumeUrl.isEmpty() || feedbackUrls == null || feedbackUrls.isEmpty()) {
            log.error("OfferService: createOffer() Missing file name or URL for resume or feedback.");
            throw new RuntimeException("Resume and feedback file URL must not be empty.");
        }

        // Extract resume file name
        String resumeFileName = extractFileName1(resumeUrl);
        if (resumeFileName.isEmpty()) {
            log.error("OfferService: createOffer() Missing resume file name.");
            throw new RuntimeException("Resume file name must not be empty.");
        }

        List<String> feedbackList=new ArrayList<>();
        // Validate each feedback URL
        for (String feedbackUrl : feedbackUrls) {
            String feedbackFileName = extractFileName1(feedbackUrl);
            if (feedbackFileName.isEmpty()) {
                log.error("OfferService: createOffer() Missing feedback file name.");
                throw new RuntimeException("Feedback file name must not be empty.");
            }

            // Allow all extensions for feedback files
            String feedbackExt = extractFileExtension(feedbackFileName);

            feedbackList.add(feedbackFileName);
        }

        // Validate resume extension
        String resumeExt = extractFileExtension(resumeFileName);
        if (!allowedFileExt.contains(resumeExt)) {
            log.error("OfferService: createOffer() Unsupported resume file format: {}", resumeExt);
            throw new RuntimeException("Unsupported resume format: only pdf/docx/doc are allowed.");
        }
        map.put("resume",resumeFileName);
        map.put("feedback",feedbackList);
        return map;
    }
    private String extractFileName(String fileUrl) {
        int lastSlashIndex = fileUrl.lastIndexOf("/");
        return (lastSlashIndex != -1 && lastSlashIndex < fileUrl.length() - 1)
                ? fileUrl.substring(lastSlashIndex + 1)
                : "";
    }

    private String extractFileName1(String fileUrl) {
        int lastSlashIndex = fileUrl.lastIndexOf("/");
        if (lastSlashIndex == -1) {
            // No slash found → return the whole string
            return fileUrl;
        }
        if (lastSlashIndex < fileUrl.length() - 1) {
            // Slash found, but not at the end → return substring
            return fileUrl.substring(lastSlashIndex + 1);
        }
        // Slash is the last character → no filename
        return "";
    }


    private String extractFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf(".");
        return (dotIndex != -1 && dotIndex < fileName.length() - 1)
                ? fileName.substring(dotIndex + 1).toLowerCase().trim()
                : "";
    }


    public Map<String, String> getOfferPlaceholders(CreateOfferDto offerDto, String encryptedSalary){

        log.info("dto"+offerDto);

        LocalDate offerDate = offerDto.getOfferDate();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH);
        String formattedDate = offerDate.format(formatter);

        String candidateName = offerDto.getName();
        String address = offerDto.getAddress();

        //NEW
        LocalDate joiningDate = LocalDate.parse(offerDto.getJoiningDate().toString());
        String bonus=offerDto.getSalaryInfo().getBonus();


        LocalDate bonusDate = joiningDate;
        DateTimeFormatter formatter1 = DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH);
        String bonusFormateDate = bonusDate.format(formatter1);


        String candidateDesignation = offerDto.getDesignation();
        String ctc = offerDto.getSalaryInfo().getCtc();
        String medicalInsurance = offerDto.getSalaryInfo().getMedicalInsurance();
        String medicalInsuranceFirstDigit = "";
        if (medicalInsurance != null && !medicalInsurance.trim().isEmpty()) {
            // Remove commas and spaces, then take the first character
            String cleanedValue = medicalInsurance.replaceAll("[^0-9]", ""); // keep digits only
            if (!cleanedValue.isEmpty()) {
                medicalInsuranceFirstDigit = String.valueOf(cleanedValue.charAt(0));
            }
        }

        SalaryCalculator salaryCalculator = SalaryCalculator.salaryCalculator(encryptedSalary);
        int basicPerMonth = salaryCalculator.getBasicPerMonth();
        int basicPerAnnum = salaryCalculator.getBasicPerAnnum();
        int hraPerMonth = salaryCalculator.getHraPerMonth();
        int hraPerAnnum = salaryCalculator.getHraPerAnnum();
        int telephonePerMonth = salaryCalculator.getTelephoneAllowancePerMonth();
        int telephonePerAnnum = salaryCalculator.getTelephoneAllowancePerAnnum();
        int ltaPerMonth = salaryCalculator.getLeaveTravelAllowancePerMonth();
        int ltaPerAnnum = salaryCalculator.getLeaveTravelAllowancePerAnnum();
        int employeePfPerMonth = salaryCalculator.getEmployeesPfPerMonth();
        int employeePfPerAnnum = salaryCalculator.getEmployeesPfPerAnnum();
        int empsContMedicalInsurancePerMonth = salaryCalculator.getEmpsContMedicalInsurancePerMonth();
        int empsContMedicalInsurancePerAnnum = salaryCalculator.getEmpsContMedicalInsurancePerAnnum();
        int otherAllowancePerMonth = salaryCalculator.getOtherAllowancesPerMonth();
        int otherAllowancePerAnnum = salaryCalculator.getOtherAllowancesPerAnnum();
        int gratuityPerAnnum = salaryCalculator.getGratuityPerAnnum();
        int grossPerMonth = salaryCalculator.getGrossCompensationPerMonth();
        int grossPerAnnum = salaryCalculator.getGrossCompensationPerAnnum();
        int childEduAlwPerAnnum = salaryCalculator.getChildEduAllowancePerAnnum();
        int childEduAlwPerMonth = salaryCalculator.getChildEduAllowancePerMonth();
        int childHostAlwPerAnnum = salaryCalculator.getChildHostelAllowancePerAnnum();
        int childHostAlwPerMonth = salaryCalculator.getChildHostelAllowancePerMonth();
        int npsPerAnnum= salaryCalculator.getNpsPerAnnum();
        int npsPerMonth= salaryCalculator.getNpsPerMonth();
        int foodCartPerAnnum= salaryCalculator.getFoodCardPerAnnum();
        int foodCartPerMonth= salaryCalculator.getFoodCardPerMonth();
        int esiPerAnnum= salaryCalculator.getEsiPerAnnum();
        int esiPerMonth= salaryCalculator.getEsiPerMonth();
        int pliPerAnnum=salaryCalculator.getPliPerAnnum();
        int annualFCTC= salaryCalculator.getAnnualFCTC();

        //In the CTC calculator currently there is only one field gratuity, so we are using it in subtotal calculation
        //Need to update salary calculator class if we add more fields in Retirals B SubTotal calculator
        int retirarlsBSubTotal = salaryCalculator.getSubTotalPerYear();

        int annualFCtc = salaryCalculator.getAnnualFCTC();
        int totalCtcPerAnnum = salaryCalculator.getTotalCtcPerAnnum();

        // create a map for placeholders and add above values to it to pass the generated offer letter method
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("${candidate_name}", candidateName);
        placeholders.put("${address}", address);
        placeholders.put("${offer_date}", formattedDate);

        // NEW
        placeholders.put("${joining_date}", String.valueOf(joiningDate));
        placeholders.put("${candidate_designation}", candidateDesignation);
        placeholders.put("${CTC}", getCorrectAmtForOfferLetter(ctc));
        placeholders.put("${medical_insurance}", getCorrectAmtForOfferLetter(medicalInsuranceFirstDigit));
        placeholders.put("${basic_per_month}", getCorrectAmtForOfferLetter(basicPerMonth));
        placeholders.put("${basic_per_annum}", getCorrectAmtForOfferLetter(basicPerAnnum));
        placeholders.put("${hra_per_month}", getCorrectAmtForOfferLetter(hraPerMonth));
        placeholders.put("${hra_per_annum}", getCorrectAmtForOfferLetter(hraPerAnnum));
        placeholders.put("${tla_per_month}", getCorrectAmtForOfferLetter(telephonePerMonth));
        placeholders.put("${tla_per_annum}", getCorrectAmtForOfferLetter(telephonePerAnnum));
        placeholders.put("${lta_per_month}", getCorrectAmtForOfferLetter(ltaPerMonth));
        placeholders.put("${lta_per_annum}", getCorrectAmtForOfferLetter(ltaPerAnnum));
        placeholders.put("${emps_pf_per_month}", getCorrectAmtForOfferLetter(employeePfPerMonth));
        placeholders.put("${emps_pf_per_annum}", getCorrectAmtForOfferLetter(employeePfPerAnnum));
        placeholders.put("${emps_mi_per_month}", getCorrectAmtForOfferLetter(empsContMedicalInsurancePerMonth));
        placeholders.put("${emps_mi_per_annum}", getCorrectAmtForOfferLetter(empsContMedicalInsurancePerAnnum));
        placeholders.put("${oa_per_month}", getCorrectAmtForOfferLetter(otherAllowancePerMonth));
        placeholders.put("${oa_per_annum}", getCorrectAmtForOfferLetter(otherAllowancePerAnnum));
        placeholders.put("${gross_per_month}", getCorrectAmtForOfferLetter(grossPerMonth));
        placeholders.put("${gross_per_annum}", getCorrectAmtForOfferLetter(grossPerAnnum));
        placeholders.put("${gratuity_per_annum}", getCorrectAmtForOfferLetter(gratuityPerAnnum));
        placeholders.put("${retirals_b_sub_total}", getCorrectAmtForOfferLetter(retirarlsBSubTotal));
        placeholders.put("${annual_f_ctc}", getCorrectAmtForOfferLetter(annualFCtc));
        placeholders.put("${total_ctc}", getCorrectAmtForOfferLetter(totalCtcPerAnnum));
        placeholders.put("${chld_edu_per_annum}",getCorrectAmtForOfferLetter(childEduAlwPerAnnum));
        placeholders.put("${chld_edu_per_month}",getCorrectAmtForOfferLetter(childEduAlwPerMonth));
        placeholders.put("${chld_host_per_annum}",getCorrectAmtForOfferLetter(childHostAlwPerAnnum));
        placeholders.put("${chld_host_per_month}",getCorrectAmtForOfferLetter(childHostAlwPerMonth));
        placeholders.put("${nps_per_annum}",getCorrectAmtForOfferLetter(npsPerAnnum));
        placeholders.put("${nps_per_month}",getCorrectAmtForOfferLetter(npsPerMonth));
        placeholders.put("${food_cart_per_annum}",getCorrectAmtForOfferLetter(foodCartPerAnnum));
        placeholders.put("${food_cart_per_month}",getCorrectAmtForOfferLetter(foodCartPerMonth));
        placeholders.put("${esi_per_annum}",getCorrectAmtForOfferLetter(esiPerAnnum));
        placeholders.put("${esi_per_month}",getCorrectAmtForOfferLetter(esiPerMonth));
        placeholders.put("${pli_per_annum}", getCorrectAmtForOfferLetter(pliPerAnnum));
        placeholders.put("${joining_bonus}",getCorrectAmtForOfferLetter(getBonusAsInt(bonus)));
        placeholders.put("${bonus_date}",bonusFormateDate);

        //new

        // --- Acknowledgement Section (new placeholders) ---
        placeholders.put("${place}", ""); // to be filled at runtime
        placeholders.put("${acknowledgement_date}", LocalDate.now().toString());

        return placeholders;
    }

    private String getCorrectAmtForOfferLetter(Object amount) {

            return IndianNumberFormatHelper.formatIndianAmount(amount);

    }

    public File encryptPdf(File pdfFile, String userPassword, String ownerPassword) throws IOException {
        String dateTime = LocalDateTime.now().format(formatterYMDT);
        File outputDir = new File(System.getProperty("java.io.tmpdir"));
        File encryptedPdf = new File(outputDir, pdfFile.getName().replace(".pdf", "")
                + "_offer_letter_" + dateTime + ".pdf");

        try (PDDocument document = Loader.loadPDF(pdfFile)) {

            AccessPermission ap = new AccessPermission();
            ap.setCanPrint(false);
            ap.setCanModify(false);
            ap.setCanExtractContent(false);

            StandardProtectionPolicy spp = new StandardProtectionPolicy(ownerPassword, userPassword, ap);
            spp.setEncryptionKeyLength(128);
            spp.setPermissions(ap);

            document.protect(spp);
            document.save(encryptedPdf);
            log.info("Encrypted PDF saved to: {}", encryptedPdf.getAbsolutePath());
        }

        return encryptedPdf;
    }

    public Integer getBonusAsInt(String bonus) {
        try {
            return bonus != null ? Integer.parseInt(bonus) : null;
        } catch (NumberFormatException e) {

            return 0;
        }
    }


@Transactional(readOnly = true)
public CreateOfferDto getOffer(Map<String, Object> req, String loginUser) {
    log.info("OfferService: getOffer() called by LoginUser={}", loginUser);

    if (req == null) {
        throw new RuntimeException("Invalid request");
    }

    String pass = req.get("password").toString();
    if (!passwordService.validatePassword(pass, loginUser)) {
        log.error("Invalid Password");
        throw new RuntimeException("Invalid Password.");
    }

    Long offerId = Long.valueOf(req.get("id").toString());
    Offer offer = offerRepository.findById(offerId)
            .orElseThrow(() -> new RuntimeException("Offer is not present with id: " + offerId));

    // Map base entity -> DTO
    CreateOfferDto offerDto = modelMapper.map(offer, CreateOfferDto.class);

    // Map initialBudget and designation from Offer entity
    offerDto.setInitialBudget(offer.getInitialBudget());
    offerDto.setDesignation(offer.getDesignation());
    //Fetch workflow states for this offer
    List<WorkflowState> workflowStates = workFlowStateRepository.findByOfferId(offerId);
    if (!workflowStates.isEmpty()) {
        WorkflowState workflowState = workflowStates.get(0);
        Long workflowId = workflowState.getWorkflow().getId();
        offerDto.setWorkflowId(workflowId);
        log.info("Workflow ID for offer {} is {}", offerId, workflowId);
    } else {
        log.warn("No workflow states found for offer {}", offerId);
    }
    log.info("salary::  " + offer.getSalary());

    // 3. Decrypt salary into SalaryInfoDto
    String encKey = PasswordConstants.ENCRYPTION_KEY.getName();
    String decryptedSalary = JwtUtil.decrypt(offer.getSalary(), encKey);
    log.info("salary decrypted              ::  "+decryptedSalary);
    if (StringUtils.hasLength(decryptedSalary)) {
        try {

            Gson gson = new GsonBuilder()
                    .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
                    .create();

            SalaryInfoDto salaryData = gson.fromJson(decryptedSalary, SalaryInfoDto.class);
            offerDto.setSalaryInfo(salaryData);
            log.info("salary data :::  +"+salaryData);
        } catch (Exception e) {
            log.error("Failed to parse decrypted salary JSON for offer {}: {}", offerId, e.getMessage());
            throw new RuntimeException("Decrypted salary data is invalid.");
        }
    }



    // 4. Deserialize AdditionalInfo JSON
    try {
        if (offer.getAdditionalInfo() != null) {
            AdditionalInfoDto additionalInfoDto = objectMapper.readValue(
                    offer.getAdditionalInfo(),
                    AdditionalInfoDto.class
            );
            offerDto.setAdditionalInfo(additionalInfoDto);
        }
    } catch (JsonProcessingException e) {
        log.error("Failed to parse AdditionalInfo for offer {}: {}", offerId, e.getMessage());
        throw new RuntimeException("Invalid AdditionalInfo JSON.");
    }

    // 5. Map attached file metadata (if needed in response)
    if (offer.getOfferFileMetadataList() != null) {
        List<OfferFileMetadataDto> fileDtos = offer.getOfferFileMetadataList()
                .stream()
                .map(file -> {
                    OfferFileMetadataDto dto = new OfferFileMetadataDto();
                    dto.setFileName(file.getFileName());
                    dto.setFileType(file.getFileType());
                    return dto;
                }).collect(Collectors.toList());
        offerDto.setFiles(fileDtos);
    }

    offerDto.setFeedbackFileUrls(offer.getFeedbackFileUrlList());
    return offerDto;
}






    //I am getting the details which will be replaced in the offer letter template, should
    //temp set to public
//    public File generateOfferLetter(Map<String, String> placeholders, String templateUrl, String candidateName) throws Exception {
//        File offerLetterPdf = null;
//        File tempDocxOfferFile = null;
//        File template = storageService.downloadFileFromUrl(templateUrl);
//        // Create a secure temporary directory just for this process
//        Path secureTempDir = Files.createTempDirectory("offer-letter-secure-");
//
//        try {
//            String timestamp = LocalDateTime.now().format(formatterYMDT);
//            // Secure temp file creation with unpredictable name in the secure directory
//            Path tempDocxPath = Files.createTempFile(secureTempDir, "processed-offer-letter-"+timestamp, ".docx");
//
//            tempDocxOfferFile = tempDocxPath.toFile();
//
//            // Ensure the file is deleted on JVM exit (defensive, not mandatory)
//            tempDocxOfferFile.deleteOnExit();
//
//            // === Process the offer letter ===
//            replacePlaceholders(template.getAbsolutePath(), tempDocxOfferFile.getAbsolutePath(), placeholders);
//            offerLetterPdf = convertDocxToPdf(tempDocxOfferFile.getAbsolutePath(), candidateName);
//
//        } finally {
//            // Clean up template file
//            if (template != null && template.exists()) {
//                if (template.delete()) {
//                    log.info("Template file deleted: " + template.getAbsolutePath());
//                } else {
//                    log.warn("Could not delete template file: " + template.getAbsolutePath());
//                }
//            }
//
//            // Clean up generated docx temp file
//            if (tempDocxOfferFile != null && tempDocxOfferFile.exists()) {
//                if (tempDocxOfferFile.delete()) {
//                    log.info("Temp generated offer letter docx file deleted: " + tempDocxOfferFile.getAbsolutePath());
//                } else {
//                    log.warn("Could not delete temp docx file: " + tempDocxOfferFile.getAbsolutePath());
//                }
//            }
//
//            // Optionally, clean up the secure directory (if empty)
//            try (DirectoryStream<Path> stream = Files.newDirectoryStream(secureTempDir)) {
//                if (!stream.iterator().hasNext()) {
//                    Files.delete(secureTempDir);
//                    log.info("Secure temp directory deleted: " + secureTempDir);
//                }
//            } catch (IOException e) {
//                log.warn("Could not delete secure temp directory: " + secureTempDir, e);
//            }
//        }
//
//        return offerLetterPdf;
//    }

    public Map<String, File> generateOfferLetter(Map<String, String> placeholders, String templateUrl, String candidateName) throws Exception {
        Map<String, File> resultFiles = new HashMap<>();
        File offerLetterPdf = null;
        File tempDocxOfferFile = null;
        File template = storageService.downloadFileFromUrl(templateUrl);

        // Create a secure temporary directory just for this process
        Path secureTempDir = Files.createTempDirectory("offer-letter-secure-");

        try {
            String timestamp = LocalDateTime.now().format(formatterYMDT);
            // Secure temp file creation with unpredictable name in the secure directory
            Path tempDocxPath = Files.createTempFile(secureTempDir, "processed-offer-letter-" + timestamp, ".docx");

            tempDocxOfferFile = tempDocxPath.toFile();
            tempDocxOfferFile.deleteOnExit();

            // === Process the offer letter ===
            replacePlaceholders(template.getAbsolutePath(), tempDocxOfferFile.getAbsolutePath(), placeholders);

            // Convert docx -> pdf
            offerLetterPdf = convertDocxToPdf(tempDocxOfferFile.getAbsolutePath(), candidateName);

            // Add both files to result map
            resultFiles.put("docx", tempDocxOfferFile);
            resultFiles.put("pdf", offerLetterPdf);

        } finally {
            // Clean up template file
            if (template != null && template.exists() && !template.delete()) {
                log.warn("Could not delete template file: " + template.getAbsolutePath());
            }

            // ⚠️ Don't delete tempDocxOfferFile here, because you are returning it in result map
            // ⚠️ Same for offerLetterPdf (let the caller manage cleanup)

            // Optionally, clean up the secure directory if empty
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(secureTempDir)) {
                if (!stream.iterator().hasNext()) {
                    Files.delete(secureTempDir);
                    log.info("Secure temp directory deleted: " + secureTempDir);
                }
            } catch (IOException e) {
                log.warn("Could not delete secure temp directory: " + secureTempDir, e);
            }
        }

        return resultFiles;
    }




    /*Replace placeholder inside docx and generate PDF*/
    public static void replacePlaceholders(String inputPathDocx, String outputPathDocx, Map<String, String> replacements) throws IOException {
        try (FileInputStream fis = new FileInputStream(inputPathDocx);
             XWPFDocument document = new XWPFDocument(fis)) {

            // Replace in paragraphs
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                replaceInParagraph(paragraph, replacements);
            }

            // Replace in tables
            for (XWPFTable table : document.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph paragraph : cell.getParagraphs()) {
                            replaceInParagraph(paragraph, replacements);
                        }
                    }
                }
            }

            // Save modified document
            try (FileOutputStream out = new FileOutputStream(outputPathDocx)) {
                document.write(out);
            }
        }
    }

    private static void replaceInParagraph(XWPFParagraph paragraph, Map<String, String> replacements) {
        for (XWPFRun run : paragraph.getRuns()) {
            String text = run.getText(0);
            if (text != null) {
                for (Map.Entry<String, String> entry : replacements.entrySet()) {
                    if (text.contains(entry.getKey())) {
                        text = text.replace(entry.getKey(), entry.getValue());
                    }
                }
                run.setText(text, 0);
            }
        }
    }

    public static File convertDocxToPdf(String inputDocx, String candidateName) throws IOException, InterruptedException {
        // Step 1: Generate timestamp & temp output directory
        String dateTime = LocalDateTime.now().format(formatterYMDT);
        File outputDir = new File(System.getProperty("java.io.tmpdir")); // /tmp or OS equivalent

        String libreOfficePath = "soffice"; // Default for Linux/macOS
        String os = System.getProperty("os.name").toLowerCase();

        if(os.contains("win")){
            libreOfficePath = "C:\\Program Files\\LibreOffice\\program\\soffice.exe"; // Windows temp directory
        }
        // Step 2: Build LibreOffice command
        ProcessBuilder processBuilder = new ProcessBuilder(
    libreOfficePath,
                "--headless",
                "--convert-to", "pdf",
                "--outdir", outputDir.getAbsolutePath(),
                inputDocx
        );

        processBuilder.inheritIO();
        Process process = processBuilder.start();
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new IOException("LibreOffice conversion failed. Exit code: " + exitCode);
        }

        // Step 3: Find the generated PDF
        String inputFileName = new File(inputDocx).getName();
        String baseName = inputFileName.substring(0, inputFileName.lastIndexOf("."));
        File generatedPdf = new File(outputDir, baseName + ".pdf");

        if (!generatedPdf.exists()) {
            throw new FileNotFoundException("Converted PDF not found: " + generatedPdf.getAbsolutePath());
        }

        // Step 4: Rename the PDF to include candidate name
        File finalPdf = new File(outputDir, candidateName + "_offer_letter_" + dateTime + ".pdf");
        if (!generatedPdf.renameTo(finalPdf)) {
            throw new IOException("Failed to rename generated PDF to: " + finalPdf.getAbsolutePath());
        }

        System.out.println("PDF created: " + finalPdf.getAbsolutePath());
        return finalPdf;
    }


    /*public static void convertDocxToPdf(String inputDocx, String outputDir) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(
//                "C:\\Program Files\\LibreOffice\\program\\soffice.exe",
                "libreoffice",
                "--headless",
                "--convert-to", "pdf",
                "--outdir", outputDir,
                inputDocx
        );

        processBuilder.inheritIO(); // to show output/error in console
        Process process = processBuilder.start();
        int exitCode = process.waitFor();

        if (exitCode == 0) {
            System.out.println("Conversion successful! PDF saved in: " + outputDir);
        } else {
            System.err.println("LibreOffice conversion failed. Exit code: " + exitCode);
        }
    }*/

    /*Replace placeholder inside docx and generate PDF END*/

    private String getFileSuffix(MultipartFile file) {
        String name = FilenameUtils.getName(file.getOriginalFilename());
        return (name != null && name.contains("."))
                ? name.substring(name.lastIndexOf(".")).toLowerCase().trim()
                : "";
    }

    public boolean updateOfferStatus(Map<String, Object> req, long id, String loginUser){
        log.info("OfferService: updateOfferStatus() called by LoginUser={}", loginUser);
        if(req == null){
            log.error("Invalid request");
            throw new RuntimeException("Invalid request");
        }

        Optional<Offer> offerOptional = offerRepository.findById(id);
        if(offerOptional.isEmpty()){
            throw new ResourceNotFoundException("Offer", "id", String.valueOf(id));
        }

        OfferStatus status = OfferStatus.fromValue(req.get("status").toString().toLowerCase().trim());
//        OfferStatus newStatus = OfferStatus.valueOf(status.toUpperCase(Locale.ROOT));
        OfferStatus previousStatus=offerOptional.get().getStatus();
        Offer offer = offerOptional.get();
        offer.setStatus(status);
        offerRepository.save(offer);
        auditLogService.logAction(
                id,
                null,
                AuditActionType.STATUSCHANGE,
                loginUser,
                "Offer status change to "+status,
                previousStatus,
                status,
                null
        );
        return true;

    }

    public boolean deleteOffer(long id, String loginUser){
        log.info("OfferService: deleteOffer() called by LoginUser={}", loginUser);
        Offer offer =  offerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Offer", "id", String.valueOf(id)));
        auditLogService.logAction(
                id,
                null,
                AuditActionType.DELETED,
                loginUser,
                "Offer is deleted for candidate: "+offer.getName(),
                offer.getStatus(),
                null,
                null
        );
        offerRepository.delete(offer);
        return true;
    }


    public PaginatedResponse<CreateOfferDto> getAllOffers(String query, String id, int page, int pageSize, String loginUser) {
        log.info("OfferService: getAllOffers() called by LoginUser={}", loginUser);
        Pageable pageable = PageRequest.of(page, pageSize);
        Page<Offer> offerPage;

        // Adjust this logic as per your filtering needs
        /*if (id != null) {
            offerPage = offerRepository.findByIdCustom(id, pageable); // your custom method
        } else {
            offerPage = offerRepository.findAll(pageable);
        }*/

        offerPage = offerRepository.findAll(pageable);

        List<CreateOfferDto> offerDtos = offerPage.getContent().stream()
                .map(offer -> {
                    CreateOfferDto dto = modelMapper.map(offer, CreateOfferDto.class);
                    dto.setSalary(offer.getSalary());
                    dto.setFeedbackFileUrls(offer.getFeedbackFileUrlList());
                    try {
                        AdditionalInfoDto additionalInfoDto = objectMapper.readValue(offer.getAdditionalInfo(), AdditionalInfoDto.class);
                        dto.setAdditionalInfo(additionalInfoDto);
                    } catch (JsonProcessingException e) {
                        log.error("Failed to parse additionalInfo for ID {}: {}", offer.getId(), e.getMessage());
                    }

                    return dto;
                }).collect(Collectors.toList());

        return new PaginatedResponse<>(
                offerDtos,
                offerPage.getTotalElements(),
                page,
                pageSize
        );
    }


    public boolean abortOffer(Map<String, Object> req, long id, String loginUser) {

        log.info("OfferService: abortOffer() called by LoginUser={}", loginUser);
        Optional<Offer> result = offerRepository.findById(id);

        if (result.isPresent()) {
            Offer existingOffer = result.get();

            OfferStatus prevStatus = existingOffer.getStatus();
            // Update the offer
            existingOffer.setStatus(OfferStatus.ABORTED);
            String abortReason = req.get("abort_reason").toString();
            existingOffer.setAbortReason(abortReason);

            offerRepository.save(existingOffer);

            // Removed email sending part
            auditLogService.logAction(
                    id,
                    null,
                    AuditActionType.STATUSCHANGE,
                    loginUser,
                    "Offer aborted for candidate: " + existingOffer.getName(),
                    prevStatus,
                    OfferStatus.ABORTED,
                    abortReason
            );

            return true;
        } else {
            log.error("OfferService: abortOffer() Offer not found with id: {}", id);
            throw new ResourceNotFoundException("Offer", "id", String.valueOf(id));
        }
    }

//    public boolean abortOffer(Map<String, Object> req, long id)  {
//
//        Optional<Offer> result = offerRepository.findById(id);
//
//        if (result.isPresent()) {
//            Offer existingOffer = result.get();
//
//            OfferStatus prevStatus=existingOffer.getStatus();
//            // Update the offer
//            existingOffer.setStatus(OfferStatus.ABORTED);
//            String abortReason = req.get("abort_reason").toString();
//            existingOffer.setAbortReason(abortReason);
//
//            offerRepository.save(existingOffer);
//
//            req.put("email", existingOffer.getEmail());
//            req.put("candidateName", existingOffer.getName());
//
//
////                String emailBody = "Inadev Candiate Offer Abort";
////                String toEmail = "akash.tupe@inadev.com";
////                if(!toEmail.isEmpty()) {
////                    MailRequestDto mailRequestDto = MailRequestDto.builder()
////                            .fromEmail(fromEmail)
////                            .toEmail(toEmail)
////                            .emailSubject("Test Email")
////                            .emailBody(emailBody)
////                            .build();
////
////                    sendEmailService.sendEmail(mailRequestDto);
////                }
//            auditLogService.logAction(
//                    id,
//                    null,
//                    AuditActionType.STATUSCHANGE,
//                    null,
//                    "Offer aborted for candidate: "+existingOffer.getName(),
//                    prevStatus,
//                    OfferStatus.ABORTED,
//                    abortReason
//            );
//            try{
//                sendOfferAbortEmail(req);
//            }catch (Exception e) {
//                log.error("OfferService: abortOffer() {}", e);
//                throw new ServerErrorException("Internal server error");
//            }
//
//            return true;
//        } else {
//            log.error("OfferService: abortOffer() Offer not found with id: {}", id);
//            throw new ResourceNotFoundException("Offer", "id", String.valueOf(id));
//        }
//    }
//
//    protected boolean sendOfferAbortEmail(Map<String, Object> req) throws MessagingException, TemplateException, IOException {
//        String abortReason = req.get("abort_reason").toString();
////        String email = req.get("email").toString();
//        String email = "urvashi.sharma@inadev.com"; // for tets only
//        String candidateName = req.get("candidateName").toString();
//
//        MimeMessage message = mailSender.createMimeMessage();
//        MimeMessageHelper helper = new MimeMessageHelper(
//                message,
//                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
//                StandardCharsets.UTF_8.name()
//        );
//
//        helper.setFrom(fromEmail);
//        helper.setTo(email);
//        helper.setSubject("Inadev Candidate Offer Abort");
//
//        Map<String, Object> model = new HashMap<>();
//        model.put("abort_reason", abortReason);
//        model.put("candidate_name", candidateName);
//
//        String templateName = "abortEmailTemp.ftl";
//        Template template = config.getTemplate(templateName);
//
//        String htmlBody = FreeMarkerTemplateUtils.processTemplateIntoString(template, model);
//
//
//        helper.setText(htmlBody, true);
//
//        List<String> ccList = new ArrayList<>();
//        ccList.add("akash.tupe@inadev.com");
//        helper.setCc(ccList.toArray(new String[0]));
//
//        mailSender.send(message);
//
//        return true;
//
//    }

    public Offer getOfferById(long id, String loginUser) {

        log.info("OfferService: getOfferById() called by LoginUser={}", loginUser);
        Offer offer = offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offer", "id", String.valueOf(id)));

        List<OfferFileMetadata> metadataList = offer.getOfferFileMetadataList();
        if (metadataList == null || metadataList.isEmpty()) {
            log.error("No metadata found for offer ID: {}", id);
            return offer;
        }

        OfferFileMetadata metadata = metadataList.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(OfferFileMetadata::getCreatedAt).reversed())
                .findFirst()
                .orElse(null);

        if (metadata == null || metadata.getUrl() == null || metadata.getUrl().isBlank()) {
            log.error("Offer file URL is null or blank for offer ID: {}", id);
            return offer;
        }

        try {
            File file = storageService.downloadFileFromUrl(metadata.getUrl());
            byte[] fileBytes = FileUtils.readFileToByteArray(file);
            // Optional: attach to offer
        } catch (IOException e) {
            log.error("Failed to read offer file for offer ID: {}", id, e);
            // handle gracefully
        }

        return offer;
    }

}
