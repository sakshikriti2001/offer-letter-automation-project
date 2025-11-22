package com.oit.skillportal.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oit.skillportal.constants.*;
import com.oit.skillportal.dto.*;
import com.oit.skillportal.entity.*;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.*;
import com.oit.skillportal.utility.JwtUtil;
import com.oit.skillportal.utility.PDFEncryptionUtil;
import freemarker.template.Configuration;
import freemarker.template.TemplateException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ServerErrorException;

import javax.crypto.SecretKey;
import javax.mail.MessagingException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;

import static com.oit.skillportal.utility.JwtUtil.decrypt;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.catchThrowable;
import static org.junit.Assert.*;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@TestInstance(PER_CLASS)
@Tag("UnitTest")
@DisplayName("Offer Service Unit Tests")
public class OfferServiceTest {

    @InjectMocks
    private OfferService offerService;

    private CreateOfferDto createOfferDto;
    private Password password;
    private Offer offer;

    @Mock
    private OfferRepository offerRepository;

    @Mock
    private PasswordRepository passwordRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private SendEmailService sendEmailService;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private Configuration config;

    @Mock
    private TemplateRepository templateRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private OfferFileMetadataRepository offerFileMetadataRepository;

    @Mock
    private UploadService storageService;
    @Mock
    private PasswordService passwordService;

    @Mock
    private WorkFlowStateRepository workFlowStateRepository;

    private MockedStatic<JwtUtil> jwtUtilMockedStatic;


    @BeforeAll
    void setUp() {

        offerService = new OfferService(
                offerRepository,
                passwordRepository,
                modelMapper,
                objectMapper,
                sendEmailService,
                mailSender,
                config,
                templateRepository,
                storageService,
                passwordService,
                auditLogService,
                offerFileMetadataRepository,
                "test123531@inadev.com"
        );

        createOfferDto = new CreateOfferDto();
        createOfferDto.setId(1L);
        createOfferDto.setName("Akash Tupe");
        createOfferDto.setEmail("akash.tupe@inadev.com");
        createOfferDto.setDesignation("Senior Software Engineer");
        createOfferDto.setAddress("Jalna , Maharashtra");
        createOfferDto.setSkills("PHP-Laravel");
        createOfferDto.setJoiningDate(LocalDate.of(2025, 6, 30));
        createOfferDto.setOfferDate(LocalDate.of(2025, 6, 27));
        createOfferDto.setSecret("1234");
        createOfferDto.setWorkflowId(6L);
//        createOfferDto.setWorkFlowId(6L);
        createOfferDto.setResume("resume.pdf");
        createOfferDto.setFeedbackFileUrls(Collections.singletonList("feedback.pdf"));
        createOfferDto.setPositionId("JOB00457-Senior Software Engineer");

        SalaryInfoDto salaryInfo = new SalaryInfoDto();
        salaryInfo.setCtc("599998");
        salaryInfo.setPli("40000");
        salaryInfo.setLocation("Mumbai");
        salaryInfo.setChildren(2);
        salaryInfo.setPf("Y");
        salaryInfo.setPfMax("N");
        salaryInfo.setFoodCard("yes");
        salaryInfo.setAnnualNpsAmt("104976");
        salaryInfo.setMedicalInsurance("400000");

        createOfferDto.setSalaryInfo(salaryInfo);


        AdditionalInfoDto additionalInfo = new AdditionalInfoDto();
        additionalInfo.setMinYearExperience("4");
        additionalInfo.setMaxYearExperience("5.0");
        additionalInfo.setTotalExperience("5.0");
        additionalInfo.setRevelantExperience("6.0");
        additionalInfo.setCurrentSalary("500000");
        additionalInfo.setExpectedSalary("700000");
        additionalInfo.setNegotiatedSalary("600000");
        additionalInfo.setNoticePeriod("immediate");
        additionalInfo.setCandidateException("wfh");
        additionalInfo.setRemark("good");

        createOfferDto.setAdditionalInfo(additionalInfo);

        password = new Password();
        password.setPassword("encryptedPassword");

        offer = new Offer();
        offer.setId(1L);
        offer.setName("Old Name");
    }


