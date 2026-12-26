package com.example.employees.employee.exception;

public class InvalidEmployeeIdException extends RuntimeException {

    public InvalidEmployeeIdException() {
        super("Employee ID must be a positive integer");
    }
}
