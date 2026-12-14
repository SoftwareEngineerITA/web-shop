package com.example.webshop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

import com.example.webshop.ProductController.OrderRequest;

/**
 * The error contract: every error is an RFC 9457 problem detail (application/problem+json)
 * with a clear message and without internal details.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiErrorResponseTest {

    private static final int MAX = OrderRequest.MAX_PRODUCT_IDS;
    private static final ResultMatcher PROBLEM_JSON =
            content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);

    @Autowired
    private MockMvc mockMvc;

    private ResultActions postOrder(String json) throws Exception {
        return mockMvc.perform(post("/api/orders/total")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    // --- validation errors name the offending field -------------------------------------

    @Test
    void nullProductIdIsReportedByPosition() throws Exception {
        postOrder("{\"productIds\":[1,null]}")
                .andExpect(status().isBadRequest())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Request validation failed."))
                .andExpect(jsonPath("$.instance").value("/api/orders/total"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("productIds[1]"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be null"));
    }

    @Test
    void tooManyProductIdsAreReportedOnTheList() throws Exception {
        postOrder("{\"productIds\":[" + String.join(",", Collections.nCopies(MAX + 1, "2")) + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("productIds"))
                .andExpect(jsonPath("$.errors[0].message").value("must contain at most " + MAX + " product ids"));
    }

    @Test
    void severalViolationsAreAllReportedInAStableOrder() throws Exception {
        // MAX valid ids followed by a null: one violation on the list, one on the last element
        postOrder("{\"productIds\":[" + String.join(",", Collections.nCopies(MAX, "2")) + ",null]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[0].field").value("productIds"))
                .andExpect(jsonPath("$.errors[1].field").value("productIds[" + MAX + "]"));
    }

    // --- not found ------------------------------------------------------------------------

    @Test
    void unknownProductHasAClearMessage() throws Exception {
        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Product 99 not found"))
                .andExpect(jsonPath("$.instance").value("/api/products/99"));
    }

    @Test
    void unknownProductInsideAnOrderIsAProblemDetailToo() throws Exception {
        postOrder("{\"productIds\":[1,99]}")
                .andExpect(status().isNotFound())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.detail").value("Product 99 not found"))
                .andExpect(jsonPath("$.instance").value("/api/orders/total"));
    }

    @Test
    void unknownPathIsAProblemDetail() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Resource not found."));
    }

    // --- errors raised by Spring MVC itself ------------------------------------------------

    @Test
    void malformedJsonDoesNotLeakParserDetails() throws Exception {
        MvcResult result = postOrder("{\"productIds\":[1,")
                .andExpect(status().isBadRequest())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.detail").value("Failed to read request"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString())
                .doesNotContain("Unexpected", "Jackson", "com.fasterxml", "Exception");
    }

    @Test
    void nonNumericProductIdIsAProblemDetail() throws Exception {
        mockMvc.perform(get("/api/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void wrongMethodIsAProblemDetail() throws Exception {
        mockMvc.perform(post("/api/products"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(PROBLEM_JSON)
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void unsupportedContentTypeIsAProblemDetail() throws Exception {
        mockMvc.perform(post("/api/orders/total")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("1,3"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(PROBLEM_JSON)
                .andExpect(jsonPath("$.status").value(415));
    }

    // --- compatibility ---------------------------------------------------------------------

    @Test
    void everyProblemDetailNamesTheRequestPathAsInstance() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(jsonPath("$.instance").value("/api/does-not-exist"));
        mockMvc.perform(post("/api/products"))
                .andExpect(jsonPath("$.instance").value("/api/products"));
        mockMvc.perform(get("/api/products/abc"))
                .andExpect(jsonPath("$.instance").value("/api/products/abc"));
        postOrder("{\"productIds\":[1,")
                .andExpect(jsonPath("$.instance").value("/api/orders/total"));
        mockMvc.perform(post("/api/orders/total").contentType(MediaType.TEXT_PLAIN).content("1,3"))
                .andExpect(jsonPath("$.instance").value("/api/orders/total"));
    }

    @Test
    void clientsThatOnlyAcceptApplicationJsonStillGetTheErrorBody() throws Exception {
        mockMvc.perform(get("/api/products/99").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Product 99 not found"));
    }
}
