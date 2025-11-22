package com.oit.skillportal.controller;

import com.oit.skillportal.constants.AuditActionType;
import com.oit.skillportal.constants.PasswordConstants;
import com.oit.skillportal.dto.*;
import com.oit.skillportal.entity.AuditLog;
import com.oit.skillportal.entity.Offer;
import com.oit.skillportal.entity.OfferFileMetadata;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.service.*;
import com.oit.skillportal.utility.OfferMessageResult;
import com.oit.skillportal.utility.PDFEncryptionUtil;
import com.oit.skillportal.utility.SalaryCalculator;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.UnsupportedEncodingException;
import java.net.URLConnection;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.Map;

import static com.oit.skillportal.utility.JwtUtil.encrypt;

@RestController
@AllArgsConstructor
@RequestMapping(path = "/api/offer", produces = {MediaType.APPLICATION_JSON_VALUE})
@Slf4j
public class OfferController {
    private OfferService offerService;
    private UploadService storageService;
    @Autowired
    private AuditLogService auditLogService;
    private static final String ALLOWED_RESUME_FORMAT = ".doc,.pdf,.docx";
    private Environment env;
    private static final String AES_SECRET_KEY = "yXojH+zptH7te3MIQNTCfRhcRxYuG6x0sjT7ujiMMcI=";
   @Autowired
    private PasswordService passwordService;
    @GetMapping("/health")
    public String healthCheck() {
        String port = env.getProperty("local.server.port");
        return "Service running on port: " + port;
    }

    @PostMapping("/create")
    public ResponseEntity<OfferMessageResult> createOffer(@Valid @RequestBody CreateOfferDto offerDto,
                                                          HttpServletRequest request) {
        // Extract "LoginUser" from headers
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(OfferMessageResult.error("Missing LoginUser header"));
        }
        CreateOfferDto offer = offerService.createOffer(offerDto, loginUser);

        if (offer == null) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(OfferMessageResult.error("Internal server error"));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(OfferMessageResult.dataFound(offer));
    }

    @PostMapping("/media")
    public OfferMessageResult uploadMedia(@RequestParam("file") MultipartFile file ,HttpServletRequest request) {
        log.info("OfferController : uploadMedia() ");
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return OfferMessageResult.error("Missing LoginUser header", "FAIL");
        }

        if (file == null || file.isEmpty()) {
            return OfferMessageResult.error("File not found.", "FAIL");
        }

        String fileName = FilenameUtils.getName(file.getOriginalFilename());
        String suffix = fileName.substring(fileName.lastIndexOf("."), fileName.length());

