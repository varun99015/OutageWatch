package com.outagewatch.insights.controller;

import com.outagewatch.insights.dto.OutageResponse;
import com.outagewatch.insights.entity.OutageStatus;
import com.outagewatch.insights.exception.GlobalExceptionHandler;
import com.outagewatch.insights.service.OutageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OutageController.class)
@Import(GlobalExceptionHandler.class)
class OutageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OutageService outageService;

    @Test
    void getActiveOutages_ReturnsList() throws Exception {
        OutageResponse response = new OutageResponse(
                UUID.randomUUID(),
                "Koramangala",
                "POWER",
                OutageStatus.ACTIVE,
                Instant.now(),
                null,
                Instant.now(),
                5
        );

        when(outageService.getActiveOutages(null)).thenReturn(List.of(response));

        mockMvc.perform(get("/outages/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].area").value("Koramangala"))
                .andExpect(jsonPath("$[0].type").value("POWER"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].reportCount").value(5));
    }

    @Test
    void getActiveOutages_WithAreaFilter_ReturnsFilteredList() throws Exception {
        OutageResponse response = new OutageResponse(
                UUID.randomUUID(),
                "Indiranagar",
                "WATER",
                OutageStatus.ACTIVE,
                Instant.now(),
                null,
                Instant.now(),
                6
        );

        when(outageService.getActiveOutages("Indiranagar")).thenReturn(List.of(response));

        mockMvc.perform(get("/outages/active?area=Indiranagar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].area").value("Indiranagar"));
    }
}