    @Test
    @DisplayName("Should throw exception when createOfferDto is null")
    void testCreateOffer_NullOfferDto() {
        assertThatThrownBy(() -> offerService.createOffer(null, "testUser"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Offer is null");
    }

    @Test
    @DisplayName("Should throw exception when request is null")
    void testGetOffer_NullRequest() {
        assertThatThrownBy(() -> offerService.getOffer(null, "testUser"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid request");
    }

    @Test
    @DisplayName("Should throw RuntimeException when request is null")
    void testUpdateOfferStatus_RequestNull() {
        long offerId = 1L;

        assertThatThrownBy(() -> offerService.updateOfferStatus(null, offerId,"testUser"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid request");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when offer not found")
    void testUpdateOfferStatus_OfferNotFound() {
        long offerId = 2L;

        Map<String, Object> req = new HashMap<>();
        req.put("status", "accepted");

        when(offerRepository.findById(offerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offerService.updateOfferStatus(req, offerId, "testUser"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Offer");
    }

    @Test
    @DisplayName("Should update offer status successfully")
    void testUpdateOfferStatus_Success() {
        // given
        long offerId = 3L;

        Map<String, Object> req = new HashMap<>();
        req.put("status", "rejected");

        Offer existingOffer = new Offer();
        existingOffer.setId(offerId);
        existingOffer.setStatus(OfferStatus.OFFER_INITIATED);

        when(offerRepository.findById(offerId)).thenReturn(Optional.of(existingOffer));
        when(offerRepository.save(any(Offer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        boolean result = offerService.updateOfferStatus(req, offerId , "testUser");

        // then
        assertTrue("The result should be true when status is updated successfully", result);
        assertEquals("Offer status should be updated to REJECTED", OfferStatus.REJECTED, existingOffer.getStatus());

        verify(offerRepository, times(1)).findById(offerId);
        verify(offerRepository, times(1)).save(existingOffer);
        verify(auditLogService, times(1)).logAction(
                eq(offerId),
                isNull(),
                eq(AuditActionType.STATUSCHANGE),
                eq("testUser"),
                eq("Offer status change to " + OfferStatus.REJECTED),
                eq(OfferStatus.OFFER_INITIATED),
                eq(OfferStatus.REJECTED),
                isNull()
        );
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when offer not found")
    void testDeleteOffer_NotFound() {
        long offerId = 100L;

        when(offerRepository.findById(offerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offerService.deleteOffer(offerId, "testUser"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Offer")
                .hasMessageContaining("id")
                .hasMessageContaining("100");
    }
    @Test
    @DisplayName("Should delete offer and return true when offer exists")
    void testDeleteOffer_Success() {
        long offerId = 200L;

        Offer offer = new Offer();
        offer.setId(offerId);
        offer.setName("John Doe");
        offer.setStatus(OfferStatus.OFFER_INITIATED);

        when(offerRepository.findById(offerId)).thenReturn(Optional.of(offer));

        boolean result = offerService.deleteOffer(offerId, "testUser");

        verify(auditLogService, times(1)).logAction(
                eq(offerId),
                isNull(),
                eq(AuditActionType.DELETED),
                eq("testUser"),
                eq("Offer is deleted for candidate: " + offer.getName()),
                eq(offer.getStatus()),  // previous status
                isNull(),               // new status
                isNull()
        );

        verify(offerRepository).delete(offer);
        assertTrue(result);
    }
//    @Test
//    @DisplayName("Should return paginated offer DTOs successfully")
//    void testGetAllOffers_Success() throws JsonProcessingException {
//        int page = 0;
//        int pageSize = 2;
//
//        // Mock Offer entities (as they would come from DB)
//        Offer offer1 = new Offer();
//        offer1.setId(1L);
//        offer1.setSalary("Encrypted1");
//        offer1.setAdditionalInfo("{\"totalExperience\":5.0}");
//
//        Offer offer2 = new Offer();
//        offer2.setId(2L);
//        offer2.setSalary("Encrypted2");
//        offer2.setAdditionalInfo("{\"totalExperience\":3.0}");
//
//        List<Offer> offers = Arrays.asList(offer1, offer2);
//        Page<Offer> offerPage = new PageImpl<>(offers);
//
//        // Mock DTOs returned by ModelMapper
//        CreateOfferDto dto1 = new CreateOfferDto();
//        dto1.setId(1L);
//        dto1.setSalary("Encrypted1");
//
//        CreateOfferDto dto2 = new CreateOfferDto();
//        dto2.setId(2L);
//        dto2.setSalary("Encrypted2");
//
//        // Mock deserialized AdditionalInfoDto
//        AdditionalInfoDto info1 = new AdditionalInfoDto();
//        info1.setTotalExperience("5.0");
//
//        AdditionalInfoDto info2 = new AdditionalInfoDto();
//        info2.setTotalExperience("3.0");
//
//        // Mock repository and mapper behavior
//        when(offerRepository.findAll(PageRequest.of(page, pageSize))).thenReturn(offerPage);
//        when(modelMapper.map(offer1, CreateOfferDto.class)).thenReturn(dto1);
//        when(modelMapper.map(offer2, CreateOfferDto.class)).thenReturn(dto2);
//        when(objectMapper.readValue(offer1.getAdditionalInfo(), AdditionalInfoDto.class)).thenReturn(info1);
//        when(objectMapper.readValue(offer2.getAdditionalInfo(), AdditionalInfoDto.class)).thenReturn(info2);
//
//        // Call the service
//        PaginatedResponse<CreateOfferDto> response =
//                offerService.getAllOffers(null, null, page, pageSize, "testUser");
//
//        // Verify results
//        assertNotNull(response);
//        assertEquals(2, response.getResult().size());
//        assertEquals(2, response.getTotal());
//        assertEquals("5.0", response.getResult().get(0).getAdditionalInfo().getTotalExperience(), "0");
//        assertEquals("3.0", response.getResult().get(1).getAdditionalInfo().getTotalExperience(), "0.0");
//
//    }


    @Test
    @DisplayName("Should handle JSON parsing failure gracefully")
    void testGetAllOffers_JsonParsingFailure() throws JsonProcessingException {
        int page = 0;
        int pageSize = 1;

        Offer offer = new Offer();
        offer.setId(1L);
        offer.setSalary("Encrypted1");
        offer.setAdditionalInfo("invalid-json");

        List<Offer> offers = List.of(offer);
        Page<Offer> offerPage = new PageImpl<>(offers);

        CreateOfferDto dto = new CreateOfferDto();
        dto.setId(1L);
        dto.setSalary("Encrypted1");

        when(offerRepository.findAll(PageRequest.of(page, pageSize))).thenReturn(offerPage);
        when(modelMapper.map(offer, CreateOfferDto.class)).thenReturn(dto);
        when(objectMapper.readValue(anyString(), eq(AdditionalInfoDto.class)))
                .thenThrow(new JsonProcessingException("error") {
                });

        PaginatedResponse<CreateOfferDto> response = offerService.getAllOffers(null, null, page, pageSize , "testUser");

        assertNotNull(response);
        assertEquals(1, response.getResult().size());
        assertNull(response.getResult().get(0).getAdditionalInfo()); // gracefully skipped
    }

    @Test
    @DisplayName("Should return empty data list when no offers found")
    void testGetAllOffers_EmptyResult() {
        int page = 0;
        int pageSize = 5;

        Page<Offer> offerPage = new PageImpl<>(Collections.emptyList());

        when(offerRepository.findAll(PageRequest.of(page, pageSize))).thenReturn(offerPage);

        PaginatedResponse<CreateOfferDto> response = offerService.getAllOffers(null, null, page, pageSize , "testUser");

        assertNotNull(response);
        assertEquals(0, response.getResult().size());
        assertEquals(0, response.getTotal());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when offer not found")
    void testAbortOffer_OfferNotFound() {
        long id = 1L;
        Map<String, Object> req = Map.of("abort_reason", "Candidate declined");

        when(offerRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offerService.abortOffer(req, id , "testUser"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Offer")
                .hasMessageContaining("id");
    }

    @Test
    @DisplayName("Should abort offer successfully without sending email")
    void testAbortOffer_Success() {
        long id = 2L;

        Offer offer = new Offer();
        offer.setId(id);
        offer.setEmail("candidate@example.com");
        offer.setName("John Doe");
        offer.setStatus(OfferStatus.OFFER_INITIATED);

        Map<String, Object> req = new HashMap<>();
        req.put("abort_reason", "Candidate declined");

        when(offerRepository.findById(id)).thenReturn(Optional.of(offer));
        when(offerRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        boolean result = offerService.abortOffer(req, id, "testUser");

        // Assert
        assertTrue(result);
        assertEquals(OfferStatus.ABORTED, offer.getStatus());
        assertEquals("Candidate declined", offer.getAbortReason());

        // Verify audit log
        verify(auditLogService, times(1)).logAction(
                eq(id),
                isNull(),
                eq(AuditActionType.STATUSCHANGE),
                eq("testUser"),
                eq("Offer aborted for candidate: " + offer.getName()),
                eq(OfferStatus.OFFER_INITIATED),   // previous status
                eq(OfferStatus.ABORTED),         // new status
                eq("Candidate declined")         // abort reason
        );
    }



    @Test
    @DisplayName("Should throw ServerErrorException on unexpected failure")
    void testAbortOffer_ServerError() {
        long id = 3L;
        Map<String, Object> req = new HashMap<>();
        req.put("abort_reason", "Declined");

        when(offerRepository.findById(id)).thenThrow(new ServerErrorException("Internal server error"));

        assertThatThrownBy(() -> offerService.abortOffer(req, id, "testUser"))
                .isInstanceOf(ServerErrorException.class)
                .hasMessageContaining("Internal server error");
    }

    @Test
    @DisplayName("Should throw exception when offerDto is null for editOfferLetter")
    void testEditOfferLetter_NullOfferDto() {
        long offerId = 1L;
        // Mock: Offer exists in repo, so it passes the first check and then tests the offerDto==null logic
        when(offerRepository.findById(offerId)).thenReturn(Optional.of(offer));

        assertThatThrownBy(() -> offerService.editOfferLetter(null, offerId ,"testUser"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Offer is null");
    }

    @Test
    @DisplayName("Should throw exception when offer not found by ID")
    void testEditOfferLetter_OfferNotFound() {
        when(offerRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offerService.editOfferLetter(createOfferDto, 1L , "testUser"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Offer is not found with Offer Id : 1");
    }
//    @Test
//    @DisplayName("Should return offer details successfully for valid request and password")
//    void testGetOffer_Success() throws Exception {
//        // Arrange
//        long offerId = 42L;
//        String password = "myPassword";
//        String encryptedSalary = "encryptedSalaryValue";
//        String decryptedSalaryJson = "{\"ctc\":\"1000000\",\"pli\":\"50000\",\"location\":\"NY\"}";
//        String additionalInfoJson = "{\"totalExperience\":\"5\"}";
//
//        // Prepare request map
//        Map<String, Object> req = new HashMap<>();
//        req.put("id", offerId);
//        req.put("password", password);
//
//        Offer offer = new Offer();
//        offer.setId(offerId);
//        offer.setSalary(encryptedSalary);
//        offer.setAdditionalInfo(additionalInfoJson);
//
//        // Correct stubbing with actual loginUser
//        when(passwordService.validatePassword(password, "testUser")).thenReturn(true);
//
//        // Mock repo
//        when(offerRepository.findById(offerId)).thenReturn(Optional.of(offer));
//
//        // Mock ModelMapper
//        CreateOfferDto mappedDto = new CreateOfferDto();
//        mappedDto.setId(offerId);
//        when(modelMapper.map(offer, CreateOfferDto.class)).thenReturn(mappedDto);
//
//        // Mock JwtUtil.decrypt
//        try (MockedStatic<JwtUtil> jwtUtilStatic = mockStatic(JwtUtil.class)) {
//            jwtUtilStatic.when(() -> JwtUtil.decrypt(encryptedSalary, PasswordConstants.ENCRYPTION_KEY.getName()))
//                    .thenReturn(decryptedSalaryJson);
//
//            // Mock objectMapper.readValue for additional info
//            AdditionalInfoDto additionalInfo = new AdditionalInfoDto();
//            additionalInfo.setTotalExperience("5.0");
//            when(objectMapper.readValue(additionalInfoJson, AdditionalInfoDto.class)).thenReturn(additionalInfo);
//
//            // Act
//            CreateOfferDto result = offerService.getOffer(req, "testUser");
//
//            // Assert
//            assertNotNull(result);
//            assertEquals(offerId, result.getId());
//            assertNotNull(result.getSalaryInfo());
//            assertEquals("1000000", result.getSalaryInfo().getCtc());
//            assertEquals("50000", result.getSalaryInfo().getPli());
//            assertNotNull(result.getAdditionalInfo());
//            assertEquals("5.0", result.getAdditionalInfo().getTotalExperience(), 0.0);
//
//
//            verify(passwordService).validatePassword(password, "testUser");
//            verify(offerRepository).findById(offerId);
//            verify(modelMapper).map(offer, CreateOfferDto.class);
//            verify(objectMapper).readValue(additionalInfoJson, AdditionalInfoDto.class);
//        }
//    }


    @Test
    @DisplayName("Should throw exception when request map is null")
    void testGetOffer_RequestNull() {
        assertThatThrownBy(() -> offerService.getOffer(null , "testUser"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid request");
    }



    @Test
    @DisplayName("Should throw exception when password is invalid")
    void testGetOffer_InvalidPassword() {
        Map<String, Object> req = new HashMap<>();
        req.put("id", 1L);
        req.put("password", "wrongpass");

        lenient().when(passwordService.validatePassword("wrongpass","testId")).thenReturn(false);

        assertThatThrownBy(() -> offerService.getOffer(req, "testUser"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid Password.");
    }

    @Test
    @DisplayName("Should edit offer letter successfully and persist related metadata")
    void testEditOfferLetter_Success() throws Exception {
        long offerId = 1L;

        // Arrange - existing offer
        Offer existingOffer = new Offer();
        existingOffer.setId(offerId);
        existingOffer.setVersion(1);
        existingOffer.setStatus(OfferStatus.OFFER_INITIATED);
        existingOffer.setOfferFileMetadataList(new ArrayList<>());

        // Create DTO
        CreateOfferDto offerDto = new CreateOfferDto();
        offerDto.setId(offerId);
        offerDto.setName("Test User");
        offerDto.setEmail("test.user@example.com");
        offerDto.setAddress("123 Main Street");
        offerDto.setOfferDate(LocalDate.of(2025, 6, 30));
        offerDto.setJoiningDate(LocalDate.of(2025, 7, 10));
        offerDto.setSkills("Java");
        offerDto.setPositionId("POS123");
        offerDto.setDesignation("Engineer");
        offerDto.setAbortReason(null);
        offerDto.setResume("/tmp/test_resume.pdf");
        offerDto.setFeedbackFileUrls(Collections.singletonList("/tmp/feedback.pdf"));
        offerDto.setSecret("mySecret");
        offerDto.setCreatedBy("adminUser");

        SalaryInfoDto salaryInfo = new SalaryInfoDto();
        salaryInfo.setCtc("1000000");
        salaryInfo.setPli("50000");
        salaryInfo.setBonus("10000");
        offerDto.setSalaryInfo(salaryInfo);

        AdditionalInfoDto additionalInfo = new AdditionalInfoDto();
        additionalInfo.setTotalExperience("5.2");
        offerDto.setAdditionalInfo(additionalInfo);

        // Password in repo
        Password password = new Password();
        password.setPassword("encryptedPassword");
        String encKey = PasswordConstants.ENCRYPTION_KEY.getName();


    }
}
