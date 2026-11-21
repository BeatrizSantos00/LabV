package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DateTimeException;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.AtlazDB.dto.ErrorResponseDTO;
import com.example.AtlazDB.service.AuthenticationFailedException;
import com.example.AtlazDB.service.BusinessRuleException;
import com.example.AtlazDB.service.ResourceNotFoundException;

class GlobalExceptionHandlerTest {

    private static final String MESSAGE = "Some message";

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private static void assertResponse(ResponseEntity<ErrorResponseDTO> response, HttpStatus status, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(status.value());
        assertThat(response.getBody().message()).isEqualTo(message);
    }

    @Test
    void shouldMapNotFoundTo404() {
        assertResponse(handler.handleNotFound(new ResourceNotFoundException(MESSAGE)),
                HttpStatus.NOT_FOUND, MESSAGE);
    }

    @Test
    void shouldMapBusinessRuleTo422() {
        assertResponse(handler.handleBusinessRule(new BusinessRuleException(MESSAGE)),
                HttpStatus.UNPROCESSABLE_ENTITY, MESSAGE);
    }

    @Test
    void shouldMapAuthenticationFailureTo401() {
        assertResponse(handler.handleAuthentication(new AuthenticationFailedException(MESSAGE)),
                HttpStatus.UNAUTHORIZED, MESSAGE);
    }

    @Test
    void shouldMapDataIntegrityViolationTo409() {
        assertResponse(handler.handleDataIntegrity(new DataIntegrityViolationException(MESSAGE)),
                HttpStatus.CONFLICT, "Operation violates data integrity constraints.");
    }

    @Test
    void shouldMapInvalidDataAccessUsageTo400() {
        assertResponse(handler.handleInvalidRequest(new InvalidDataAccessApiUsageException(MESSAGE)),
                HttpStatus.BAD_REQUEST, "Invalid request data.");
    }

    @Test
    void shouldMapInvalidDatesTo400() {
        assertResponse(handler.handleInvalidDate(new DateTimeException(MESSAGE)),
                HttpStatus.BAD_REQUEST, "Invalid date parameters.");
    }
}
