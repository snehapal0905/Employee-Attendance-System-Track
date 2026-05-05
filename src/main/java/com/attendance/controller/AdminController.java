package com.attendance.controller;

import com.attendance.entity.Employee;
import com.attendance.entity.User;
import com.attendance.repository.AuditLogRepository;
import com.attendance.repository.UserRepository;
import com.attendance.service.AttendanceService;
import com.attendance.service.EmployeeService;
import com.attendance.service.LeaveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired private EmployeeService employeeService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private LeaveService leaveService;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private UserRepository userRepository;

    // -------------------------------------------------------
    // Dashboard
    // -------------------------------------------------------
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalEmployees",  employeeService.getTotalCount());
        model.addAttribute("presentToday",    attendanceService.countPresentToday());
        model.addAttribute("absentToday",     attendanceService.countAbsentToday());
        model.addAttribute("lateToday",       attendanceService.countLateToday());
        model.addAttribute("onLeave",         leaveService.countOnLeaveToday());
        model.addAttribute("pendingLeaves",   leaveService.countPendingLeaves());
        model.addAttribute("todayAttendance", attendanceService.getTodayAttendance());
        model.addAttribute("recentLeaves",    leaveService.getPendingLeaves());
        model.addAttribute("weeklyData",      attendanceService.getWeeklyChartData());
        model.addAttribute("recentLogs",
                auditLogRepository.findAllByOrderByTimestampDesc(PageRequest.of(0, 10)));
        model.addAttribute("upcomingHolidays", getUpcomingHolidays());
        return "admin/dashboard";
    }

    private List<String[]> getUpcomingHolidays() {
        return List.of(
            new String[]{"2026-03-25", "Holi"},
            new String[]{"2026-04-14", "Ambedkar Jayanti"},
            new String[]{"2026-08-15", "Independence Day"},
            new String[]{"2026-10-02", "Gandhi Jayanti"},
            new String[]{"2026-11-14", "Diwali"}
        );
    }

    // -------------------------------------------------------
    // Employee Management
    // -------------------------------------------------------
    @GetMapping("/employees")
    public String employees(@RequestParam(required = false) String search, Model model) {
        List<Employee> employees = (search != null && !search.isEmpty())
                ? employeeService.searchEmployees(search)
                : employeeService.getAllEmployees();
        model.addAttribute("employees", employees);
        model.addAttribute("search", search);
        return "admin/employees";
    }

    @GetMapping("/employees/add")
    public String addEmployeeForm(Model model) {
        model.addAttribute("employee", new Employee());
        model.addAttribute("departments", employeeService.getAllDepartments());
        return "admin/employee-form";
    }

    @PostMapping("/employees/add")
    public String addEmployee(@ModelAttribute Employee employee,
                              @RequestParam String username,
                              @RequestParam String password,
                              Authentication auth,
                              RedirectAttributes ra) {
        try {
            employeeService.createEmployee(employee, username, password, auth.getName());
            ra.addFlashAttribute("success", "Employee added successfully!");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/employees";
    }

    @GetMapping("/employees/edit/{id}")
    public String editEmployeeForm(@PathVariable Long id, Model model) {
        Employee emp = employeeService.getEmployeeById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found"));
        model.addAttribute("employee", emp);
        model.addAttribute("departments", employeeService.getAllDepartments());
        return "admin/employee-form";
    }

    @PostMapping("/employees/edit/{id}")
    public String editEmployee(@PathVariable Long id,
                               @ModelAttribute Employee employee,
                               Authentication auth,
                               RedirectAttributes ra) {
        employee.setId(id);
        employeeService.updateEmployee(employee, auth.getName());
        ra.addFlashAttribute("success", "Employee updated successfully!");
        return "redirect:/admin/employees";
    }

    @PostMapping("/employees/delete/{id}")
    public String deleteEmployee(@PathVariable Long id,
                                 Authentication auth,
                                 RedirectAttributes ra) {
        employeeService.deleteEmployee(id, auth.getName());
        ra.addFlashAttribute("success", "Employee deactivated successfully!");
        return "redirect:/admin/employees";
    }

    // -------------------------------------------------------
    // Attendance
    // -------------------------------------------------------
    @GetMapping("/attendance")
    public String attendance(@RequestParam(required = false) String date, Model model) {
        LocalDate selectedDate = (date != null && !date.isEmpty())
                ? LocalDate.parse(date) : LocalDate.now();
        model.addAttribute("attendances",
                attendanceService.getAttendanceByDateRange(selectedDate, selectedDate));
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("employees", employeeService.getActiveEmployees());
        return "admin/attendance";
    }

    // -------------------------------------------------------
    // Leaves
    // -------------------------------------------------------
    @GetMapping("/leaves")
    public String leaves(Model model) {
        model.addAttribute("leaves", leaveService.getAllLeaves());
        model.addAttribute("pendingLeaves", leaveService.getPendingLeaves());
        return "admin/leaves";
    }

    @PostMapping("/leaves/{id}/approve")
    public String approveLeave(@PathVariable Long id,
                               @RequestParam(defaultValue = "Approved") String remarks,
                               Authentication auth,
                               RedirectAttributes ra) {
        try {
            User admin = getUser(auth.getName());
            leaveService.approveLeave(id, remarks, admin);
            ra.addFlashAttribute("success", "Leave approved!");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/leaves";
    }

    @PostMapping("/leaves/{id}/reject")
    public String rejectLeave(@PathVariable Long id,
                              @RequestParam(defaultValue = "Rejected") String remarks,
                              Authentication auth,
                              RedirectAttributes ra) {
        try {
            User admin = getUser(auth.getName());
            leaveService.rejectLeave(id, remarks, admin);
            ra.addFlashAttribute("success", "Leave rejected.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/leaves";
    }

    // -------------------------------------------------------
    // Reports
    // -------------------------------------------------------
    @GetMapping("/reports")
    public String reports(Model model) {
        model.addAttribute("today", LocalDate.now());
        return "admin/reports";
    }

    // -------------------------------------------------------
    // Audit Logs
    // -------------------------------------------------------
    @GetMapping("/audit")
    public String auditLogs(Model model) {
        model.addAttribute("logs",
                auditLogRepository.findAllByOrderByTimestampDesc(PageRequest.of(0, 100)));
        return "admin/audit";
    }

    // -------------------------------------------------------
    // Helper
    // -------------------------------------------------------
    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
    }
}
