package com.seanglay.miniassetregister.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ErrorBoundaryFilterTest {

    @Test
    void writesStaticProblemWhenExceptionHandlingFails() throws Exception {
        ErrorBoundaryFilter filter = new ErrorBoundaryFilter((request, response, handler, ex) -> null);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            throw new IllegalStateException("boom");
        });

        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_JSON_VALUE);
        String body = response.getContentAsString();
        assertThat(JsonPath.<Boolean>read(body, "$.error")).isTrue();
        assertThat(JsonPath.<String>read(body, "$.data.code")).isEqualTo("INTERNAL_SERVER_ERROR");
        assertThat(JsonPath.<String>read(body, "$.data.detail")).isEqualTo(GlobalExceptionHandler.GENERIC_DETAIL);
        assertThat(JsonPath.<String>read(body, "$.data.instance")).isEqualTo("/api/v1/users/me");
        assertThat(JsonPath.<String>read(body, "$.data.timestamp")).isNotBlank();
    }
}