//        if (!ALLOWED_RESUME_FORMAT.contains(suffix.trim().toLowerCase())) {
//            return OfferMessageResult.error("format not supported : supported formats .doc/.pdf", "FAIL");
//        }

        String url = storageService.uploadMedia(suffix.trim().toLowerCase(), file);

        if (url == null || url.isBlank()) {
            return OfferMessageResult.error("Error while uploading the file", "FAIL");
        }
        return OfferMessageResult.dataFound(url);
    }

    @PostMapping("/get")
    public OfferMessageResult getOffer(@RequestBody Map<String, Object> req ,  HttpServletRequest request) {
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return OfferMessageResult.error("Missing LoginUser header", "FAIL");
        }
        CreateOfferDto offerDto = offerService.getOffer(req , loginUser);
        if (offerDto == null) {
            log.info("OfferController : getOffer() : data not found");
            return OfferMessageResult.noContent();
        }
        log.info("OfferController : getOffer() : data found");
        return OfferMessageResult.dataFound(offerDto);
    }


    @GetMapping("/getAll")
    public ResponseEntity<OfferMessageResult<PaginatedResponse<CreateOfferDto>>> getOffers(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest request) {

        // Extract "LoginUser" from headers
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(OfferMessageResult.error("Missing LoginUser header"));
        }
        PaginatedResponse<CreateOfferDto> response = offerService.getAllOffers(query, id, page, pageSize , loginUser);

        if (response == null || response.getResult().isEmpty()) {
            log.info("OfferController :getAllOffer() : data not found");
            return ResponseEntity.ok(OfferMessageResult.noContent());
        }

        log.info("OfferController :getAllOffer() : data found");
        return ResponseEntity.ok(OfferMessageResult.dataFound(response));
    }


    @PutMapping("/status/{id}")
    public OfferMessageResult updateStatus(@RequestBody Map<String, Object> req,
                                           @PathVariable("id") long id,
                                           HttpServletRequest request){
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return OfferMessageResult.error("Missing LoginUser header", "FAIL");
        }
        boolean result = offerService.updateOfferStatus(req, id,loginUser);
        if(!result){
            return OfferMessageResult.error("error", "Status not updated.");
        }
        return OfferMessageResult.dataFound(result);
    }

    @DeleteMapping("/delete/{id}")
    public OfferMessageResult deleteOffer(@PathVariable ("id") long id,
                                          HttpServletRequest request){
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return OfferMessageResult.error("Missing LoginUser header", "FAIL");
        }
        boolean result = offerService.deleteOffer(id , loginUser);
        if(!result){
            return OfferMessageResult.error("error", "Offer not deleted.");
        }
        return OfferMessageResult.dataFound(result);
    }

    @PutMapping("/abort/{id}")
    public OfferMessageResult abortOffer(@RequestBody Map<String, Object> req,
                                         @PathVariable("id") long id,
                                         HttpServletRequest request){
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return OfferMessageResult.error("Missing LoginUser header", "FAIL");
        }
        boolean result = offerService.abortOffer(req, id , loginUser);// send email pending
        if(!result){
            return OfferMessageResult.error("error", "Offer not aborted.");
        }
        return OfferMessageResult.dataFound(result);
    }

    private static final String ENCODING = "UTF-8";
    // Decode URL back to original value


    public static String safeDecode(String fileName) {
        if (fileName == null) return null;

        // Decode only if it contains %
        if (!fileName.contains("%")) return fileName;

        try {
            return URLDecoder.decode(fileName, StandardCharsets.UTF_8.name());
        } catch (IllegalArgumentException | UnsupportedEncodingException e) {
            // If partially encoded or invalid, return as-is
            return fileName;
        }
    }

    @GetMapping("/media/download")
    public ResponseEntity downloadMedia(@RequestParam("filename") String fileName,
                                        HttpServletRequest request) {

        log.info("OfferController : downloadMedia()");

        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest().body("Missing LoginUser header");
        }

        // Decode filename
        fileName = safeDecode(fileName);

        if (fileName == null || fileName.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("File name cannot be null or empty.");
        }

        //Fetch file bytes from your storageService
        byte[] data = storageService.downloadMedia(fileName);
        if (data == null || data.length == 0) {
            return ResponseEntity.noContent().build();
        }

        // Determine correct MIME type
        String mimeType = URLConnection.guessContentTypeFromName(fileName);

        // Explicit support for .msg (Java cannot detect it)
        if (mimeType == null) {
            if (fileName.toLowerCase().endsWith(".msg")) {
                mimeType = "application/vnd.ms-outlook";
            } else {
                mimeType = "application/octet-stream";
            }
        }

        ByteArrayResource resource = new ByteArrayResource(data);

        return ResponseEntity.ok()
                .contentLength(data.length)
                .header("Content-Type", mimeType)
                .header("Content-Disposition",
                        "attachment; filename=\"" + fileName + "\"")
                .body(resource);
    }



