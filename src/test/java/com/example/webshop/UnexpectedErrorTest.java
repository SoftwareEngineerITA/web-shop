package com.example.webshop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** A bug nobody foresaw must reach the client as a generic 500 that reveals nothing. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(UnexpectedErrorTest.FailingController.class)
class UnexpectedErrorTest {

    /** Test-only endpoint that fails the way an unforeseen bug would. */
    @RestController
    static class FailingController {

        @GetMapping("/test/unexpected")
        String fail() {
            throw new IllegalStateException("secret internal detail");
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unexpectedExceptionBecomesAGenericProblemDetail() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
                .andExpect(jsonPath("$.instance").value("/test/unexpected"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString())
                .doesNotContain("secret internal detail", "IllegalStateException", "UnexpectedErrorTest", "\tat ");
    }
}
