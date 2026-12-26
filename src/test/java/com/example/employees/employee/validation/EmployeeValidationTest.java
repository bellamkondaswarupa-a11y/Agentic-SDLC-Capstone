package com.example.employees.employee.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.employees.employee.exception.InvalidEmployeeIdException;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class EmployeeValidationTest {

    @Test
    void validatesPositiveEmployeeId() {
        assertEquals(42L, EmployeeIdValidator.validate("42"));
    }

    @Test
    void rejectsMalformedAndNonPositiveEmployeeIds() {
        assertThrows(InvalidEmployeeIdException.class,
                () -> EmployeeIdValidator.validate("abc"));
        assertThrows(InvalidEmployeeIdException.class,
                () -> EmployeeIdValidator.validate("0"));
        assertThrows(InvalidEmployeeIdException.class,
                () -> EmployeeIdValidator.validate("-1"));
        assertThrows(InvalidEmployeeIdException.class,
                () -> EmployeeIdValidator.validate("999999999999999999999"));
    }

    @Test
    void rejectsInvalidPagination() {
        assertThrows(ResponseStatusException.class,
                () -> PaginationValidator.validate(-1, 10));
        assertThrows(ResponseStatusException.class,
                () -> PaginationValidator.validate(0, 101));
        assertThrows(ResponseStatusException.class,
                () -> PaginationValidator.validate(0, 0));
    }

    @Test
    void acceptsBoundaryPagination() {
        PaginationValidator.validate(0, 1);
        PaginationValidator.validate(0, 100);
    }
}