//    @GetMapping("/media/download")
//    public ResponseEntity downloadMedia(@RequestParam("filename") String fileName,
//                                        HttpServletRequest request){
//        log.info("OfferController : downloadMedia() ");
//        String loginUser = request.getHeader("LoginUser");
//        if (loginUser == null || loginUser.isEmpty()) {
//            return ResponseEntity.badRequest().build();
//        }
////        String allowedFormat = ".doc,.docx,.pdf";
//        fileName =safeDecode(fileName);
//
//        if (fileName == null || fileName.trim().isEmpty()) {
//            return ResponseEntity.badRequest().body("File name cannot be null or empty.");
//        }
//
//        String suffix = fileName.substring(fileName.lastIndexOf("."), fileName.length());
//        ByteArrayResource resource =null;
//        int length=0;
////        if (allowedFormat.contains(suffix.trim().toLowerCase())) {
////            log.info("OfferController : downloadMedia(): downloading file {}", fileName);
////            byte[] data = storageService.downloadMedia(fileName);
////            resource = new ByteArrayResource(data);
////            length=data.length;
////        }
//
//        log.info("OfferController : downloadMedia(): downloading file {}", fileName);
//        byte[] data = storageService.downloadMedia(fileName);
//        resource = new ByteArrayResource(data);
//        length = data.length;
//
//        if(resource == null){
//            return ResponseEntity.noContent().build();
//        }
//
//        return ResponseEntity.ok().contentLength(length).header("Content-type", "application/octet-stream")
//                .header("Content-disposition", "attachment; filename=\"" + fileName + "\"").body(resource);
//    }

    @GetMapping("/media/get/{filename}")
    public OfferMessageResult getMediaUrl(@PathVariable("filename") String fileName,
                                          HttpServletRequest request){
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return OfferMessageResult.error("Missing LoginUser header", "FAIL");
        }
        log.info("OfferController : downloadMedia() ");
        String allowedFormat = ".doc,.docx,.pdf";

        String suffix = fileName.substring(fileName.lastIndexOf("."), fileName.length());
        if (!allowedFormat.contains(suffix.trim().toLowerCase())) {
            log.info("Unsupported format: {}, {} are supported only", suffix, allowedFormat);
            return OfferMessageResult.error("Unsupported format: "+ suffix+ allowedFormat+ " are supported only");
        }

        String mediaURL = storageService.getMediaURL(fileName);
        return OfferMessageResult.dataFound(mediaURL);

    }

    @PutMapping("/{id}/edit")
    public OfferMessageResult editOfferLetter(@PathVariable long id,
                                              @RequestBody CreateOfferDto dto,
                                              HttpServletRequest request) {
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return OfferMessageResult.error("Missing LoginUser header", "FAIL");
        }
        try {
            CreateOfferDto offer = offerService.editOfferLetter(dto, id , loginUser);
            if (offer == null) {
                return OfferMessageResult.error("error", "Internal server error");
            }
            // return full DTO instead of just id
            return OfferMessageResult.dataFound(offer);
        } catch (Exception e) {
            return OfferMessageResult.error("error", e.getMessage());
        }
    }


