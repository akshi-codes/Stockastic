package com.stockastic.identity.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.controller.IdentityScaffoldController;
import com.stockastic.identity.dto.response.IdentityScaffoldResponse;
import com.stockastic.identity.exception.GlobalExceptionHandler;
import com.stockastic.identity.service.IdentityScaffoldService;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RestContractTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        IdentityScaffoldService service = org.mockito.Mockito.mock(IdentityScaffoldService.class);
        when(service.create(any())).thenReturn(
                new IdentityScaffoldResponse(UUID.randomUUID(), "Example", "SCAFFOLD_ONLY"));
        ObjectMapper objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
        mockMvc = MockMvcBuilders.standaloneSetup(new IdentityScaffoldController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    @Test
    void validationErrorsUseStableEnvelopeAndPropagateCorrelationId() throws Exception {
        mockMvc.perform(post("/api/v1/identity/scaffold")
                        .header(CorrelationIdFilter.HEADER_NAME, "a04b1c9a-0adc-4c18-9fd0-1f7b61b52ca7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string(CorrelationIdFilter.HEADER_NAME, "a04b1c9a-0adc-4c18-9fd0-1f7b61b52ca7"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.path").value("/api/v1/identity/scaffold"))
                .andExpect(jsonPath("$.correlationId").value("a04b1c9a-0adc-4c18-9fd0-1f7b61b52ca7"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("displayName"));
    }

    @Test
    void unknownFieldsAreRejectedAsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/identity/scaffold")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Example\",\"id\":\"server-owned\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.path").value("/api/v1/identity/scaffold"))
                .andExpect(jsonPath("$.correlationId").isNotEmpty());
    }

    @Test
    void validDtoProducesResponseAndGeneratedCorrelationId() throws Exception {
        mockMvc.perform(post("/api/v1/identity/scaffold")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Example\"}"))
                .andExpect(status().isOk())
                .andExpect(header().exists(CorrelationIdFilter.HEADER_NAME))
                .andExpect(jsonPath("$.displayName").value("Example"))
                .andExpect(jsonPath("$.status").value("SCAFFOLD_ONLY"));
    }
}
