package com.attendance.controller;

import com.attendance.entity.Attendance;
import com.attendance.entity.Employee;
import com.attendance.entity.Leave;
import com.attendance.entity.User;
import com.attendance.repository.UserRepository;
import com.attendance.service.AttendanceService;
import com.attendance.service.EmployeeService;
import com.attendance.service.LeaveService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Optional;

@Controller
@RequestMapping("/employee")
public class EmployeeController {

    @Autowired private EmployeeService   employeeService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private LeaveService      leaveService;
    @Autowired private UserRepository    userRepository;

    // -------------------------------------------------------
    // Helper: get current logged-in employee
    // -------------------------------------------------------
    private Employee getCurrentEmployee(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return employeeService.getEmployeeByUser(user)
                .orElseThrow(() -> new RuntimeException("Employee profile not found"));
    }

    // -------------------------------------------------------
    // Dashboard
    // -------------------------------------------------------
    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        Employee employee = getCurrentEmployee(auth);
        Optional<Attendance> todayAtt =
                attendanceService.getTodayAttendanceForEmployee(employee);

        model.addAttribute("employee",   employee);
        model.addAttribute("todayAttendance", todayAtt.orElse(null));
        model.addAttribute("checkedIn",
                todayAtt.map(a -> a.getCheckInTime() != null).orElse(false));
        model.addAttribute("checkedOut",
                todayAtt.map(a -> a.getCheckOutTime() != null).orElse(false));
        model.addAttribute("recentAttendance",
                attendanceService.getEmployeeAttendanceByRange(
                        employee, LocalDate.now().minusDays(7), LocalDate.now()));
        model.addAttribute("pendingLeaves",
                leaveService.getEmployeeLeaves(employee).stream()
                        .filter(l -> l.getStatus() == Leave.LeaveStatus.PENDING)
                        .count());
        return "employee/dashboard";
    }

    // -------------------------------------------------------
    // Check-In
    // -------------------------------------------------------
    @PostMapping("/checkin")
    public String checkIn(Authentication auth,
                          HttpServletRequest request,
                          RedirectAttributes ra) {
        try {
            Employee employee = getCurrentEmployee(auth);
            attendanceService.checkIn(employee, request.getRemoteAddr());
            ra.addFlashAttribute("success", "Check-in recorded successfully!");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/employee/dashboard";
    }

    // -------------------------------------------------------
    // Check-Out
    // -------------------------------------------------------
    @PostMapping("/checkout")
    public String checkOut(Authentication auth, RedirectAttributes ra) {
        try {
            Employee employee = getCurrentEmployee(auth);
            attendanceService.checkOut(employee);
            ra.addFlashAttribute("success", "Check-out recorded successfully!");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/employee/dashboard";
    }

    // -------------------------------------------------------
    // Attendance history
    // -------------------------------------------------------
    @GetMapping("/attendance")
    public String attendance(Authentication auth,
                             @RequestParam(required = false) String start,
                             @RequestParam(required = false) String end,
                             Model model) {
        Employee employee  = getCurrentEmployee(auth);
        LocalDate startDate = (start != null && !start.isEmpty())
                ? LocalDate.parse(start) : LocalDate.now().minusMonths(1);
        LocalDate endDate   = (end != null && !end.isEmpty())
                ? LocalDate.parse(end) : LocalDate.now();

        model.addAttribute("employee",   employee);
        model.addAttribute("attendances",
                attendanceService.getEmployeeAttendanceByRange(employee, startDate, endDate));
        model.addAttribute("startDate",  startDate);
        model.addAttribute("endDate",    endDate);
        return "employee/attendance";
    }

    // -------------------------------------------------------
    // Leave
    // -------------------------------------------------------
    @GetMapping("/leaves")
    public String leaves(Authentication auth, Model model) {
        Employee employee = getCurrentEmployee(auth);
        model.addAttribute("employee", employee);
        model.addAttribute("leaves",   leaveService.getEmployeeLeaves(employee));
        model.addAttribute("newLeave", new Leave());
        return "employee/leaves";
    }

    @PostMapping("/leaves/apply")
    public String applyLeave(Authentication auth,
                             @ModelAttribute Leave leave,
                             RedirectAttributes ra) {
        try {
            Employee employee = getCurrentEmployee(auth);
            leave.setEmployee(employee);
            leaveService.applyLeave(leave, auth.getName());
            ra.addFlashAttribute("success", "Leave application submitted!");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/employee/leaves";
    }

    // -------------------------------------------------------
    // Profile
    // -------------------------------------------------------
    @GetMapping("/profile")
    public String profile(Authentication auth, Model model) {
        model.addAttribute("employee", getCurrentEmployee(auth));
        return "employee/profile";
    }
}
