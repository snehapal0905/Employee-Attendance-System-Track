package com.attendance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Duration;

@Entity
@Table(name = "attendance")
@Getter
@Setter
@NoArgsConstructor
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate date;

    private LocalTime checkInTime;
    private LocalTime checkOutTime;

    @Enumerated(EnumType.STRING)
    private AttendanceStatus status = AttendanceStatus.ABSENT;

    private String remarks;
    private String ipAddress;

    public enum AttendanceStatus {
        PRESENT, LATE, ABSENT, ON_LEAVE, HALF_DAY
    }

    public long getWorkingMinutes() {
        if (checkInTime != null && checkOutTime != null) {
            return Duration.between(checkInTime, checkOutTime).toMinutes();
        }
        return 0;
    }

    public String getWorkingHoursFormatted() {
        long minutes = getWorkingMinutes();
        if (minutes <= 0) return "0h 0m";
        return (minutes / 60) + "h " + (minutes % 60) + "m";
    }
}
