package com.outagewatch.report.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.outagewatch.report.dto.CreateReportRequest;
import com.outagewatch.report.dto.ReportResponse;
import com.outagewatch.report.entity.ReportType;
import com.outagewatch.report.exception.GlobalExceptionHandler;
import com.outagewatch.report.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReportController.class)
@Import(GlobalExceptionHandler.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ReportService reportService;

    @Test
    void submitReport_ValidPayload_ReturnsCreated() throws Exception {
        UUID reporterId = UUID.randomUUID();
        CreateReportRequest request = new CreateReportRequest(
                reporterId,
                ReportType.POWER,
                "Koramangala",
                Instant.now()
        );

        ReportResponse response = new ReportResponse(
                UUID.randomUUID(),
                reporterId,
                ReportType.POWER,
                "Koramangala",
                Instant.now(),
                true
        );

        when(reportService.createReport(any(CreateReportRequest.class))).thenReturn(response);

        mockMvc.perform(post("/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.area").value("Koramangala"))
                .andExpect(jsonPath("$.type").value("POWER"));
    }

    @Test
    void submitReport_MissingArea_ReturnsBadRequest() throws Exception {
        CreateReportRequest request = new CreateReportRequest(
                UUID.randomUUID(),
                ReportType.POWER,
                "", // Blank area
                Instant.now()
        );

        mockMvc.perform(post("/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listReports_ReturnsOk() throws Exception {
        ReportResponse response = new ReportResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                ReportType.WATER,
                "Indiranagar",
                Instant.now(),
                false
        );

        when(reportService.getAllReports(any())).thenReturn(List.of(response));

        mockMvc.perform(get("/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].area").value("Indiranagar"));
    }
}
