package com.reviewmetrics.exception;

import com.reviewmetrics.config.SecurityConfig;
import com.reviewmetrics.security.CustomAccessDeniedHandler;
import com.reviewmetrics.security.CustomAuthenticationEntryPoint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({SecurityConfig.class, CustomAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class, GlobalExceptionHandler.class, GlobalExceptionHandlerTest.TestExceptionController.class})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    record SampleRequest(@NotBlank(message = "Title is required") String title) {}

    @RestController
    static class TestExceptionController {

        @PostMapping("/api/auth/validate")
        public void validate(@Valid @RequestBody SampleRequest request) {}

        @GetMapping("/api/auth/not-found")
        public void notFound() {
            throw new ResourceNotFoundException("Item not found");
        }

        @GetMapping("/api/auth/conflict")
        public void conflict() {
            throw new ConflictException("Item already exists");
        }

        @GetMapping("/api/auth/server-error")
        public void serverError() {
            throw new RuntimeException("Sensitive database password leak: secret123");
        }
    }

    @Test
    void validationErrorReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/auth/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/auth/validate"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("title"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Title is required"));
    }

    @Test
    void malformedJsonReturns400WithGenericMessage() throws Exception {
        mockMvc.perform(post("/api/auth/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid request"))
                .andExpect(jsonPath("$.path").value("/api/auth/validate"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void resourceNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/api/auth/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Item not found"))
                .andExpect(jsonPath("$.path").value("/api/auth/not-found"));
    }

    @Test
    void conflictReturns409() throws Exception {
        mockMvc.perform(get("/api/auth/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Item already exists"))
                .andExpect(jsonPath("$.path").value("/api/auth/conflict"));
    }

    @Test
    void unexpectedRuntimeExceptionReturns500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/api/auth/server-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/auth/server-error"))
                .andExpect(content().string(not(containsString("Sensitive database password leak"))))
                .andExpect(content().string(not(containsString("RuntimeException"))))
                .andExpect(content().string(not(containsString("secret123"))))
                .andExpect(content().string(not(containsString("stackTrace"))));
    }

    @Test
    void authenticationExceptionIsNotSwallowedByGlobalExceptionHandler() throws Exception {
        mockMvc.perform(get("/api/bookmarks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Unauthorized"));
    }
}
