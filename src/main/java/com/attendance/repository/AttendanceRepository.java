package com.attendance.repository;

import com.attendance.entity.Attendance;
import com.attendance.entity.Attendance.AttendanceStatus;
import com.attendance.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeAndDate(Employee employee, LocalDate date);

    List<Attendance> findByDate(LocalDate date);

    List<Attendance> findByEmployee(Employee employee);

    List<Attendance> findByEmployeeAndDateBetween(Employee employee, LocalDate start, LocalDate end);

    List<Attendance> findByDateBetween(LocalDate start, LocalDate end);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.date = :date AND a.status = :status")
    long countByDateAndStatus(@Param("date") LocalDate date, @Param("status") AttendanceStatus status);

    @Query("SELECT COUNT(a) FROM Attendance a WHERE a.date = :date AND a.status IN ('PRESENT', 'LATE')")
    long countPresentByDate(@Param("date") LocalDate date);

    List<Attendance> findByDateAndStatus(LocalDate date, AttendanceStatus status);

    @Query("SELECT a FROM Attendance a WHERE a.date BETWEEN :start AND :end ORDER BY a.date DESC")
    List<Attendance> findByDateRangeOrderByDate(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
