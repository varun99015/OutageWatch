package com.outagewatch.subscriber.controller;

import com.outagewatch.subscriber.config.SecurityConfig;
import com.outagewatch.subscriber.dto.UserResponse;
import com.outagewatch.subscriber.exception.GlobalExceptionHandler;
import com.outagewatch.subscriber.service.AuthService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SubscriberController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class SubscriberControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @Test
    void getSubscriber_Found() throws Exception {
        UUID id = UUID.randomUUID();
        UserResponse response = new UserResponse(id, "resident@example.com", "Koramangala");

        when(authService.getUser(id)).thenReturn(response);

        mockMvc.perform(get("/subscribers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.email").value("resident@example.com"))
                .andExpect(jsonPath("$.area").value("Koramangala"));
    }

    @Test
    void getSubscriber_NotFound_Returns404() throws Exception {
        UUID id = UUID.randomUUID();

        when(authService.getUser(id)).thenThrow(new EntityNotFoundException("User not found: " + id));

        mockMvc.perform(get("/subscribers/{id}", id))
                .andExpect(status().isNotFound());
    }
}
