package com.attendance.controller;

import com.attendance.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@Controller
@RequestMapping("/admin/reports")
public class ReportController {

    @Autowired private ReportService reportService;

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @RequestParam(defaultValue = "") String start,
            @RequestParam(defaultValue = "") String end) throws Exception {

        LocalDate startDate = start.isEmpty() ? LocalDate.now().withDayOfMonth(1) : LocalDate.parse(start);
        LocalDate endDate = end.isEmpty() ? LocalDate.now() : LocalDate.parse(end);

        byte[] pdf = reportService.generateAttendancePdf(startDate, endDate);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment",
            "attendance-report-" + startDate + "-to-" + endDate + ".pdf");

        return ResponseEntity.ok().headers(headers).body(pdf);
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> downloadExcel(
            @RequestParam(defaultValue = "") String start,
            @RequestParam(defaultValue = "") String end) throws Exception {

        LocalDate startDate = start.isEmpty() ? LocalDate.now().withDayOfMonth(1) : LocalDate.parse(start);
        LocalDate endDate = end.isEmpty() ? LocalDate.now() : LocalDate.parse(end);

        byte[] excel = reportService.generateAttendanceExcel(startDate, endDate);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDispositionFormData("attachment",
            "attendance-report-" + startDate + "-to-" + endDate + ".xlsx");

        return ResponseEntity.ok().headers(headers).body(excel);
    }
}
