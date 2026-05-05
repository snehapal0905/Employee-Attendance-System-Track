package com.attendance.repository;

import com.attendance.entity.Employee;
import com.attendance.entity.Leave;
import com.attendance.entity.Leave.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveRepository extends JpaRepository<Leave, Long> {
    List<Leave> findByEmployee(Employee employee);
    List<Leave> findByStatus(LeaveStatus status);
    List<Leave> findByEmployeeAndStatus(Employee employee, LeaveStatus status);
    long countByStatus(LeaveStatus status);
    List<Leave> findByStartDateBetween(LocalDate start, LocalDate end);
}
