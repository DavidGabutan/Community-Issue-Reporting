package edu.cit.gabutan.report;

import edu.cit.gabutan.GlobalExceptionHandler;
import edu.cit.gabutan.common.error.ExternalServiceException;
import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.config.JwtAuthenticationFilter;
import edu.cit.gabutan.config.SecurityConfig;
import edu.cit.gabutan.report.dto.CreateReportResponse;
import edu.cit.gabutan.report.dto.UpdateReportStatusResponse;
import edu.cit.gabutan.report.entity.ReportStatus;
import edu.cit.gabutan.report.service.ProgressPhotoService;
import edu.cit.gabutan.report.service.ReportPhotoService;
import edu.cit.gabutan.report.service.ReportService;
import edu.cit.gabutan.user.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = edu.cit.gabutan.report.controller.ReportController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, JwtAuthenticationFilter.class})
class ReportHardeningControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private ReportPhotoService reportPhotoService;

    @MockitoBean
    private ProgressPhotoService progressPhotoService;

    // The real JWT filter is retained; the service is mocked because these
    // tests authenticate through Spring Security's @WithMockUser support.
    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser(username = "resident@example.com", roles = "RESIDENT")
    void createReport_validRequest_returns201() throws Exception {
        given(reportService.createReport(eq("resident@example.com"), any()))
                .willReturn(new CreateReportResponse(
                        101L,
                        "CIR-HARDENING-101",
                        "Blocked drainage",
                        "Clogged Drainage / Flooding",
                        ReportStatus.SUBMITTED,
                        LocalDateTime.parse("2026-12-15T10:00:00"),
                        "Report submitted successfully."));

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": 1,
                                  "title": "Blocked drainage",
                                  "description": "Water is not flowing through the drainage canal.",
                                  "latitude": 10.2944,
                                  "longitude": 123.8811,
                                  "addressText": "Cebu City"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    @WithMockUser(username = "resident@example.com", roles = "RESIDENT")
    void createReport_missingTitle_returns400() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": 1,
                                  "title": "   ",
                                  "description": "Valid description",
                                  "latitude": 10.2944,
                                  "longitude": 123.8811,
                                  "addressText": "Cebu City"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Report title is required."));
    }

    @Test
    void getMyReports_withoutToken_returns401Json() throws Exception {
        mockMvc.perform(get("/api/reports/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication is required."));
    }

    @Test
    @WithMockUser(username = "resident-two@example.com", roles = "RESIDENT")
    void getReport_ownedByAnotherResident_returns403() throws Exception {
        given(reportService.getReportDetailsForStaff("resident-two@example.com", 77L))
                .willThrow(new AccessDeniedException("private record"));

        mockMvc.perform(get("/api/reports/77"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value(
                        "You are not authorized to perform this action."));
    }

    @Test
    @WithMockUser(username = "barangay@example.com", roles = "BARANGAY_PERSONNEL")
    void getReport_missingRecord_returns404() throws Exception {
        given(reportService.getReportDetailsForStaff("barangay@example.com", 999L))
                .willThrow(new ResourceNotFoundException("Report not found."));

        mockMvc.perform(get("/api/reports/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Report not found."));
    }

    @Test
    @WithMockUser(username = "resident@example.com", roles = "RESIDENT")
    void createReport_externalStorageFailure_returns503WithoutDetails() throws Exception {
        given(reportService.createReport(eq("resident@example.com"), any()))
                .willThrow(new ExternalServiceException("Supabase internal connection details"));

        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": 1,
                                  "title": "Blocked drainage",
                                  "description": "Water is not flowing.",
                                  "latitude": 10.2944,
                                  "longitude": 123.8811,
                                  "addressText": "Cebu City"
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(
                        "A connected service is temporarily unavailable. Please try again."));
    }

    @Test
    @WithMockUser(username = "resident@example.com", roles = "RESIDENT")
    void updateReportStatus_invalidEnum_returns400() throws Exception {
        mockMvc.perform(put("/api/reports/101/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "NOT_A_REAL_STATUS", "remarks": "Bad status" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(username = "resident@example.com", roles = "RESIDENT")
    void unknownApiRoute_returns404Json() throws Exception {
        mockMvc.perform(get("/api/not-a-real-endpoint"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "resident@example.com", roles = "RESIDENT")
    void assignReport_asResident_returns403() throws Exception {
        given(reportService.assignReport(eq("resident@example.com"), eq(101L), any()))
                .willThrow(new AccessDeniedException("Residents cannot assign reports."));

        mockMvc.perform(put("/api/reports/101/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maintenancePersonnelId\":7}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "maintenance@example.com", roles = "MAINTENANCE_PERSONNEL")
    void updateReportStatus_validRequest_returns200() throws Exception {
        given(reportService.updateReportStatus(eq("maintenance@example.com"), eq(101L), any()))
                .willReturn(new UpdateReportStatusResponse(
                        101L,
                        "CIR-HARDENING-101",
                        ReportStatus.ASSIGNED,
                        ReportStatus.IN_PROGRESS,
                        "Test Maintenance Staff",
                        "Work has started.",
                        LocalDateTime.parse("2026-12-15T10:10:00"),
                        "Report status updated successfully."));

        mockMvc.perform(put("/api/reports/101/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "IN_PROGRESS", "remarks": "Work has started." }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newStatus").value("IN_PROGRESS"));
    }
}
