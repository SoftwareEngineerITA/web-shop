package com.example.webshop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Negative tests: what the API does when the caller does something wrong.
 * Put this file in src/test/java/com/example/webshop/
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductApiErrorTest {

    @Autowired
    private MockMvc mockMvc;

    // One test method, run once per value (a parameterized test).
    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 99, 1000})
    void unknownProductIdReturns404(long id) throws Exception {
        mockMvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonNumericProductIdReturns400() throws Exception {
        mockMvc.perform(get("/api/products/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/orders/total")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productIds\":[1,"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/orders/total")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void wrongContentTypeReturns415() throws Exception {
        mockMvc.perform(post("/api/orders/total")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("1,3"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void wrongHttpMethodReturns405() throws Exception {
        mockMvc.perform(post("/api/products"))
                .andExpect(status().isMethodNotAllowed());
    }

    // Documents the CURRENT behaviour: an unknown product inside an order gives 404.
    // Some teams prefer 400 or 422 here, because the URL itself is fine and the BODY is wrong.
    @Test
    void orderWithUnknownProductReturns404() throws Exception {
        mockMvc.perform(post("/api/orders/total")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productIds\":[1,99]}"))
                .andExpect(status().isNotFound());
    }

    // Edge case: a body without productIds is treated as an empty order.
    @Test
    void orderWithoutProductIdsIsZero() throws Exception {
        mockMvc.perform(post("/api/orders/total")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0.0));
    }
}