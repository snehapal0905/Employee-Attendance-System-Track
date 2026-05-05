package com.attendance;

import com.attendance.entity.Attendance;
import com.attendance.entity.Attendance.AttendanceStatus;
import com.attendance.entity.Employee;
import com.attendance.entity.Role;
import com.attendance.entity.User;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.EmployeeRepository;
import com.attendance.repository.RoleRepository;
import com.attendance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired private RoleRepository       roleRepository;
    @Autowired private UserRepository       userRepository;
    @Autowired private EmployeeRepository   employeeRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private PasswordEncoder      passwordEncoder;

    @Override
    public void run(String... args) {

        // 1. Roles
        Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_ADMIN")));
        Role empRole   = roleRepository.findByName("ROLE_EMPLOYEE")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_EMPLOYEE")));
        

        // 2. Admin account
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@company.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.getRoles().add(adminRole);
            userRepository.save(admin);
            System.out.println("=== Admin created  →  admin / admin123 ===");
        }

        // 3. Sample employees
        // columns: firstName, lastName, email, department, designation, code, username
        String[][] empData = {
            {"John",   "Doe",      "john.doe@company.com",   "Engineering", "Senior Developer",    "EMP0001", "john"},
            {"Sarah",  "Smith",    "sarah.smith@company.com","HR",          "HR Manager",           "EMP0002", "sarah"},
            {"Mike",   "Johnson",  "mike.j@company.com",     "Finance",     "Accountant",           "EMP0003", "mike"},
            {"Emily",  "Davis",    "emily.d@company.com",    "Engineering", "Junior Developer",     "EMP0004", "emily"},
            {"Robert", "Brown",    "robert.b@company.com",   "Marketing",   "Marketing Lead",       "EMP0005", "robert"},
            {"Lisa",   "Wilson",   "lisa.w@company.com",     "Engineering", "QA Engineer",          "EMP0006", "lisa"},
            {"David",  "Taylor",   "david.t@company.com",    "Operations",  "Operations Manager",   "EMP0007", "david"},
            {"Emma",   "Martinez", "emma.m@company.com",     "Design",      "UI/UX Designer",       "EMP0008", "emma"},
        };

        List<Employee> savedEmployees = new ArrayList<>();
        Random rand = new Random();

        for (String[] e : empData) {
            if (!userRepository.existsByUsername(e[6])) {
                User u = new User();
                u.setUsername(e[6]);
                u.setEmail(e[2]);
                u.setPassword(passwordEncoder.encode("password123"));
                u.getRoles().add(empRole);
                u = userRepository.save(u);

                Employee emp = new Employee();
                emp.setFirstName(e[0]);
                emp.setLastName(e[1]);
                emp.setEmail(e[2]);
                emp.setDepartment(e[3]);
                emp.setDesignation(e[4]);
                emp.setEmployeeCode(e[5]);
                emp.setJoiningDate(LocalDate.now().minusMonths(rand.nextInt(24) + 1));
                emp.setUser(u);
                savedEmployees.add(employeeRepository.save(emp));
            }
        }

        // 4. Generate sample attendance for last 7 weekdays
        List<Employee> allEmps = employeeRepository.findAll();
        for (int d = 6; d >= 1; d--) {
            LocalDate date = LocalDate.now().minusDays(d);
            // Skip weekends
            if (date.getDayOfWeek() == DayOfWeek.SATURDAY
                    || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            for (Employee emp : allEmps) {
                Optional<Attendance> existing =
                        attendanceRepository.findByEmployeeAndDate(emp, date);
                if (existing.isPresent()) continue;

                Attendance a = new Attendance();
                a.setEmployee(emp);
                a.setDate(date);

                int r = rand.nextInt(10);
                if (r < 7) {          // ~70% present
                    int delayMin = rand.nextInt(45); // 0–44 min after 8:45
                    LocalTime checkIn = LocalTime.of(8, 45).plusMinutes(delayMin);
                    a.setCheckInTime(checkIn);
                    a.setCheckOutTime(LocalTime.of(17, 30).plusMinutes(rand.nextInt(60)));
                    // Late if after 09:15
                    a.setStatus(checkIn.isAfter(LocalTime.of(9, 15))
                            ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);
                } else if (r < 9) {   // ~20% absent
                    a.setStatus(AttendanceStatus.ABSENT);
                } else {               // ~10% on leave
                    a.setStatus(AttendanceStatus.ON_LEAVE);
                }
                attendanceRepository.save(a);
            }
        }

        System.out.println("=== Sample data initialised ===");
        System.out.println("=== Employee logins: john/password123, sarah/password123, etc. ===");
    }
}
