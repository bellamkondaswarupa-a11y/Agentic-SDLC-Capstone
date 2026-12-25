package com.example.employees.employee.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmployeeDtoTest {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Test
    void createRequestSerializesWithoutId() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest(
                "Valid Name", "valid@example.com", "Operations",
                new BigDecimal("1234.56"), "1234567890");

        JsonNode json = objectMapper.valueToTree(request);

        assertEquals("Valid Name", json.get("name").textValue());
        assertEquals("valid@example.com", json.get("email").textValue());
        assertEquals("Operations", json.get("department").textValue());
        assertEquals("1234.56", json.get("salary").decimalValue().toString());
        assertEquals("1234567890", json.get("phone").textValue());
        assertFalse(json.has("id"));
    }

    @Test
    void updateRequestSupportsFullReplacementWithoutId() throws Exception {
        String json = """
                {
                  "name":"Updated Name",
                  "email":"updated@example.com",
                  "department":"Finance",
                  "salary":1500.75,
                  "phone":null
                }
                """;

        UpdateEmployeeRequest request =
                objectMapper.readValue(json, UpdateEmployeeRequest.class);

        assertEquals("Updated Name", request.name());
        assertEquals("updated@example.com", request.email());
        assertEquals("Finance", request.department());
        assertEquals(new BigDecimal("1500.75"), request.salary());
        assertNotNull(objectMapper.valueToTree(request).get("phone"));
        assertFalse(objectMapper.valueToTree(request).has("id"));
    }

    @Test
    void employeeResponseContainsAllContractFields() throws Exception {
        EmployeeResponse response = new EmployeeResponse(
                42L, "Valid Name", "valid@example.com", "Operations",
                new BigDecimal("1234.56"), "1234567890");

        JsonNode json = objectMapper.valueToTree(response);

        assertEquals(42L, json.get("id").longValue());
        assertTrue(json.has("name"));
        assertTrue(json.has("email"));
        assertTrue(json.has("department"));
        assertTrue(json.has("salary"));
        assertTrue(json.has("phone"));
    }

    @Test
    void employeePageUsesStablePageFields() throws Exception {
        EmployeeResponse employee = new EmployeeResponse(
                1L, "Valid Name", "valid@example.com", "Operations",
                new BigDecimal("100.00"), null);
        EmployeePageResponse page = new EmployeePageResponse(
                List.of(employee), 0, 10, 1L, 1);

        JsonNode json = objectMapper.valueToTree(page);

        assertTrue(json.has("content"));
        assertEquals(0, json.get("page").intValue());
        assertEquals(10, json.get("size").intValue());
        assertEquals(1L, json.get("totalElements").longValue());
        assertEquals(1, json.get("totalPages").intValue());
    }

    @Test
    void errorResponseUsesContractFieldsAndIsoTimestamp() throws Exception {
        Instant timestamp = Instant.parse("2026-12-25T19:10:21Z");
        ErrorResponse response = new ErrorResponse(
                400, "Bad Request", "Invalid employee data", timestamp);

        JsonNode json = objectMapper.valueToTree(response);

        assertEquals(400, json.get("status").intValue());
        assertEquals("Bad Request", json.get("error").textValue());
        assertEquals("Invalid employee data", json.get("message").textValue());
        assertEquals("2026-12-25T19:10:21Z", json.get("timestamp").textValue());
    }
}
