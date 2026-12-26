package com.example.employees.employee.validation;

import com.example.employees.employee.exception.InvalidEmployeeIdException;

public final class EmployeeIdValidator {

    private EmployeeIdValidator() {
    }

    public static long validate(String rawId) {
        try {
            long id = Long.parseLong(rawId);
            if (id <= 0) {
                throw new InvalidEmployeeIdException();
            }
            return id;
        } catch (NumberFormatException exception) {
            throw new InvalidEmployeeIdException();
        }
    }
}
