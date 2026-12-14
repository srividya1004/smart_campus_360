package com.smartcampus.service;

import com.smartcampus.entity.PlacementApplication;
import com.smartcampus.entity.PlacementDrive;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class PlacementExcelExportService {

    private static final String[] HEADERS = {
            "Student ID",
            "Student name",
            "Email",
            "Phone",
            "Department",
            "Semester",
            "CGPA",
            "Job role",
            "Company",
            "Application date",
            "Application status",
            "Resume reference"
    };

    public byte[] exportDriveApplicants(PlacementDrive drive, List<PlacementApplication> applications) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String rawSheetName = drive.getCompany().getCompanyName() + " - " + drive.getJobRole();
            String safeSheetName = sanitizeSheetName(rawSheetName);
            Sheet sheet = workbook.createSheet(safeSheetName);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < HEADERS.length; col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(HEADERS[col]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (PlacementApplication app : applications) {
                Row row = sheet.createRow(rowIdx++);
                String studentIdentifier = app.getStudent().getRollNumber() != null && !app.getStudent().getRollNumber().isBlank()
                        ? app.getStudent().getRollNumber()
                        : String.valueOf(app.getStudent().getId());
                String phone = app.getStudent().getPhone() != null && !app.getStudent().getPhone().isBlank()
                        ? app.getStudent().getPhone()
                        : "-";
                String resumeReference = app.getResumeFileName() != null && !app.getResumeFileName().isBlank()
                        ? "App#" + app.getId() + " - " + app.getResumeFileName()
                        : "Not Uploaded";

                row.createCell(0).setCellValue(studentIdentifier);
                row.createCell(1).setCellValue(safe(app.getStudent().getName()));
                row.createCell(2).setCellValue(safe(app.getStudent().getEmail()));
                row.createCell(3).setCellValue(phone);
                row.createCell(4).setCellValue(safe(app.getStudent().getDepartment()));
                if (app.getStudent().getSemester() != null) {
                    row.createCell(5).setCellValue(app.getStudent().getSemester());
                } else {
                    row.createCell(5).setCellValue("-");
                }
                if (app.getStudentCgpa() != null) {
                    row.createCell(6).setCellValue(app.getStudentCgpa());
                } else {
                    row.createCell(6).setCellValue("-");
                }
                row.createCell(7).setCellValue(safe(app.getPlacementDrive().getJobRole()));
                row.createCell(8).setCellValue(safe(app.getPlacementDrive().getCompany().getCompanyName()));
                row.createCell(9).setCellValue(app.getApplicationDate() != null ? app.getApplicationDate().toString() : "-");
                row.createCell(10).setCellValue(app.getStatus() != null ? app.getStatus().name() : "-");
                row.createCell(11).setCellValue(resumeReference);
            }

            for (int col = 0; col < HEADERS.length; col++) {
                sheet.autoSizeColumn(col);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to generate Excel export workbook", ex);
        }
    }

    private String sanitizeSheetName(String raw) {
        String cleaned = raw.replaceAll("[\\\\/?*\\[\\]:]", " ").trim();
        if (cleaned.isEmpty()) {
            return "Applicants";
        }
        return cleaned.length() > 31 ? cleaned.substring(0, 31) : cleaned;
    }

    private String safe(String value) {
        return value == null ? "-" : value;
    }
}
