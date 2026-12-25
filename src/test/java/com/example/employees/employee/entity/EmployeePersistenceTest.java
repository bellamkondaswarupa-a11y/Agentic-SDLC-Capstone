package com.example.employees.employee.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.employees.employee.repository.EmployeeRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@DataJpaTest
class EmployeePersistenceTest {

    @Autowired
    private EmployeeRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void persistsGeneratedIdAndSalaryScale() {
        Employee employee = repository.saveAndFlush(new Employee(
                "Test Person",
                "persistence@example.com",
                "Operations",
                new BigDecimal("1234.56"),
                null
        ));

        assertNotNull(employee.getId());
        assertEquals(new BigDecimal("1234.56"), employee.getSalary());
    }

    @Test
    void enforcesUniqueCanonicalEmail() {
        repository.saveAndFlush(new Employee(
                "Test Person", "Unique@Example.COM", "Operations",
                new BigDecimal("100.00"), null
        ));

        assertThrows(DataIntegrityViolationException.class, () ->
                repository.saveAndFlush(new Employee(
                        "Other Person", "unique@example.com", "Operations",
                        new BigDecimal("200.00"), null
                ))
        );
    }

    @Test
    void storesEmailInLowercase() {
        Employee employee = repository.saveAndFlush(new Employee(
                "Test Person", "Mixed.Case@Example.COM", "Operations",
                new BigDecimal("100.00"), null
        ));

        assertEquals("mixed.case@example.com", employee.getEmail());
    }

    @Test
    void rejectsMissingRequiredFields() {
        Employee missingName = new Employee(
                null, "name@example.com", "Operations",
                new BigDecimal("100.00"), null
        );
        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(missingName));
    }

    @Test
    void rejectsMissingEmail() {
        assertThrows(DataIntegrityViolationException.class, () ->
                repository.saveAndFlush(new Employee(
                        "Test Person", null, "Operations",
                        new BigDecimal("100.00"), null
                ))
        );
    }

    @Test
    void rejectsMissingDepartment() {
        assertThrows(DataIntegrityViolationException.class, () ->
                repository.saveAndFlush(new Employee(
                        "Test Person", "department@example.com", null,
                        new BigDecimal("100.00"), null
                ))
        );
    }

    @Test
    void rejectsMissingSalary() {
        assertThrows(DataIntegrityViolationException.class, () ->
                repository.saveAndFlush(new Employee(
                        "Test Person", "salary@example.com", "Operations",
                        null, null
                ))
        );
    }

    @Test
    void mapsSalaryToDecimalPrecisionAndScale() {
        Integer precision = jdbcTemplate.queryForObject(
                "select numeric_precision from information_schema.columns " +
                        "where lower(table_name) = 'employees' and lower(column_name) = 'salary'",
                Integer.class
        );
        Integer scale = jdbcTemplate.queryForObject(
                "select numeric_scale from information_schema.columns " +
                        "where lower(table_name) = 'employees' and lower(column_name) = 'salary'",
                Integer.class
        );

        assertEquals(15, precision);
        assertEquals(2, scale);
        assertTrue(jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns " +
                        "where lower(table_name) = 'employees'",
                Integer.class
        ) > 0);
    }
}
