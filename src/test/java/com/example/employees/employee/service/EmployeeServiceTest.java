package com.example.employees.employee.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.employees.employee.dto.CreateEmployeeRequest;
import com.example.employees.employee.dto.EmployeePageResponse;
import com.example.employees.employee.dto.EmployeeResponse;
import com.example.employees.employee.dto.UpdateEmployeeRequest;
import com.example.employees.employee.entity.Employee;
import com.example.employees.employee.exception.DuplicateEmailException;
import com.example.employees.employee.exception.EmployeeNotFoundException;
import com.example.employees.employee.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private EmployeeService employeeService;

    @Test
    void createsEmployeeWithCanonicalEmailAndResponseMapping() {
        CreateEmployeeRequest request = createRequest("Mixed.Case@Example.COM");
        when(employeeRepository.findByEmail("mixed.case@example.com")).thenReturn(Optional.empty());
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee employee = invocation.getArgument(0);
            ReflectionTestUtils.setField(employee, "id", 1L);
            return employee;
        });

        EmployeeResponse response = employeeService.createEmployee(request);

        ArgumentCaptor<Employee> employeeCaptor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).findByEmail("mixed.case@example.com");
        verify(employeeRepository).save(employeeCaptor.capture());
        assertEquals("mixed.case@example.com", employeeCaptor.getValue().getEmail());
        assertEquals(1L, response.id());
        assertEquals("Test Person", response.name());
        assertEquals("mixed.case@example.com", response.email());
        assertEquals("Operations", response.department());
        assertEquals(new BigDecimal("1234.56"), response.salary());
        assertEquals("1234567890", response.phone());
    }

    @Test
    void rejectsDuplicateEmailWhenCreatingEmployee() {
        when(employeeRepository.findByEmail("already-used@example.com"))
                .thenReturn(Optional.of(employee(2L, "already-used@example.com")));

        assertThrows(DuplicateEmailException.class,
                () -> employeeService.createEmployee(createRequest("ALREADY-USED@example.com")));

        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void retrievesEmployeeByIdAndMapsResponse() {
        Employee employee = employee(7L, "person@example.com");
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(employee));

        EmployeeResponse response = employeeService.getEmployeeById(7L);

        assertEquals(7L, response.id());
        assertEquals("person@example.com", response.email());
        assertEquals("Test Person", response.name());
    }

    @Test
    void retrievesPaginatedEmployeesWithDefaultPageSizeAndIdAscendingSort() {
        Pageable requestedPage = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(employeeRepository.findAll(requestedPage)).thenReturn(new PageImpl<>(
                List.of(employee(2L, "second@example.com"), employee(5L, "fifth@example.com")),
                requestedPage,
                2
        ));

        EmployeePageResponse response = employeeService.getAllEmployees(null, null);

        assertEquals(List.of(2L, 5L), response.content().stream().map(EmployeeResponse::id).toList());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(2L, response.totalElements());
        assertEquals(1, response.totalPages());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(employeeRepository).findAll(pageableCaptor.capture());
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        assertEquals(10, pageableCaptor.getValue().getPageSize());
        assertEquals(Sort.by(Sort.Direction.ASC, "id"), pageableCaptor.getValue().getSort());
    }

    @Test
    void acceptsMaximumPageSize() {
        Pageable requestedPage = PageRequest.of(1, 100, Sort.by(Sort.Direction.ASC, "id"));
        when(employeeRepository.findAll(requestedPage)).thenReturn(new PageImpl<>(
                List.of(),
                requestedPage,
                100
        ));

        EmployeePageResponse response = employeeService.getAllEmployees(1, 100);

        assertEquals(1, response.page());
        assertEquals(100, response.size());
        verify(employeeRepository).findAll(requestedPage);
    }

    @Test
    void rejectsInvalidPaginationWithoutQueryingRepository() {
        assertInvalidPagination(-1, 10);
        assertInvalidPagination(0, 0);
        assertInvalidPagination(0, 101);

        verify(employeeRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void returnsEmptyContentAndMetadataForOutOfRangePage() {
        Pageable requestedPage = PageRequest.of(5, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(employeeRepository.findAll(requestedPage)).thenReturn(new PageImpl<>(
                List.of(),
                requestedPage,
                23
        ));

        EmployeePageResponse response = employeeService.getAllEmployees(5, 10);

        assertTrue(response.content().isEmpty());
        assertEquals(5, response.page());
        assertEquals(10, response.size());
        assertEquals(23L, response.totalElements());
        assertEquals(3, response.totalPages());
    }

    @Test
    void updatesEmployeeAndAllowsItsExistingEmail() {
        Employee existing = employee(5L, "person@example.com");
        UpdateEmployeeRequest request = new UpdateEmployeeRequest(
                "Updated Person",
                "PERSON@EXAMPLE.COM",
                "Finance",
                new BigDecimal("2000.00"),
                null
        );
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(employeeRepository.findByEmail("person@example.com")).thenReturn(Optional.of(existing));
        when(employeeRepository.save(existing)).thenReturn(existing);

        EmployeeResponse response = employeeService.updateEmployee(5L, request);

        assertEquals("Updated Person", response.name());
        assertEquals("person@example.com", response.email());
        assertEquals("Finance", response.department());
        assertEquals(new BigDecimal("2000.00"), response.salary());
        assertEquals(null, response.phone());
        verify(employeeRepository).save(existing);
    }

    @Test
    void rejectsUpdateWhenEmailBelongsToAnotherEmployee() {
        Employee target = employee(5L, "target@example.com");
        Employee other = employee(8L, "other@example.com");
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(target));
        when(employeeRepository.findByEmail("other@example.com")).thenReturn(Optional.of(other));

        assertThrows(DuplicateEmailException.class,
                () -> employeeService.updateEmployee(5L, updateRequest("OTHER@example.com")));

        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void deletesExistingEmployee() {
        Employee employee = employee(9L, "delete@example.com");
        when(employeeRepository.findById(9L)).thenReturn(Optional.of(employee));

        employeeService.deleteEmployee(9L);

        verify(employeeRepository).delete(employee);
    }

    @Test
    void throwsNotFoundForRetrieveUpdateAndDeleteWhenEmployeeIsMissing() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EmployeeNotFoundException.class, () -> employeeService.getEmployeeById(99L));
        assertThrows(EmployeeNotFoundException.class,
                () -> employeeService.updateEmployee(99L, updateRequest("missing@example.com")));
        assertThrows(EmployeeNotFoundException.class, () -> employeeService.deleteEmployee(99L));

        verify(employeeRepository, never()).save(any(Employee.class));
        verify(employeeRepository, never()).delete(any(Employee.class));
    }

    @Test
    void declaresReadOnlyTransactionsForReadsAndWriteTransactionsForMutations() throws Exception {
        assertTrue(EmployeeService.class
                .getMethod("getEmployeeById", Long.class)
                .getAnnotation(Transactional.class)
                .readOnly());
        assertTrue(EmployeeService.class
                .getMethod("getAllEmployees", Integer.class, Integer.class)
                .getAnnotation(Transactional.class)
                .readOnly());
        assertFalse(EmployeeService.class
                .getMethod("createEmployee", CreateEmployeeRequest.class)
                .getAnnotation(Transactional.class)
                .readOnly());
        assertFalse(EmployeeService.class
                .getMethod("updateEmployee", Long.class, UpdateEmployeeRequest.class)
                .getAnnotation(Transactional.class)
                .readOnly());
        assertFalse(EmployeeService.class
                .getMethod("deleteEmployee", Long.class)
                .getAnnotation(Transactional.class)
                .readOnly());
    }

    private void assertInvalidPagination(Integer page, Integer size) {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> employeeService.getAllEmployees(page, size)
        );
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    private CreateEmployeeRequest createRequest(String email) {
        return new CreateEmployeeRequest(
                "Test Person",
                email,
                "Operations",
                new BigDecimal("1234.56"),
                "1234567890"
        );
    }

    private UpdateEmployeeRequest updateRequest(String email) {
        return new UpdateEmployeeRequest(
                "Updated Person",
                email,
                "Finance",
                new BigDecimal("2000.00"),
                null
        );
    }

    private Employee employee(Long id, String email) {
        Employee employee = new Employee(
                "Test Person",
                email,
                "Operations",
                new BigDecimal("1234.56"),
                "1234567890"
        );
        ReflectionTestUtils.setField(employee, "id", id);
        return employee;
    }
}
