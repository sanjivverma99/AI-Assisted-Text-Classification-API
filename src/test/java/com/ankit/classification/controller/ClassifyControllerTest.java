package com.ankit.classification;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End-to-end API tests through MockMvc.
 * ai.api-key is forced empty so tests always use the keyword fallback
 * and never call a real AI provider.
 */
@SpringBootTest(properties = "ai.api-key=")
@AutoConfigureMockMvc
class ClassifyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthReturnsOk() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void complaintExampleReturnsComplaint() throws Exception {
        mockMvc.perform(post("/api/classify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"My order arrived damaged and nobody replied to my mail\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Complaint"));
    }

    @Test
    void queryExampleReturnsQuery() throws Exception {
        mockMvc.perform(post("/api/classify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"What are your delivery charges for Kolkata?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Query"));
    }

    @Test
    void missingTextReturns400() throws Exception {
        mockMvc.perform(post("/api/classify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void invalidJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/classify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("notjson"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownRouteReturns404() throws Exception {
        mockMvc.perform(get("/nope"))
                .andExpect(status().isNotFound());
    }
}
