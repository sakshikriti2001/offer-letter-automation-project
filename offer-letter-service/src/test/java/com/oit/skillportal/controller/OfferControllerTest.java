package com.oit.skillportal.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oit.skillportal.config.TestSecurityConfig;
import com.oit.skillportal.dto.CreateOfferDto;
import com.oit.skillportal.dto.PasswordDto;
import com.oit.skillportal.dto.UpdateOfferDto;
import com.oit.skillportal.entity.Offer;
import com.oit.skillportal.entity.OfferFileMetadata;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.service.AuditLogService;
import com.oit.skillportal.service.OfferService;
import com.oit.skillportal.service.PasswordService;
import com.oit.skillportal.service.UploadService;
import com.oit.skillportal.utility.PDFEncryptionUtil;
import lombok.extern.slf4j.Slf4j;
import org.hamcrest.core.IsNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(TestSecurityConfig.class)
@WebMvcTest(OfferController.class)
@Tag("IntegrationTest")
@DisplayName("Offer Service Integration Tests")
@Slf4j
public class OfferControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OfferService offerService;

    @MockBean
    private UploadService storageService;
    @MockBean
    private PasswordService passwordService;
    @MockBean private AuditLogService auditLogService;

    private CreateOfferDto createOfferDto;

    private String createOfferJson;
    private String updateOfferjson;
    private static final String AES_SECRET_KEY = "base64EncodedSecretKey==";

    @BeforeEach
    void setUp() {

        updateOfferjson = "{\n" +
                "    \"name\": \"Aakash\",\n" +
                "    \"email\": \"akash.tupe@inadev.com\",\n" +
                "    \"designation\": \"Software Engineer\",\n" +
                "    \"address\": \"Mastagad, Jalna\",\n" +
                "    \"skills\": \"Java\",\n" +
                "    \"joining_date\": \"2025-06-10\",\n" +
                "    \"offer_date\": \"2025-06-08\",\n" +
                "    \"resume\": \"1749534593195-Gunjan_Jain.pdf\",\n" +
                "    \"feedback\": \"1749534600731-Gunjan_Jain.pdf\",\n" +
                "    \"position_id\": \"JOB00283-Software Engineer\",\n" +
                "    \"additional_info\": {\n" +
                "        \"min_year_experience\": 2,\n" +
                "        \"max_year_experience\": 3,\n" +
                "        \"total_experience\": \"3\",\n" +
                "        \"revelant_experience\": \"4\",\n" +
                "        \"current_salary\": \"300000\",\n" +
                "        \"expected_salary\": \"800000\",\n" +
                "        \"negotiated_salary\": \"700000\",\n" +
                "        \"notice_period\": \"immediate\",\n" +
                "        \"candidate_exception\": \"WFH\",\n" +
                "        \"remark\": \"Testing offer letter\"\n" +
                "    },\n" +
                "    \"id\": 34,\n" +
                "    \"status\": \"in_progress\"\n" +
                "}";


        createOfferJson = "{\n" +
                "    \"name\": \"Akash Tupe\",\n" +
                "    \"email\": \"akash.tupe@inadev.com\",\n" +
                "    \"designation\": \"Senior Software Engineer\",\n" +
                "    \"address\": \"Jalna , Maharashtra\",\n" +
                "    \"skills\": \"PHP-Laravel\",\n" +
                "    \"joining_date\": \"2025-06-30\",\n" +
                "    \"offer_date\": \"2025-06-27\",\n" +
                "    \"secret\": \"1234\",\n" +
                "    \"workflow_id\": 6,\n" +
                "    \"resume\": \"resume.pdf\",\n" +
                "    \"feedback\": \"feedback.pdf\",\n" +
                "    \"position_id\": \"JOB00457-Senior Software Engineer\",\n" +
                "    \"salary_info\": {\n" +
                "        \"ctc\": \"599998\",\n" +
                "        \"pli\": \"40000\",\n" +
                "        \"location\": \"Mumbai\",\n" +
                "        \"children\": 2,\n" +
                "        \"pf\": \"Y\",\n" +
                "        \"pf_max\": \"N\",\n" +
                "        \"food_card\": \"yes\",\n" +
                "        \"annual_nps_amt\": \"104976\",\n" +
                "        \"medical_insurance\": \"400000\"\n" +
                "    },\n" +
                "    \"additional_info\": {\n" +
                "        \"min_year_experience\": 4,\n" +
                "        \"max_year_experience\": 5,\n" +
                "        \"total_experience\": \"5\",\n" +
                "        \"revelant_experience\": \"6\",\n" +
                "        \"current_salary\": \"500000\",\n" +
                "        \"expected_salary\": \"700000\",\n" +
                "        \"negotiated_salary\": \"600000\",\n" +
                "        \"notice_period\": \"immediate\",\n" +
                "        \"candiate_exception\": \"wfh\",\n" +
                "        \"remark\": \"good\"\n" +
                "    }\n" +
                "}";
    }


  /*  @Test
    @DisplayName("POST /api/offer/create - Success")
    void testCreateOfferSuccess() throws Exception {
        // Given
        CreateOfferDto mockDto = new CreateOfferDto();
        mockDto.setName("Akash Tupe");

        // Mock service with 2 args (DTO + LoginUser)
        when(offerService.createOffer(any(CreateOfferDto.class), anyString()))
                .thenReturn(mockDto);

        // When & Then
        mockMvc.perform(post("/api/offer/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createOfferJson)
                        .header("LoginUser", "testUser")) // 🔹 add header
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.error", is(nullValue())))
                .andExpect(jsonPath("$.message", is("Successful")))
                .andExpect(jsonPath("$.data.name").value("Akash Tupe"));
    }*/

