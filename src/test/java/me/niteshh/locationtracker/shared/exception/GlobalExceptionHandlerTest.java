package me.niteshh.locationtracker.shared.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.apache.catalina.connector.ClientAbortException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/index.html");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void writesNothingWhenTheClientHasGone() {
        Exception gone = new ClientAbortException(new IOException("Connection reset by peer"));

        assertThat(handler.handleGeneric(gone, request, response)).isNull();
        assertThat(handler.handleGeneric(new IllegalStateException(gone), request, response)).isNull();
    }

    @Test
    void sendsJsonEvenWhenThePageTypeWasAlreadySet() {
        response.setContentType("text/html");

        var reply = handler.handleGeneric(new IllegalStateException("boom"), request, response);

        assertThat(reply.getStatusCode().value()).isEqualTo(500);
        assertThat(reply.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
    }

    @Test
    void stillReportsAResetThatDidNotComeFromTheClient() {
        Exception redisDropped = new IllegalStateException(new IOException("Connection reset by peer"));

        assertThat(handler.handleGeneric(redisDropped, request, response)).isNotNull();
    }
}
