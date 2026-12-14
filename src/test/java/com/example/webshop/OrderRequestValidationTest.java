package com.example.webshop;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.example.webshop.ProductController.OrderRequest;

/**
 * Regression tests for POST /api/orders/total: the order rules and the validation of the
 * request body, exercised through the whole application.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderRequestValidationTest {

    private static final int MAX = OrderRequest.MAX_PRODUCT_IDS;
    private static final long MOUSE = 2; // 19.90

    @Autowired
    private MockMvc mockMvc;

    private ResultActions postOrder(String json) throws Exception {
        return mockMvc.perform(post("/api/orders/total")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static String orderOf(int count, long productId) {
        String ids = String.join(",", Collections.nCopies(count, String.valueOf(productId)));
        return "{\"productIds\":[" + ids + "]}";
    }

    // --- valid orders ------------------------------------------------------------------

    @Test
    void emptyListIsAnEmptyOrder() throws Exception {
        postOrder("{\"productIds\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0.0));
    }

    @Test
    void nullListIsAnEmptyOrder() throws Exception {
        postOrder("{\"productIds\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0.0));
    }

    // --- duplicates: every occurrence of an id orders one more unit ---------------------

    @Test
    void repeatedIdOrdersOneMoreUnitEachTime() throws Exception {
        // 2 x 49.90 = 99.80, still below the discount threshold
        postOrder("{\"productIds\":[1,1]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(99.8));
    }

    @Test
    void repeatedIdsCountTowardsTheDiscountThreshold() throws Exception {
        // 3 x 49.90 = 149.70 -> 10% off = 134.73
        postOrder("{\"productIds\":[1,1,1]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(134.73));
    }

    // --- null elements ------------------------------------------------------------------

    @ParameterizedTest
    @ValueSource(strings = {"[null]", "[1,null]", "[null,3]", "[1,null,3]"})
    void nullProductIdIsRejected(String ids) throws Exception {
        postOrder("{\"productIds\":" + ids + "}")
                .andExpect(status().isBadRequest());
    }

    // --- maximum order size: maximum - 1, exactly the maximum, maximum + 1 ---------------

    @Test
    void orderWithMaximumMinusOneProductsIsAccepted() throws Exception {
        postOrder(orderOf(MAX - 1, MOUSE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber());
    }

    @Test
    void orderWithExactlyMaximumProductsIsAccepted() throws Exception {
        postOrder(orderOf(MAX, MOUSE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber());
    }

    @Test
    void orderWithMaximumPlusOneProductsIsRejected() throws Exception {
        postOrder(orderOf(MAX + 1, MOUSE))
                .andExpect(status().isBadRequest());
    }

    // --- unknown products ---------------------------------------------------------------

    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 99, 1000})
    void unknownProductIsNotFound(long id) throws Exception {
        postOrder("{\"productIds\":[" + id + "]}")
                .andExpect(status().isNotFound());
    }

    // --- malformed bodies ---------------------------------------------------------------

    @ParameterizedTest
    @ValueSource(strings = {
            "[1,3]",                       // an array instead of an object
            "\"abc\"",                     // a string instead of an object
            "null",                        // JSON null
            "{\"productIds\":\"abc\"}",    // a string instead of a list
            "{\"productIds\":[\"x\"]}",    // a non-numeric id
            "{\"productIds\":[true]}",     // a boolean id
            "{\"productIds\":[1,"          // truncated JSON
    })
    void malformedBodyIsRejected(String body) throws Exception {
        postOrder(body).andExpect(status().isBadRequest());
    }
}
