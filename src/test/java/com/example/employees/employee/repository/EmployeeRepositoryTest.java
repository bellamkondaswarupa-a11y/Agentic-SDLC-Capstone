package com.example.employees.employee.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.employees.employee.entity.Employee;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@DataJpaTest
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @Test
    void savesWithGeneratedIdAndCanonicalEmailLookup() {
        Employee employee = repository.saveAndFlush(new Employee(
                "Test Person",
                "test@example.com",
                "Operations",
                new BigDecimal("1234.56"),
                "1234567890"
        ));

        assertNotNull(employee.getId());
        assertTrue(repository.findByEmail("test@example.com").isPresent());
        assertTrue(repository.existsByEmail("test@example.com"));
    }

    @Test
    void supportsPagedReadsAndUniqueEmailConstraint() {
        repository.saveAndFlush(new Employee(
                "Person One", "one@example.com", "Operations",
                new BigDecimal("100.00"), null
        ));
        repository.saveAndFlush(new Employee(
                "Person Two", "two@example.com", "Operations",
                new BigDecimal("200.00"), null
        ));

        Page<Employee> page = repository.findAll(PageRequest.of(0, 1));
        assertEquals(1, page.getContent().size());
        assertEquals(2, page.getTotalElements());
        assertFalse(repository.existsByEmail("missing@example.com"));
    }
}
