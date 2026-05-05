package com.attendance.controller;

import com.attendance.entity.Attendance;
import com.attendance.entity.Employee;
import com.attendance.service.AttendanceService;
import com.attendance.service.EmployeeService;
import com.attendance.service.LeaveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    @Autowired private EmployeeService   employeeService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private LeaveService      leaveService;

    // GET /api/employees
    @GetMapping("/employees")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getEmployees() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Employee e : employeeService.getAllEmployees()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id",          e.getId());
            m.put("code",        e.getEmployeeCode());
            m.put("name",        e.getFullName());
            m.put("email",       e.getEmail());
            m.put("department",  e.getDepartment());
            m.put("designation", e.getDesignation());
            m.put("active",      e.isActive());
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    // GET /api/attendance?date=YYYY-MM-DD
    @GetMapping("/attendance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAttendance(
            @RequestParam(defaultValue = "") String date) {
        LocalDate d = date.isEmpty() ? LocalDate.now() : LocalDate.parse(date);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Attendance a : attendanceService.getAttendanceByDateRange(d, d)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id",           a.getId());
            m.put("employeeName", a.getEmployee().getFullName());
            m.put("date",         a.getDate().toString());
            m.put("checkIn",      a.getCheckInTime() != null ? a.getCheckInTime().toString() : null);
            m.put("checkOut",     a.getCheckOutTime() != null ? a.getCheckOutTime().toString() : null);
            m.put("status",       a.getStatus().toString());
            m.put("workingHours", a.getWorkingHoursFormatted());
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    // GET /api/dashboard/stats
    @GetMapping("/dashboard/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalEmployees", employeeService.getTotalCount());
        stats.put("presentToday",   attendanceService.countPresentToday());
        stats.put("absentToday",    attendanceService.countAbsentToday());
        stats.put("lateToday",      attendanceService.countLateToday());
        stats.put("onLeave",        leaveService.countOnLeaveToday());
        stats.put("pendingLeaves",  leaveService.countPendingLeaves());
        stats.put("weeklyData",     attendanceService.getWeeklyChartData());
        return ResponseEntity.ok(stats);
    }

    // POST /api/attendance/checkin  (for external integrations)
    @PostMapping("/attendance/checkin")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
    public ResponseEntity<String> apiCheckin() {
        return ResponseEntity.ok("Use /employee/checkin for web check-in");
    }
}