/*
    @Test
    @DisplayName("POST /api/offer/create - Internal Server Error")
    void testCreateOfferFailure() throws Exception {
        // Arrange
        when(offerService.createOffer(any(CreateOfferDto.class), anyString()))
                .thenReturn(null);

        // Act & Assert
        mockMvc.perform(post("/api/offer/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createOfferJson)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error", notNullValue()))
                .andExpect(jsonPath("$.message", is("error"))) // <-- corrected to match actual response
                .andExpect(jsonPath("$.data", nullValue()));
    }*/

    @Test
    @DisplayName("POST /api/offer/media - Success")
    void testUploadMediaSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "test-content".getBytes());

        when(storageService.uploadMedia(eq(".pdf"), any(MultipartFile.class)))
                .thenReturn("http://example.com/resume.pdf");

        mockMvc.perform(multipart("/api/offer/media")
                        .file(file)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error", nullValue()))
                .andExpect(jsonPath("$.message", is("Successful")))
                .andExpect(jsonPath("$.data", is("http://example.com/resume.pdf")));
    }
    @Test
    @DisplayName("POST /api/offer/media - File is missing")
    void testUploadMedia_FileMissing() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "", "application/pdf", new byte[0]);

        mockMvc.perform(multipart("/api/offer/media")
                        .file(emptyFile)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error", is("File not found.")))
                .andExpect(jsonPath("$.message", is("FAIL")))
                .andExpect(jsonPath("$.data", nullValue()));
    }


    @Test
    @DisplayName("POST /api/offer/media - Upload failed")
    void testUploadMedia_UploadFailed() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "test-content".getBytes());

        when(storageService.uploadMedia(eq(".pdf"), any(MultipartFile.class)))
                .thenReturn(""); // simulate blank upload response

        mockMvc.perform(multipart("/api/offer/media")
                        .file(file)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error", is("Error while uploading the file")))
                .andExpect(jsonPath("$.message", is("FAIL")))
                .andExpect(jsonPath("$.data", nullValue()));
    }

    @Test
    @DisplayName("POST /api/offer/get - Data Found")
    void testGetOffer_DataFound() throws Exception {
        Map<String, Object> req = Map.of("id", 1L);
        CreateOfferDto mockOffer = new CreateOfferDto();
        mockOffer.setId(1L);
        mockOffer.setName("Akash Tupe");

        // Now expect loginUser as argument
        when(offerService.getOffer(Mockito.anyMap(), anyString())).thenReturn(mockOffer);

        mockMvc.perform(post("/api/offer/get")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Successful")))
                .andExpect(jsonPath("$.data.id", is(1)))
                .andExpect(jsonPath("$.data.name", is("Akash Tupe")))
                .andExpect(jsonPath("$.error", nullValue()));
    }

    @Test
    @DisplayName("POST /api/offer/get - No Content")
    void testGetOffer_NoContent() throws Exception {
        Map<String, Object> req = Map.of("id", 2L);

        // Now expect loginUser as argument
        when(offerService.getOffer(Mockito.anyMap(), anyString())).thenReturn(null);

        mockMvc.perform(post("/api/offer/get")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("No content found")))
                .andExpect(jsonPath("$.data", nullValue()))
                .andExpect(jsonPath("$.error", nullValue()));
    }

    @Test
    @DisplayName("PUT /api/offer/status/1 - Status Updated")
    void testUpdateStatus_Success() throws Exception {
        Map<String, Object> req = Map.of("status", "ACCEPTED");

        when(offerService.updateOfferStatus(Mockito.anyMap(), eq(1L), anyString()))
                .thenReturn(true);

        mockMvc.perform(put("/api/offer/status/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Successful")))
                .andExpect(jsonPath("$.data", is(true)))
                .andExpect(jsonPath("$.error", nullValue()));
    }

    @Test
    @DisplayName("PUT /api/offer/status/1 - Update Failed")
    void testUpdateStatus_Failed() throws Exception {
        Map<String, Object> req = Map.of("status", "ACCEPTED");

        when(offerService.updateOfferStatus(Mockito.anyMap(), eq(1L), anyString()))
                .thenReturn(false);

        mockMvc.perform(put("/api/offer/status/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Status not updated.")))
                .andExpect(jsonPath("$.data", nullValue()))
                .andExpect(jsonPath("$.error", notNullValue()));
    }

    @Test
    @DisplayName("DELETE /api/offer/delete/1 - Offer Deleted")
    void testDeleteOffer_Success() throws Exception {
        when(offerService.deleteOffer(eq(1L), anyString())).thenReturn(true);

        mockMvc.perform(delete("/api/offer/delete/1")
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Successful")))
                .andExpect(jsonPath("$.data", is(true)))
                .andExpect(jsonPath("$.error", nullValue()));
    }

    @Test
    @DisplayName("DELETE /api/offer/delete/1 - Delete Failed")
    void testDeleteOffer_Failed() throws Exception {
        when(offerService.deleteOffer(eq(1L), anyString())).thenReturn(false);

        mockMvc.perform(delete("/api/offer/delete/1")
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Offer not deleted.")))
                .andExpect(jsonPath("$.data", nullValue()))
                .andExpect(jsonPath("$.error", notNullValue()));
    }

    @Test
    @DisplayName("PUT /api/offer/abort/1 - Offer Aborted")
    void testAbortOffer_Success() throws Exception {
        Map<String, Object> req = Map.of("abortReason", "Resigned");

        when(offerService.abortOffer(Mockito.anyMap(), eq(1L), anyString())).thenReturn(true);

        mockMvc.perform(put("/api/offer/abort/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Successful")))
                .andExpect(jsonPath("$.data", is(true)))
                .andExpect(jsonPath("$.error", nullValue()));
    }

    @Test
    @DisplayName("PUT /api/offer/abort/1 - Abort Failed")
    void testAbortOffer_Failed() throws Exception {
        Map<String, Object> req = Map.of("abortReason", "Candidate rejected");

        when(offerService.abortOffer(Mockito.anyMap(), eq(1L), anyString())).thenReturn(false);

        mockMvc.perform(put("/api/offer/abort/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Offer not aborted.")))
                .andExpect(jsonPath("$.data", nullValue()))
                .andExpect(jsonPath("$.error", notNullValue()));
    }


  /*  @Test
    @DisplayName("GET /api/offer/viewOfferLetter/{id}/{password} - Successful View")
    void testViewOfferLetterSuccess() throws Exception {
        long offerId = 6L;
        String password = "valid";

        // --- Mock Offer and file metadata ---
        OfferFileMetadata metadata = new OfferFileMetadata();
        metadata.setUrl("https://dummy-url.com/file.pdf");
        metadata.setFileName("encrypted_offer.pdf");

        Offer offer = new Offer();
        offer.setOfferFileMetadataList(List.of(metadata));

        // --- Mock file contents ---
        byte[] encryptedBytes = "encrypted pdf".getBytes();
        byte[] decryptedBytes = "decrypted pdf".getBytes();

        // Temporary file to simulate downloaded file
        File tempFile = File.createTempFile("pdf", ".pdf");
        tempFile.deleteOnExit(); // ensure cleanup
        Files.write(tempFile.toPath(), encryptedBytes);

        // Mock AES key
        SecretKey mockKey = Mockito.mock(SecretKey.class);

        // --- Mock services ---
        when(passwordService.validatePassword(eq(password), anyString())).thenReturn(true);
        when(offerService.getOfferById(eq(offerId), anyString())).thenReturn(offer);
        when(storageService.downloadFileFromUrl(eq(metadata.getUrl()))).thenReturn(tempFile);

        // --- Mock static PDFEncryptionUtil methods ---
        try (MockedStatic<PDFEncryptionUtil> utilities = Mockito.mockStatic(PDFEncryptionUtil.class)) {
            utilities.when(() -> PDFEncryptionUtil.getAESKeyFromBase64(anyString())).thenReturn(mockKey);
            utilities.when(() -> PDFEncryptionUtil.decrypt(any(byte[].class), eq(mockKey))).thenReturn(decryptedBytes);

            // --- Perform GET request ---
            mockMvc.perform(get("/api/offer/viewOfferLetter/{id}/{password}", offerId, password)
                            .header("LoginUser", "testUser"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"offer.pdf\""));
        }

        // Verify service calls
        verify(passwordService).validatePassword(eq(password), anyString());
        verify(offerService).getOfferById(eq(offerId), anyString());
        verify(storageService).downloadFileFromUrl(eq(metadata.getUrl()));
    }*/


