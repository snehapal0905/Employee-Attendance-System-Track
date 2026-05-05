package com.attendance.service;

import com.attendance.entity.Attendance;
import com.attendance.entity.Attendance.AttendanceStatus;
import com.attendance.entity.AuditLog;
import com.attendance.entity.Employee;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.AuditLogRepository;
import com.attendance.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class AttendanceService {

    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private EmployeeRepository   employeeRepository;
    @Autowired private AuditLogRepository   auditLogRepository;

    @Value("${app.checkin.late-minute:15}")
    private int lateMinute;

    // -------------------------------------------------------
    // Employee-facing: today's single record
    // -------------------------------------------------------
    public Optional<Attendance> getTodayAttendanceForEmployee(Employee employee) {
        return attendanceRepository.findByEmployeeAndDate(employee, LocalDate.now());
    }

    // -------------------------------------------------------
    // Admin-facing: all records for today
    // -------------------------------------------------------
    public List<Attendance> getTodayAttendance() {
        return attendanceRepository.findByDate(LocalDate.now());
    }

    // -------------------------------------------------------
    // Check-in
    // -------------------------------------------------------
    public Attendance checkIn(Employee employee, String ipAddress) {
        LocalDate today = LocalDate.now();
        LocalTime now   = LocalTime.now();

        Optional<Attendance> existing =
                attendanceRepository.findByEmployeeAndDate(employee, today);
        if (existing.isPresent() && existing.get().getCheckInTime() != null) {
            throw new RuntimeException("Already checked in today");
        }

        Attendance attendance = existing.orElse(new Attendance());
        attendance.setEmployee(employee);
        attendance.setDate(today);
        attendance.setCheckInTime(now);
        attendance.setIpAddress(ipAddress);

        // Late detection: 9:15 AM by default
        LocalTime lateThreshold = LocalTime.of(9, lateMinute);
        attendance.setStatus(now.isAfter(lateThreshold)
                ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);

        Attendance saved = attendanceRepository.save(attendance);
        auditLogRepository.save(new AuditLog(
                employee.getUser().getUsername(), "CHECK_IN",
                "Check-in at " + now));
        return saved;
    }

    // -------------------------------------------------------
    // Check-out
    // -------------------------------------------------------
    public Attendance checkOut(Employee employee) {
        LocalDate today = LocalDate.now();
        LocalTime now   = LocalTime.now();

        Attendance attendance = attendanceRepository
                .findByEmployeeAndDate(employee, today)
                .orElseThrow(() -> new RuntimeException("No check-in found for today"));

        if (attendance.getCheckOutTime() != null) {
            throw new RuntimeException("Already checked out today");
        }

        attendance.setCheckOutTime(now);
        Attendance saved = attendanceRepository.save(attendance);
        auditLogRepository.save(new AuditLog(
                employee.getUser().getUsername(), "CHECK_OUT",
                "Check-out at " + now + ", worked " + saved.getWorkingHoursFormatted()));
        return saved;
    }

    // -------------------------------------------------------
    // History queries
    // -------------------------------------------------------
    public List<Attendance> getEmployeeAttendance(Employee employee) {
        return attendanceRepository.findByEmployee(employee);
    }

    public List<Attendance> getEmployeeAttendanceByRange(
            Employee employee, LocalDate start, LocalDate end) {
        return attendanceRepository.findByEmployeeAndDateBetween(employee, start, end);
    }

    public List<Attendance> getAttendanceByDateRange(LocalDate start, LocalDate end) {
        return attendanceRepository.findByDateBetween(start, end);
    }

    // -------------------------------------------------------
    // Dashboard stats
    // -------------------------------------------------------
    public long countPresentToday() {
        return attendanceRepository.countPresentByDate(LocalDate.now());
    }

    public long countLateToday() {
        return attendanceRepository.countByDateAndStatus(
                LocalDate.now(), AttendanceStatus.LATE);
    }

    public long countAbsentToday() {
        long totalActive = employeeRepository.countByActive(true);
        long present     = countPresentToday();
        return Math.max(0, totalActive - present);
    }

    // -------------------------------------------------------
    // Auto-mark absent (called by scheduler)
    // -------------------------------------------------------
    public void autoMarkAbsent() {
        LocalDate today = LocalDate.now();
        List<Employee> employees = employeeRepository.findByActive(true);
        for (Employee emp : employees) {
            Optional<Attendance> opt =
                    attendanceRepository.findByEmployeeAndDate(emp, today);
            if (opt.isEmpty()) {
                Attendance a = new Attendance();
                a.setEmployee(emp);
                a.setDate(today);
                a.setStatus(AttendanceStatus.ABSENT);
                a.setRemarks("Auto-marked absent");
                attendanceRepository.save(a);
            }
        }
    }

    // -------------------------------------------------------
    // Weekly chart data
    // -------------------------------------------------------
    public List<Map<String, Object>> getWeeklyChartData() {
        List<Map<String, Object>> data = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            Map<String, Object> day = new HashMap<>();
            day.put("date",    date.toString());
            day.put("dayName", date.getDayOfWeek().toString().substring(0, 3));
            day.put("present", attendanceRepository.countPresentByDate(date));
            day.put("absent",  attendanceRepository.countByDateAndStatus(date, AttendanceStatus.ABSENT));
            day.put("late",    attendanceRepository.countByDateAndStatus(date, AttendanceStatus.LATE));
            data.add(day);
        }
        return data;
    }
}
