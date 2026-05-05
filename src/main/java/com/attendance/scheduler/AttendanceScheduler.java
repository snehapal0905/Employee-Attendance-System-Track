package com.attendance.scheduler;

import com.attendance.service.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class AttendanceScheduler {

    @Autowired
    private AttendanceService attendanceService;

    /**
     * Auto-mark absent employees at 11:00 AM every weekday
     * Cron: second minute hour day month weekday
     */
    @Scheduled(cron = "0 0 11 * * MON-FRI")
    public void autoMarkAbsent() {
        System.out.println("[SCHEDULER] Auto-marking absent employees at " + LocalDateTime.now());
        attendanceService.autoMarkAbsent();
    }

    /**
     * Daily cleanup log at midnight
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void dailyLog() {
        System.out.println("[SCHEDULER] Daily attendance cycle reset at " + LocalDateTime.now());
    }
}
