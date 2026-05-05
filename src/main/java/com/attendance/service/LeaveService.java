package com.attendance.service;

import com.attendance.entity.Attendance;
import com.attendance.entity.Attendance.AttendanceStatus;
import com.attendance.entity.Leave;
import com.attendance.entity.Leave.LeaveStatus;
import com.attendance.entity.User;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.AuditLogRepository;
import com.attendance.repository.LeaveRepository;
import com.attendance.entity.AuditLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class LeaveService {

    @Autowired private LeaveRepository leaveRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    public Leave applyLeave(Leave leave, String currentUser) {
        leave.setStatus(LeaveStatus.PENDING);
        // appliedOn is set by @PrePersist in Leave entity
        Leave saved = leaveRepository.save(leave);
        auditLogRepository.save(new AuditLog(currentUser, "APPLY_LEAVE",
                "Applied leave from " + leave.getStartDate() + " to " + leave.getEndDate()));
        return saved;
    }

    public Leave approveLeave(Long leaveId, String adminRemarks, User admin) {
        Leave leave = leaveRepository.findById(leaveId)
                .orElseThrow(() -> new RuntimeException("Leave not found: " + leaveId));

        leave.setStatus(LeaveStatus.APPROVED);
        leave.setAdminRemarks(adminRemarks);
        leave.setReviewedBy(admin);
        leave.setReviewedOn(LocalDateTime.now());

        // Mark attendance as ON_LEAVE for each day in leave period
        LocalDate date = leave.getStartDate();
        while (!date.isAfter(leave.getEndDate())) {
            Optional<Attendance> existing =
                    attendanceRepository.findByEmployeeAndDate(leave.getEmployee(), date);
            Attendance a = existing.orElse(new Attendance());
            a.setEmployee(leave.getEmployee());
            a.setDate(date);
            a.setStatus(AttendanceStatus.ON_LEAVE);
            attendanceRepository.save(a);
            date = date.plusDays(1);
        }

        Leave saved = leaveRepository.save(leave);
        auditLogRepository.save(new AuditLog(
                admin.getUsername(), "APPROVE_LEAVE",
                "Approved leave for " + leave.getEmployee().getFullName()));
        return saved;
    }

    public Leave rejectLeave(Long leaveId, String adminRemarks, User admin) {
        Leave leave = leaveRepository.findById(leaveId)
                .orElseThrow(() -> new RuntimeException("Leave not found: " + leaveId));

        leave.setStatus(LeaveStatus.REJECTED);
        leave.setAdminRemarks(adminRemarks);
        leave.setReviewedBy(admin);
        leave.setReviewedOn(LocalDateTime.now());

        Leave saved = leaveRepository.save(leave);
        auditLogRepository.save(new AuditLog(
                admin.getUsername(), "REJECT_LEAVE",
                "Rejected leave for " + leave.getEmployee().getFullName()));
        return saved;
    }

    public List<Leave> getAllLeaves() {
        return leaveRepository.findAll();
    }

    public List<Leave> getPendingLeaves() {
        return leaveRepository.findByStatus(LeaveStatus.PENDING);
    }

    public List<Leave> getEmployeeLeaves(com.attendance.entity.Employee employee) {
        return leaveRepository.findByEmployee(employee);
    }

    public Optional<Leave> getLeaveById(Long id) {
        return leaveRepository.findById(id);
    }

    public long countPendingLeaves() {
        return leaveRepository.countByStatus(LeaveStatus.PENDING);
    }

    public long countOnLeaveToday() {
        LocalDate today = LocalDate.now();
        LocalDate monthAgo = today.minusMonths(1);
        return leaveRepository.findByStartDateBetween(monthAgo, today)
                .stream()
                .filter(l -> l.getStatus() == LeaveStatus.APPROVED)
                .filter(l -> !today.isBefore(l.getStartDate()) && !today.isAfter(l.getEndDate()))
                .count();
    }
}
