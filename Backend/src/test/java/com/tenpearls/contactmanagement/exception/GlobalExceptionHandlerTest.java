package com.tenpearls.contactmanagement.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleValidation_returns400WithFirstMessagePerField() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "Email format is invalid"));
        bindingResult.addError(new FieldError("request", "email", "A second message for the same field"));
        bindingResult.addError(new FieldError("request", "password", "Password is required"));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().message()).isEqualTo("Validation failed");
        assertThat(response.getBody().fieldErrors())
                .containsEntry("email", "Email format is invalid")
                .containsEntry("password", "Password is required")
                .hasSize(2);
    }

    @Test
    void handleUnreadableBody_returnsGenericMessageAndDoesNotLogSubmittedValues() {
        Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                    "JSON parse error: Cannot deserialize value SECRET-VALUE-123", (HttpInputMessage) null);

            ResponseEntity<ErrorResponse> response = handler.handleUnreadableBody(ex);

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody().message()).isEqualTo("Malformed or missing request body");
            assertThat(response.getBody().toString()).doesNotContain("SECRET-VALUE-123");
            assertThat(appender.list).isNotEmpty();
            assertThat(appender.list)
                    .noneMatch(event -> event.getFormattedMessage().contains("SECRET-VALUE-123"));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void handleInvalidRequest_returns400WithTheMessage() {
        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidRequest(new InvalidRequestException("Page is out of range"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().message()).isEqualTo("Page is out of range");
    }

    @Test
    void handleInvalidCredentials_returns401() {
        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidCredentials(new InvalidCredentialsException("Invalid email/phone or password"));

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody().error()).isEqualTo("Unauthorized");
        assertThat(response.getBody().message()).isEqualTo("Invalid email/phone or password");
    }

    @Test
    void handleDuplicate_returns409() {
        ResponseEntity<ErrorResponse> response =
                handler.handleDuplicate(new DuplicateResourceException("An account with this email already exists"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().error()).isEqualTo("Conflict");
    }

    @Test
    void handleNotFound_returns404() {
        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(new ResourceNotFoundException("Contact not found"));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().message()).isEqualTo("Contact not found");
    }

    @Test
    void handleTypeMismatch_returns400NamingTheParameterButNotTheValue() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getName()).thenReturn("page");

        ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().message()).isEqualTo("Invalid value for parameter 'page'");
    }

    @Test
    void handleUnexpected_springStatusExceptionKeepsItsStatusAndHeaders() {
        HttpRequestMethodNotSupportedException ex =
                new HttpRequestMethodNotSupportedException("GET", List.of("POST"));

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(405);
        assertThat(response.getHeaders().getAllow()).contains(HttpMethod.POST);
        assertThat(response.getBody().status()).isEqualTo(405);
    }

    @Test
    void handleUnexpected_otherExceptionReturnsGeneric500WithoutLeakingDetails() {
        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpected(new IllegalStateException("database password is hunter2"));

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred");
        assertThat(response.getBody().toString()).doesNotContain("hunter2");
    }
}