//    @PutMapping("/{id}/edit")
//    public OfferMessageResult editOfferLetter(@PathVariable long id, @RequestBody CreateOfferDto dto) {
//        try {
//            CreateOfferDto offer = offerService.editOfferLetter(dto, id);
//            if (offer == null) {
//                return OfferMessageResult.error("error", "Internal server error");
//            }
//            return OfferMessageResult.dataFound(offer.getId());
//        } catch (Exception e) {
//            return OfferMessageResult.error("error", e.getMessage());
//        }
//    }

    @PostMapping("/test/salaryCalculation")
    public ResponseEntity<SalaryCalculator> testGenOfferLetter(@Valid @RequestBody SalaryInfoDto salaryInfoDto,
                                                               HttpServletRequest request) {
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        String encryptedSalary = encrypt(salaryInfoDto, PasswordConstants.ENCRYPTION_KEY.getName());
        SalaryCalculator salaryCalculator = SalaryCalculator.salaryCalculator(encryptedSalary);
        return ResponseEntity.ok(salaryCalculator);
    }

    @GetMapping("/viewOfferLetter/{id}/{password}")
    public ResponseEntity<ByteArrayResource> viewOfferLetter(@PathVariable long id,
                                                             @PathVariable String password,
                                                             HttpServletRequest request) throws Exception {
        log.info("OfferService: viewOfferLetter() for id: {}", id);
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.internalServerError()
                    .body(new ByteArrayResource("Missing LoginUser header".getBytes()));
        }
        boolean isValid = passwordService.validatePassword(password, loginUser);

        if(!isValid){
            log.error("Invalid Password : {}", isValid);
            return ResponseEntity.internalServerError()
                    .body(new ByteArrayResource("Invalid Password ".getBytes()));
        }
        if (id <= 0) {
            throw new ResourceNotFoundException("Offer", "id", String.valueOf(id));
        }

        Offer offer = offerService.getOfferById(id,loginUser);

        if (offer.getOfferFileMetadataList() == null || offer.getOfferFileMetadataList().isEmpty()) {
            throw new RuntimeException("No offer letter found for this offer.");
        }

        String requiredFileType = "pdf"; // or any input you pass

        OfferFileMetadata latestFile = offer.getOfferFileMetadataList().stream()
                .filter(f -> requiredFileType.equalsIgnoreCase(f.getFileType())) // filter by fileType
                .max(Comparator.comparingLong(OfferFileMetadata::getId))         // latest by ID
                .orElseThrow(() -> new Exception("No file found for this offer with given fileType : "+requiredFileType));


        String s3Url = latestFile.getUrl();

        if (s3Url == null || s3Url.isEmpty()) {
            throw new RuntimeException("Offer letter URL is missing.");
        }

        try {
            // Step 1: Download encrypted file from S3
            File encryptedFile = storageService.downloadFileFromUrl(s3Url); // Downloads file to temp path
            byte[] encryptedBytes = Files.readAllBytes(encryptedFile.toPath());

            // Step 2: Decrypt the content using the shared AES key
            SecretKey secretKey = PDFEncryptionUtil.getAESKeyFromBase64(AES_SECRET_KEY);
            byte[] decryptedPdfBytes = PDFEncryptionUtil.decrypt(encryptedBytes, secretKey);

            // Step 3: Stream the decrypted PDF to user
            ByteArrayResource resource = new ByteArrayResource(decryptedPdfBytes);
            auditLogService.logAction(
                    id,
                    null,
                    AuditActionType.VIEWED,
                    loginUser,
                    "Offer Viewed for candidate: " + offer.getName(),
                    offer.getStatus(),
                    offer.getStatus(),
                    ""
            );
            return ResponseEntity.ok()
                    .contentLength(decryptedPdfBytes.length)
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + latestFile.getFileName().replace("encrypted_", "") + "\"")
                    .body(resource);

        } catch (AEADBadTagException e) {
            log.error("Decryption failed due to authentication tag error (likely corrupted or invalid input): {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ByteArrayResource("Invalid or corrupted offer letter.".getBytes()));
        }
        catch (Exception e) {
            log.error("Failed to load offer letter: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new ByteArrayResource("Error processing offer letter".getBytes()));
        }
    }

    @GetMapping("/downloadOfferLetter/{id}/{password}")
    public ResponseEntity<InputStreamResource> downloadOfferLetter(@PathVariable long id,
                                                                   @PathVariable String password,
                                                                   HttpServletRequest request) {
        log.info("OfferService: downloadOfferLetter() for id: {}", id);
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.internalServerError()
                    .body(new InputStreamResource(new ByteArrayInputStream("Missing LoginUser header".getBytes(StandardCharsets.UTF_8))));
        }
        boolean isValid = passwordService.validatePassword(password , loginUser);

        if (!isValid) {
            log.error("Invalid Password : {}", isValid);
            throw new RuntimeException("Invalid Password .");
        }
        if (id <= 0) {
            throw new ResourceNotFoundException("Offer", "id", String.valueOf(id));
        }

        Offer offer = offerService.getOfferById(id, loginUser);

        if (offer.getOfferFileMetadataList() == null || offer.getOfferFileMetadataList().isEmpty()) {
            throw new RuntimeException("No offer letter found for this offer.");
        }

        String requiredFileType = "pdf"; // or any input you pass

        OfferFileMetadata latestFile = offer.getOfferFileMetadataList().stream()
                .filter(f -> requiredFileType.equalsIgnoreCase(f.getFileType())) // filter by fileType
                .max(Comparator.comparingLong(OfferFileMetadata::getId))         // latest by ID
                .orElseThrow(() -> new RuntimeException("No file found for this offer with given fileType"));

        String s3Url = latestFile.getUrl();

        if (s3Url == null || s3Url.isEmpty()) {
            throw new RuntimeException("Offer letter URL is missing.");
        }

        try {
            // Step 1: Download encrypted file from S3
            File encryptedFile = storageService.downloadFileFromUrl(s3Url); // Downloads file to temp path
            byte[] encryptedBytes = Files.readAllBytes(encryptedFile.toPath());

            // Step 2: Decrypt the content using the shared AES key
            SecretKey secretKey = PDFEncryptionUtil.getAESKeyFromBase64(AES_SECRET_KEY);
            byte[] decryptedPdfBytes = PDFEncryptionUtil.decrypt(encryptedBytes, secretKey);

            // Step 3: Create InputStreamResource for response
            InputStreamResource resource = new InputStreamResource(new ByteArrayInputStream(decryptedPdfBytes));
            auditLogService.logAction(
                    id,
                    null,
                    AuditActionType.DOWNLOADED,
                    loginUser,
                    "Offer Downloaded for candidate: " + offer.getName(),
                    offer.getStatus(),
                    offer.getStatus(),
                    ""
            );
            return ResponseEntity.ok()
                    .contentLength(decryptedPdfBytes.length)
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + latestFile.getFileName().replace("encrypted_", "") + "\"")
                    .body(resource);



        } catch (AEADBadTagException e) {
            log.error("Decryption failed due to authentication tag error (likely corrupted or invalid input): {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new InputStreamResource(new ByteArrayInputStream("Invalid or corrupted offer letter.".getBytes(StandardCharsets.UTF_8))));
        } catch (Exception e) {
            log.error("Failed to download offer letter: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new InputStreamResource(new ByteArrayInputStream("Failed to download offer letter.".getBytes(StandardCharsets.UTF_8))));
        }
    }

//requirements changes
@GetMapping("/audit")
public Page<AuditLog> getAuditLogs(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
) {
    return auditLogService.getAuditLogs(page, size);
}



    @GetMapping("/downloadOfferLetterDoc/{id}/{password}")
    public ResponseEntity<InputStreamResource> downloadOfferLetterDoc(@PathVariable long id,
                                                                      @PathVariable String password,HttpServletRequest request
    ) throws Exception {
        log.info("OfferService: downloadOfferLetterDoc() for id: {}", id);
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.internalServerError()
                    .body(new InputStreamResource(new ByteArrayInputStream("Missing LoginUser header".getBytes(StandardCharsets.UTF_8))));
        }
        boolean isValid = passwordService.validatePassword(password, loginUser);

        if (!isValid) {
            log.error("Invalid Password : {}", isValid);
            throw new RuntimeException("Invalid Password .");
        }
        if (id <= 0) {
            throw new ResourceNotFoundException("Offer", "id", String.valueOf(id));
        }
        Offer offer = offerService.getOfferById(id,loginUser);
/*
        if (offer.getOfferFileMetadataList() == null || offer.getOfferFileMetadataList().isEmpty()) {
            throw new RuntimeException("No offer letter found for this offer.");
        }
        OfferFileMetadata latestFile = offer.getOfferFileMetadataList().get(offer.getOfferFileMetadataList().size() - 1);
*/

        String requiredFileType = "docx"; // or any input you pass

        OfferFileMetadata latestFile = offer.getOfferFileMetadataList().stream()
                .filter(f -> requiredFileType.equalsIgnoreCase(f.getFileType())) // filter by fileType
                .max(Comparator.comparingLong(OfferFileMetadata::getId))         // latest by ID
                .orElseThrow(() -> new Exception("No file found for this offer with given fileType : "+requiredFileType));

        String s3Url = latestFile.getUrl();

        if (s3Url == null || s3Url.isEmpty()) {
            throw new RuntimeException("Offer letter URL is missing.");
        }

        try {
            // Step 1: Download encrypted file from S3
            File encryptedFile = storageService.downloadFileFromUrl(s3Url); // Downloads file to temp path
            byte[] encryptedBytes = Files.readAllBytes(encryptedFile.toPath());

            // Step 2: Decrypt the content using the shared AES key
            SecretKey secretKey = PDFEncryptionUtil.getAESKeyFromBase64(AES_SECRET_KEY);
            byte[] decryptedPdfBytes = PDFEncryptionUtil.decrypt(encryptedBytes, secretKey);

            // Step 3: Create InputStreamResource for response
            InputStreamResource resource = new InputStreamResource(new ByteArrayInputStream(decryptedPdfBytes));

//            return ResponseEntity.ok()
//                    .contentLength(decryptedPdfBytes.length)
//                    .contentType(MediaType.APPLICATION_PDF)
//                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + latestFile.getFileName().replace("encrypted_", "") + "\"")
//                    .body(resource);
            auditLogService.logAction(
                    id,
                    null,
                    AuditActionType.DOWNLOADED,
                    loginUser,
                    "Offer Downloaded for candidate: " + offer.getName(),
                    offer.getStatus(),
                    offer.getStatus(),
                    ""
            );

            return ResponseEntity.ok()
                    .contentLength(decryptedPdfBytes.length)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\""
                            + latestFile.getFileName().replace("encrypted_", "") + "\"")
                    .body(resource);

        } catch (AEADBadTagException e) {
            log.error("Decryption failed due to authentication tag error (likely corrupted or invalid input): {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new InputStreamResource(new ByteArrayInputStream("Invalid or corrupted offer letter.".getBytes(StandardCharsets.UTF_8))));
        } catch (Exception e) {
            log.error("Failed to download offer letter: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new InputStreamResource(new ByteArrayInputStream("Failed to download offer letter.".getBytes(StandardCharsets.UTF_8))));
        }
    }

}
