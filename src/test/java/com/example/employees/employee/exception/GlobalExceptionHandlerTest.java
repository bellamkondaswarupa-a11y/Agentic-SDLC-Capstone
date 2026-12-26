package com.example.employees.employee.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.employees.employee.dto.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsNotFoundAndConflict() {
        ResponseEntity<ErrorResponse> notFound =
                handler.handleNotFound(new EmployeeNotFoundException(1L));
        ResponseEntity<ErrorResponse> conflict =
                handler.handleDuplicate(new DuplicateEmailException());

        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
        assertNotNull(notFound.getBody().timestamp());
    }

    @Test
    void mapsInvalidIdToBadRequest() {
        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidId(new InvalidEmployeeIdException());

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Bad Request", response.getBody().error());
        assertEquals("Employee ID must be a positive integer", response.getBody().message());
    }

    @Test
    void mapsMalformedJsonAndConstraintViolationsToBadRequest() {
        ResponseEntity<ErrorResponse> malformed =
                handler.handleMalformedJson(mock(HttpMessageNotReadableException.class));
        ResponseEntity<ErrorResponse> violation =
                handler.handleConstraintViolations(new ConstraintViolationException("invalid", null));

        assertEquals(HttpStatus.BAD_REQUEST, malformed.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, violation.getStatusCode());
        assertEquals("Malformed or unreadable JSON request", malformed.getBody().message());
        assertEquals("Invalid request parameter or value", violation.getBody().message());
    }

    @Test
    void mapsPersistenceAndUnexpectedErrorsWithoutInternalDetails() {
        ResponseEntity<ErrorResponse> conflict = handler.handleDataIntegrity(
                new org.springframework.dao.DataIntegrityViolationException(
                        "SQLSTATE:23505; secret-diagnostic"));
        ResponseEntity<ErrorResponse> unexpected = handler.handleUnexpected(
                new IllegalStateException("internal stack and database details"));

        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, unexpected.getStatusCode());
        assertFalse(conflict.getBody().message().contains("23505"));
        assertTrue(unexpected.getBody().message().equals("An unexpected error occurred"));
        assertNotNull(conflict.getBody().timestamp());
        assertNotNull(unexpected.getBody().timestamp());
    }
}
