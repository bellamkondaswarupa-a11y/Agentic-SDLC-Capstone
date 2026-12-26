package com.example.employees.employee.exception;

public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException() {
        super("Email is already assigned to another employee");
    }
}