//    @Test
//    @DisplayName("GET /api/offer/viewOfferLetter/{id}/{password} - Invalid ID")
//    void testViewOfferLetterInvalidId() throws Exception {
//        long invalidId = 0L;
//        String password = "valid";
//
//        // Mock password validation
//        when(passwordService.validatePassword(password, "testUser")).thenReturn(true);
//
//        // Perform request and expect 500
//        mockMvc.perform(get("/api/offer/viewOfferLetter/{id}/{password}", invalidId, password)
//                        .header("LoginUser", "testUser"))
//                .andExpect(status().isInternalServerError())
//                .andExpect(result ->
//                        assertTrue(result.getResolvedException() instanceof ResourceNotFoundException))
//                .andExpect(result ->
//                        assertEquals("Offer not found with the given input data id : 0",
//                                result.getResolvedException().getMessage()));
//    }



    @Test
    @DisplayName("GET /api/offer/viewOfferLetter/{id}/{password} - No File Metadata")
    void testViewOfferLetterNoMetadata() throws Exception {
        long offerId = 2L;
        String password = "valid";
        Offer offer = new Offer();
        offer.setOfferFileMetadataList(Collections.emptyList());
        when(passwordService.validatePassword(password,"testId")).thenReturn(true);
        when(offerService.getOfferById(eq(offerId), anyString())).thenReturn(offer);

        mockMvc.perform(get("/api/offer/viewOfferLetter/{id}/{password}", offerId,password)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/offer/viewOfferLetter/{id}/{password} - Metadata URL is null")
    void testViewOfferLetterNullUrl() throws Exception {
        long offerId = 3L;
        String password = "valid";
        OfferFileMetadata metadata = new OfferFileMetadata();
        metadata.setUrl(null);
        when(passwordService.validatePassword(password,"testId")).thenReturn(true);
        Offer offer = new Offer();
        offer.setOfferFileMetadataList(List.of(metadata));

        when(offerService.getOfferById(eq(offerId), anyString())).thenReturn(offer);

        mockMvc.perform(get("/api/offer/viewOfferLetter/{id}/{password}", offerId,password)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/offer/viewOfferLetter/{id}/{password} - File Read Error")
    void testViewOfferLetterFileReadError() throws Exception {
        long offerId = 4L;
        String password = "valid";
        OfferFileMetadata metadata = new OfferFileMetadata();
        metadata.setUrl("http://dummy-url.com/offer.pdf");

        Offer offer = new Offer();
        when(passwordService.validatePassword(password,"testId")).thenReturn(true);
        offer.setOfferFileMetadataList(List.of(metadata));

        File dummyFile = File.createTempFile("broken", ".pdf");
        dummyFile.setReadable(false);

        when(offerService.getOfferById(eq(offerId), anyString())).thenReturn(offer);
        when(storageService.downloadFileFromUrl(any())).thenReturn(dummyFile);

        mockMvc.perform(get("/api/offer/viewOfferLetter/{id}/{password}", offerId,password)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isInternalServerError());
    }


    @Test
    @DisplayName("GET /api/offer/downloadOfferLetter/{id} - Invalid ID")
    void testDownloadOfferLetterInvalidId() throws Exception {
        long invalidId = 0L;

        mockMvc.perform(get("/api/offer/downloadOfferLetter/{id}", invalidId)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/offer/downloadOfferLetter/{id}/{password} - No File Metadata")
    void testDownloadOfferLetterNoMetadata() throws Exception {
        long offerId = 1L;
        String password = "valid";
        when(passwordService.validatePassword(password,"testId")).thenReturn(true);
        Offer offer = new Offer();
        offer.setOfferFileMetadataList(Collections.emptyList());

        when(offerService.getOfferById(eq(offerId), anyString())).thenReturn(offer);

        mockMvc.perform(get("/api/offer/downloadOfferLetter/{id}/{password}", offerId, password)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/offer/downloadOfferLetter/{id}/{password} - Missing S3 URL")
    void testDownloadOfferLetterMissingUrl() throws Exception {
        long offerId = 2L;
        String password = "valid";
        OfferFileMetadata metadata = new OfferFileMetadata();
        metadata.setUrl(null); // or empty string
        metadata.setFileName("encrypted_offer.pdf");
        when(passwordService.validatePassword(password,"testId")).thenReturn(true);
        Offer offer = new Offer();
        offer.setOfferFileMetadataList(List.of(metadata));

        when(offerService.getOfferById(eq(offerId), anyString())).thenReturn(offer);

        mockMvc.perform(get("/api/offer/downloadOfferLetter/{id}/{password}", offerId, password)
                        .header("LoginUser", "testUser"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("GET /api/offer/downloadOfferLetter/{id}/{password} - Decryption Failure")
    void testDownloadOfferLetterDecryptionFailure() throws Exception {
        long offerId = 3L;
        String password = "valid";
        when(passwordService.validatePassword(password,"testId")).thenReturn(true);
        OfferFileMetadata metadata = new OfferFileMetadata();
        metadata.setUrl("https://dummy-s3-url.com/file.pdf");
        metadata.setFileName("encrypted_offer.pdf");

        Offer offer = new Offer();
        offer.setOfferFileMetadataList(List.of(metadata));

        File tempFile = File.createTempFile("test", ".pdf");
        Files.write(tempFile.toPath(), "dummy content".getBytes());

        when(offerService.getOfferById(eq(offerId), anyString())).thenReturn(offer);
        when(storageService.downloadFileFromUrl(metadata.getUrl())).thenReturn(tempFile);

        try (MockedStatic<PDFEncryptionUtil> utilities = Mockito.mockStatic(PDFEncryptionUtil.class)) {
            SecretKey mockKey = Mockito.mock(SecretKey.class);
            utilities.when(() -> PDFEncryptionUtil.getAESKeyFromBase64(Mockito.anyString())).thenReturn(mockKey);
            utilities.when(() -> PDFEncryptionUtil.decrypt(Mockito.any(), Mockito.eq(mockKey)))
                    .thenThrow(new AEADBadTagException("Invalid tag"));

            mockMvc.perform(get("/api/offer/downloadOfferLetter/{id}/{password}", offerId, password)
                            .header("LoginUser", "testUser"))
                    .andExpect(status().isInternalServerError());
        }
    }


    @Test
    @DisplayName("GET /api/offer/downloadOfferLetter/{id}/{password} - Successful Download")
    void testDownloadOfferLetterSuccess() throws Exception {
        long offerId = 4L;
        String password = "valid";

        OfferFileMetadata metadata = new OfferFileMetadata();
        metadata.setId(10L);
        metadata.setFileType("pdf");
        metadata.setUrl("https://dummy-s3-url.com/file.pdf");
        metadata.setFileName("encrypted_offer.pdf");

        Offer offer = new Offer();
        offer.setOfferFileMetadataList(List.of(metadata));

        byte[] encryptedBytes = "encrypted content".getBytes();
        byte[] decryptedBytes = "decrypted pdf content".getBytes();

        File tempFile = File.createTempFile("test", ".pdf");
        Files.write(tempFile.toPath(), encryptedBytes);

        SecretKey mockKey = Mockito.mock(SecretKey.class);

        // Make passwordService return true for the actual header value
        when(passwordService.validatePassword(password, "testUser")).thenReturn(true);

        when(offerService.getOfferById(eq(offerId), eq("testUser"))).thenReturn(offer);
        when(storageService.downloadFileFromUrl(metadata.getUrl())).thenReturn(tempFile);

        try (MockedStatic<PDFEncryptionUtil> utilities = Mockito.mockStatic(PDFEncryptionUtil.class)) {
            utilities.when(() -> PDFEncryptionUtil.getAESKeyFromBase64(Mockito.anyString())).thenReturn(mockKey);
            utilities.when(() -> PDFEncryptionUtil.decrypt(encryptedBytes, mockKey)).thenReturn(decryptedBytes);

            mockMvc.perform(get("/api/offer/downloadOfferLetter/{id}/{password}", offerId, password)
                            .header("LoginUser", "testUser"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"offer.pdf\""))
                    .andExpect(content().bytes(decryptedBytes));
        }
    }

    @Test
    @DisplayName("PUT /api/offer/{id}/edit - Successful Edit")
    void testEditOfferLetterSuccess() throws Exception {
        long offerId = 1L;

        // request body
        CreateOfferDto requestDto = new CreateOfferDto();
        requestDto.setId(offerId);
        requestDto.setName("Test User");
        requestDto.setEmail("test.user@example.com");

        // mocked service response
        CreateOfferDto responseDto = new CreateOfferDto();
        responseDto.setId(offerId);
        responseDto.setName("Test User");
        responseDto.setEmail("test.user@example.com");

        when(offerService.editOfferLetter(any(CreateOfferDto.class), eq(offerId), anyString()))
                .thenReturn(responseDto);

        mockMvc.perform(put("/api/offer/{id}/edit", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").isEmpty())
                .andExpect(jsonPath("$.message").value("Successful"))
                .andExpect(jsonPath("$.data.id").value(offerId))
                .andExpect(jsonPath("$.data.name").value("Test User"))
                .andExpect(jsonPath("$.data.email").value("test.user@example.com"));
    }

    @Test
    @DisplayName("PUT /api/offer/{id}/edit - Offer Not Found or Service Returns Null")
    void testEditOfferLetterReturnsNull() throws Exception {
        long offerId = 99L;
        CreateOfferDto requestDto = new CreateOfferDto();
        requestDto.setId(offerId);

        when(offerService.editOfferLetter(any(CreateOfferDto.class), eq(offerId), anyString())).thenReturn(null);

        mockMvc.perform(put("/api/offer/{id}/edit", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value("error"))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("PUT /api/offer/{id}/edit - Service Throws Exception")
    void testEditOfferLetterThrowsException() throws Exception {
        long offerId = 2L;
        CreateOfferDto requestDto = new CreateOfferDto();
        requestDto.setId(offerId);

        when(offerService.editOfferLetter(any(CreateOfferDto.class), eq(offerId), anyString()))
                .thenThrow(new RuntimeException("Something went wrong"));

        mockMvc.perform(put("/api/offer/{id}/edit", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto))
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value("error"))
                .andExpect(jsonPath("$.message").value("Something went wrong"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }
}


