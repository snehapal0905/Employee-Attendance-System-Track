package com.attendance.repository;

import com.attendance.entity.Employee;
import com.attendance.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByUser(User user);
    Optional<Employee> findByEmail(String email);
    Optional<Employee> findByEmployeeCode(String code);
    List<Employee> findByDepartment(String department);
    List<Employee> findByActive(boolean active);

    @Query("SELECT DISTINCT e.department FROM Employee e WHERE e.department IS NOT NULL")
    List<String> findDistinctDepartments();

    @Query("SELECT e FROM Employee e WHERE LOWER(e.firstName) LIKE LOWER(CONCAT('%',:search,'%')) OR LOWER(e.lastName) LIKE LOWER(CONCAT('%',:search,'%')) OR LOWER(e.email) LIKE LOWER(CONCAT('%',:search,'%'))")
    List<Employee> searchEmployees(String search);

    long countByActive(boolean active);
}
