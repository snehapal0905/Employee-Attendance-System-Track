package com.attendance.service;

import com.attendance.entity.Attendance;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.EmployeeRepository;

// iText PDF imports
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

// Apache POI Excel imports - use fully qualified name for Font to avoid collision
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReportService {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    // -------------------------------------------------------
    // PDF Report
    // -------------------------------------------------------
    public byte[] generateAttendancePdf(LocalDate start, LocalDate end)
            throws DocumentException, IOException {

        Document document = new Document(PageSize.A4.rotate());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter.getInstance(document, out);
        document.open();

        // Title
        Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD,
                new BaseColor(30, 90, 180));
        Paragraph title = new Paragraph("Attendance Report", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);

        Font subFont = new Font(Font.FontFamily.HELVETICA, 12, Font.NORMAL, BaseColor.GRAY);
        Paragraph period = new Paragraph(
                "Period: " + start.format(FORMATTER) + " to " + end.format(FORMATTER), subFont);
        period.setAlignment(Element.ALIGN_CENTER);
        period.setSpacingAfter(20);
        document.add(period);

        // Table
        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.5f, 2.5f, 2f, 1.5f, 1.5f, 1.5f, 1.5f});

        String[] headers = {"Date", "Employee", "Department",
                            "Check In", "Check Out", "Hours", "Status"};
        BaseColor headerColor = new BaseColor(30, 90, 180);
        Font headerFont = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE);

        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(headerColor);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(8);
            table.addCell(cell);
        }

        List<Attendance> attendances = attendanceRepository.findByDateBetween(start, end);
        Font cellFont = new Font(Font.FontFamily.HELVETICA, 9);

        for (Attendance a : attendances) {
            table.addCell(new PdfPCell(
                    new Phrase(a.getDate().format(FORMATTER), cellFont)));
            table.addCell(new PdfPCell(
                    new Phrase(a.getEmployee().getFullName(), cellFont)));
            table.addCell(new PdfPCell(
                    new Phrase(a.getEmployee().getDepartment() != null
                            ? a.getEmployee().getDepartment() : "-", cellFont)));
            table.addCell(new PdfPCell(
                    new Phrase(a.getCheckInTime() != null
                            ? a.getCheckInTime().format(TIME_FORMATTER) : "-", cellFont)));
            table.addCell(new PdfPCell(
                    new Phrase(a.getCheckOutTime() != null
                            ? a.getCheckOutTime().format(TIME_FORMATTER) : "-", cellFont)));
            table.addCell(new PdfPCell(
                    new Phrase(a.getWorkingHoursFormatted(), cellFont)));

            PdfPCell statusCell = new PdfPCell(
                    new Phrase(a.getStatus().toString(), cellFont));
            switch (a.getStatus()) {
                case PRESENT:
                    statusCell.setBackgroundColor(new BaseColor(200, 245, 200));
                    break;
                case LATE:
                    statusCell.setBackgroundColor(new BaseColor(255, 243, 200));
                    break;
                case ABSENT:
                    statusCell.setBackgroundColor(new BaseColor(255, 200, 200));
                    break;
                default:
                    statusCell.setBackgroundColor(BaseColor.LIGHT_GRAY);
                    break;
            }
            table.addCell(statusCell);
        }

        document.add(table);
        document.close();
        return out.toByteArray();
    }

    // -------------------------------------------------------
    // Excel Report
    // -------------------------------------------------------
    public byte[] generateAttendanceExcel(LocalDate start, LocalDate end) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Attendance Report");

        // Use fully-qualified POI Font to avoid clash with iText Font
        CellStyle headerStyle = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font poiFont = workbook.createFont();
        poiFont.setBold(true);
        poiFont.setFontHeightInPoints((short) 11);
        headerStyle.setFont(poiFont);
        headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        String[] headers = {"Date", "Employee Code", "Employee Name",
                            "Department", "Designation",
                            "Check In", "Check Out", "Working Hours", "Status"};

        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        List<Attendance> attendances = attendanceRepository.findByDateBetween(start, end);
        int rowNum = 1;
        for (Attendance a : attendances) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(a.getDate().toString());
            row.createCell(1).setCellValue(
                    a.getEmployee().getEmployeeCode() != null
                    ? a.getEmployee().getEmployeeCode() : "");
            row.createCell(2).setCellValue(a.getEmployee().getFullName());
            row.createCell(3).setCellValue(
                    a.getEmployee().getDepartment() != null
                    ? a.getEmployee().getDepartment() : "");
            row.createCell(4).setCellValue(
                    a.getEmployee().getDesignation() != null
                    ? a.getEmployee().getDesignation() : "");
            row.createCell(5).setCellValue(
                    a.getCheckInTime() != null
                    ? a.getCheckInTime().format(TIME_FORMATTER) : "");
            row.createCell(6).setCellValue(
                    a.getCheckOutTime() != null
                    ? a.getCheckOutTime().format(TIME_FORMATTER) : "");
            row.createCell(7).setCellValue(a.getWorkingHoursFormatted());
            row.createCell(8).setCellValue(a.getStatus().toString());
        }

        // Auto-size columns after data is filled
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        workbook.write(out);
        workbook.close();
        return out.toByteArray();
    }
}
