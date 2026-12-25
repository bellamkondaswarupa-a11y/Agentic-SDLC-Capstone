package com.example.employees.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.Locale;
import org.hibernate.annotations.Check;

@Entity
@Table(
        name = "employees",
        uniqueConstraints = @UniqueConstraint(name = "uk_employee_email", columnNames = "email")
)
@Check(constraints = "char_length(name) between 2 and 100")
@Check(constraints = "char_length(department) <= 50")
@Check(constraints = "salary > 0")
@Check(constraints = "phone is null or char_length(phone) = 10")
@Check(constraints = "email = lower(email)")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 50)
    private String department;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal salary;

    @Column(length = 10)
    private String phone;

    protected Employee() {
    }

    public Employee(String name, String email, String department, BigDecimal salary, String phone) {
        this.name = name;
        this.email = canonicalizeEmail(email);
        this.department = department;
        this.salary = salary;
        this.phone = phone;
    }

    @PrePersist
    @PreUpdate
    void canonicalizeEmailForPersistence() {
        this.email = canonicalizeEmail(this.email);
    }

    private static String canonicalizeEmail(String email) {
        return email == null ? null : email.toLowerCase(Locale.ROOT);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = canonicalizeEmail(email); }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public BigDecimal getSalary() { return salary; }
    public void setSalary(BigDecimal salary) { this.salary = salary; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
