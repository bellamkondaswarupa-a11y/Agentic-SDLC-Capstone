package com.example.employees.employee;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.employees.employee.repository.EmployeeRepository;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.http.ContentType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:employee_api_integration;DB_CLOSE_DELAY=-1"
)
class EmployeeApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = "http://127.0.0.1";
        RestAssured.port = port;
        employeeRepository.deleteAllInBatch();
    }

    @AfterEach
    void cleanUp() {
        employeeRepository.deleteAllInBatch();
        RestAssured.reset();
    }

    @Test
    void createsEmployeeAndReturnsContractFields() {
        Response response = createEmployee("Test Person", "create@example.com");

        assertEmployeeResponse(response, 201, "Test Person", "create@example.com",
                "Operations", new BigDecimal("1234.56"), "1234567890");
    }

    @Test
    void rejectsInvalidEmployeeRequestWithStandardErrorResponse() {
        Map<String, Object> invalidRequest = Map.of(
                "name", "A",
                "email", "not-an-email",
                "department", "Operations",
                "salary", new BigDecimal("-1.00"),
                "phone", "123"
        );

        Response response = given()
                .contentType(ContentType.JSON)
                .body(invalidRequest)
                .post("/api/employees");

        assertErrorResponse(response, HttpStatus.BAD_REQUEST);
        assertTrue(response.jsonPath().getString("message").contains("email"));
    }

    @Test
    void rejectsDuplicateEmailWithoutExposingPersistenceDetails() {
        createEmployee("First Person", "duplicate@example.com")
                .then()
                .statusCode(HttpStatus.CREATED.value());

        Response response = createEmployee("Second Person", "DUPLICATE@example.com");

        assertErrorResponse(response, HttpStatus.CONFLICT);
        assertTrue(response.jsonPath().getString("message").toLowerCase().contains("email"));
    }

    @Test
    void listsEmployeesWithPaginationAndAscendingIdOrder() {
        insertEmployee(3000000003L, "third@example.com");
        insertEmployee(3000000001L, "first@example.com");
        insertEmployee(3000000002L, "second@example.com");

        Response firstPage = given()
                .queryParam("page", 0)
                .queryParam("size", 2)
                .get("/api/employees");

        firstPage.then()
                .statusCode(HttpStatus.OK.value())
                .body("page", equalTo(0))
                .body("size", equalTo(2))
                .body("totalElements", equalTo(3))
                .body("totalPages", equalTo(2));
        List<Long> returnedIds = firstPage.jsonPath().getList("content.id", Long.class);
        assertEquals(2, returnedIds.size());
        assertEquals(returnedIds.stream().sorted(Comparator.naturalOrder()).toList(), returnedIds);
        assertEquals(List.of(3000000001L, 3000000002L), returnedIds);

        Response secondPage = given()
                .queryParam("page", 1)
                .queryParam("size", 2)
                .get("/api/employees");
        secondPage.then()
                .statusCode(HttpStatus.OK.value())
                .body("content.size()", equalTo(1));
        assertEquals(List.of(3000000003L), secondPage.jsonPath().getList("content.id", Long.class));
    }

    @Test
    void returnsEmptyPageWhenTestDatabaseHasNoEmployees() {
        Response response = given().get("/api/employees");

        response.then()
                .statusCode(HttpStatus.OK.value())
                .body("content", org.hamcrest.Matchers.empty())
                .body("page", equalTo(0))
                .body("size", equalTo(10))
                .body("totalElements", equalTo(0))
                .body("totalPages", equalTo(0));
    }

    @Test
    void retrievesExistingEmployee() {
        long id = createEmployeeId("Retrieved Person", "retrieve@example.com");

        Response response = given().get("/api/employees/{id}", id);

        assertEmployeeResponse(response, 200, "Retrieved Person", "retrieve@example.com",
                "Operations", new BigDecimal("1234.56"), "1234567890");
    }

    @Test
    void returnsNotFoundForMissingEmployee() {
        Response response = given().get("/api/employees/{id}", 999999L);

        assertErrorResponse(response, HttpStatus.NOT_FOUND);
    }

    @Test
    void returnsBadRequestForMalformedEmployeeId() {
        Response response = given().get("/api/employees/not-an-id");

        assertErrorResponse(response, HttpStatus.BAD_REQUEST);
    }

    @Test
    void fullyUpdatesExistingEmployee() {
        long id = createEmployeeId("Original Person", "original@example.com");
        Map<String, Object> update = employeeRequest(
                "Updated Person",
                "updated@example.com",
                "Finance",
                new BigDecimal("2000.75"),
                "0987654321"
        );

        Response response = given()
                .contentType(ContentType.JSON)
                .body(update)
                .put("/api/employees/{id}", id);

        assertEmployeeResponse(response, 200, "Updated Person", "updated@example.com",
                "Finance", new BigDecimal("2000.75"), "0987654321");
    }

    @Test
    void returnsNotFoundWhenUpdatingMissingEmployee() {
        Response response = given()
                .contentType(ContentType.JSON)
                .body(employeeRequest(
                        "Updated Person",
                        "updated@example.com",
                        "Finance",
                        new BigDecimal("2000.75"),
                        "0987654321"
                ))
                .put("/api/employees/{id}", 999999L);

        assertErrorResponse(response, HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectsUpdateWhenEmailBelongsToAnotherEmployee() {
        long firstId = createEmployeeId("First Person", "first@example.com");
        createEmployeeId("Second Person", "second@example.com");

        Response response = given()
                .contentType(ContentType.JSON)
                .body(employeeRequest(
                        "First Person",
                        "SECOND@example.com",
                        "Operations",
                        new BigDecimal("1234.56"),
                        "1234567890"
                ))
                .put("/api/employees/{id}", firstId);

        assertErrorResponse(response, HttpStatus.CONFLICT);
    }

    @Test
    void deletesExistingEmployeeWithEmptyBodyAndSubsequentGetReturnsNotFound() {
        long id = createEmployeeId("Delete Person", "delete@example.com");

        Response deleteResponse = given().delete("/api/employees/{id}", id);

        deleteResponse.then().statusCode(HttpStatus.NO_CONTENT.value());
        assertTrue(deleteResponse.getBody().asString().isEmpty());
        assertErrorResponse(given().get("/api/employees/{id}", id), HttpStatus.NOT_FOUND);
    }

    @Test
    void returnsNotFoundWhenDeletingMissingEmployee() {
        Response response = given().delete("/api/employees/{id}", 999999L);

        assertErrorResponse(response, HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectsInvalidPaginationWithStandardErrorResponse() {
        assertErrorResponse(
                given().queryParam("page", -1).get("/api/employees"),
                HttpStatus.BAD_REQUEST
        );
        assertErrorResponse(
                given().queryParam("size", 101).get("/api/employees"),
                HttpStatus.BAD_REQUEST
        );
    }

    private Response createEmployee(String name, String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(employeeRequest(
                        name,
                        email,
                        "Operations",
                        new BigDecimal("1234.56"),
                        "1234567890"
                ))
                .post("/api/employees");
    }

    private long createEmployeeId(String name, String email) {
        return createEmployee(name, email)
                .then()
                .statusCode(HttpStatus.CREATED.value())
                .extract()
                .jsonPath()
                .getLong("id");
    }

    private void insertEmployee(long id, String email) {
        jdbcTemplate.update(
                "insert into employees (id, name, email, department, salary, phone) values (?, ?, ?, ?, ?, ?)",
                id,
                "Test Person",
                email,
                "Operations",
                new BigDecimal("1234.56"),
                "1234567890"
        );
    }

    private Map<String, Object> employeeRequest(
            String name,
            String email,
            String department,
            BigDecimal salary,
            String phone
    ) {
        return Map.of(
                "name", name,
                "email", email,
                "department", department,
                "salary", salary,
                "phone", phone
        );
    }

    private void assertEmployeeResponse(
            Response response,
            int status,
            String name,
            String email,
            String department,
            BigDecimal salary,
            String phone
    ) {
        response.then()
                .statusCode(status)
                .contentType(ContentType.JSON)
                .body("id", greaterThan(0))
                .body("name", equalTo(name))
                .body("email", equalTo(email.toLowerCase()))
                .body("department", equalTo(department))
                .body("phone", equalTo(phone));
        BigDecimal actualSalary = new BigDecimal(response.jsonPath().get("salary").toString());
        assertEquals(0, actualSalary.compareTo(salary));
    }

    private void assertErrorResponse(Response response, HttpStatus status) {
        response.then()
                .statusCode(status.value())
                .contentType(ContentType.JSON)
                .body("status", equalTo(status.value()))
                .body("error", equalTo(status.getReasonPhrase()))
                .body("message", not(blankOrNullString()))
                .body("timestamp", not(blankOrNullString()));

        String message = response.jsonPath().getString("message");
        assertFalse(message.contains("SQL"));
        assertFalse(message.contains("Exception"));
        Instant.parse(response.jsonPath().getString("timestamp"));
    }
}
