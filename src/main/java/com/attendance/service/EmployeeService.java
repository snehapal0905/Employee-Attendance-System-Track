package com.attendance.service;

import com.attendance.entity.AuditLog;
import com.attendance.entity.Employee;
import com.attendance.entity.Role;
import com.attendance.entity.User;
import com.attendance.repository.AuditLogRepository;
import com.attendance.repository.EmployeeRepository;
import com.attendance.repository.RoleRepository;
import com.attendance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class EmployeeService {

    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private UserRepository       userRepository;
    @Autowired private RoleRepository       roleRepository;
    @Autowired private PasswordEncoder      passwordEncoder;
    @Autowired private AuditLogRepository   auditLogRepository;

    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    public List<Employee> getActiveEmployees() {
        return employeeRepository.findByActive(true);
    }

    public Optional<Employee> getEmployeeById(Long id) {
        return employeeRepository.findById(id);
    }

    public Optional<Employee> getEmployeeByUser(User user) {
        return employeeRepository.findByUser(user);
    }

    public List<Employee> searchEmployees(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getAllEmployees();
        }
        return employeeRepository.searchEmployees(query.trim());
    }

    public Employee createEmployee(Employee employee,
                                   String username,
                                   String password,
                                   String currentUser) {

        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username already taken: " + username);
        }

        // Create user account
        User user = new User();
        user.setUsername(username);
        user.setEmail(employee.getEmail());
        user.setPassword(passwordEncoder.encode(password));

        Role role = roleRepository.findByName("ROLE_EMPLOYEE")
                .orElseThrow(() -> new RuntimeException("ROLE_EMPLOYEE not found"));
        user.getRoles().add(role);
        user = userRepository.save(user);

        // Auto-generate employee code
        String code = "EMP" + String.format("%04d", employeeRepository.count() + 1);
        employee.setEmployeeCode(code);
        employee.setUser(user);
        if (employee.getJoiningDate() == null) {
            employee.setJoiningDate(LocalDate.now());
        }
        employee.setActive(true);

        Employee saved = employeeRepository.save(employee);
        auditLogRepository.save(new AuditLog(currentUser, "CREATE_EMPLOYEE",
                "Created employee: " + employee.getFullName() + " (" + code + ")"));
        return saved;
    }

    public Employee updateEmployee(Employee employee, String currentUser) {
        Employee saved = employeeRepository.save(employee);
        auditLogRepository.save(new AuditLog(currentUser, "UPDATE_EMPLOYEE",
                "Updated employee: " + employee.getFullName()));
        return saved;
    }

    public void deleteEmployee(Long id, String currentUser) {
        employeeRepository.findById(id).ifPresent(emp -> {
            emp.setActive(false);
            employeeRepository.save(emp);
            auditLogRepository.save(new AuditLog(currentUser, "DEACTIVATE_EMPLOYEE",
                    "Deactivated employee: " + emp.getFullName()));
        });
    }

    public List<String> getAllDepartments() {
        return employeeRepository.findDistinctDepartments();
    }

    public long getTotalCount() {
        return employeeRepository.countByActive(true);
    }
}
