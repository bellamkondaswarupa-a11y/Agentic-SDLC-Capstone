package com.example.employees.employee.service;

import com.example.employees.employee.dto.CreateEmployeeRequest;
import com.example.employees.employee.dto.EmployeePageResponse;
import com.example.employees.employee.dto.EmployeeResponse;
import com.example.employees.employee.dto.UpdateEmployeeRequest;
import com.example.employees.employee.entity.Employee;
import com.example.employees.employee.exception.DuplicateEmailException;
import com.example.employees.employee.exception.EmployeeNotFoundException;
import com.example.employees.employee.repository.EmployeeRepository;
import com.example.employees.employee.validation.PaginationValidator;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        String email = canonicalizeEmail(request.email());
        if (employeeRepository.findByEmail(email).isPresent()) {
            LOGGER.info("Employee creation rejected because the email is already in use");
            throw new DuplicateEmailException();
        }

        Employee employee = new Employee(
                request.name(),
                email,
                request.department(),
                request.salary(),
                request.phone()
        );
        Employee savedEmployee = employeeRepository.save(employee);
        LOGGER.info("Employee created");
        return toResponse(savedEmployee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = findEmployee(id);
        LOGGER.info("Employee retrieved");
        return toResponse(employee);
    }

    @Transactional(readOnly = true)
    public EmployeePageResponse getAllEmployees(Integer page, Integer size) {
        PaginationValidator.validate(page, size);
        int requestedPage = page == null ? 0 : page;
        int requestedSize = size == null ? 10 : size;
        Pageable pageable = PageRequest.of(
                requestedPage,
                requestedSize,
                Sort.by(Sort.Direction.ASC, "id")
        );

        Page<Employee> employeePage = employeeRepository.findAll(pageable);
        EmployeePageResponse response = new EmployeePageResponse(
                employeePage.getContent().stream()
                        .map(this::toResponse)
                        .toList(),
                employeePage.getNumber(),
                employeePage.getSize(),
                employeePage.getTotalElements(),
                employeePage.getTotalPages()
        );
        LOGGER.info("Employee page retrieved");
        return response;
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        Employee employee = findEmployee(id);
        String email = canonicalizeEmail(request.email());
        employeeRepository.findByEmail(email)
                .filter(existingEmployee -> !existingEmployee.getId().equals(id))
                .ifPresent(existingEmployee -> {
                    LOGGER.info("Employee update rejected because the email is already in use");
                    throw new DuplicateEmailException();
                });

        employee.setName(request.name());
        employee.setEmail(email);
        employee.setDepartment(request.department());
        employee.setSalary(request.salary());
        employee.setPhone(request.phone());

        Employee savedEmployee = employeeRepository.save(employee);
        LOGGER.info("Employee updated");
        return toResponse(savedEmployee);
    }

    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = findEmployee(id);
        employeeRepository.delete(employee);
        LOGGER.info("Employee deleted");
    }

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    private EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getSalary(),
                employee.getPhone()
        );
    }

    private String canonicalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
