package com.smartcampus.service;

import com.smartcampus.entity.ApplicationStatus;
import com.smartcampus.entity.DriveStatus;
import com.smartcampus.entity.PlacementApplication;
import com.smartcampus.entity.PlacementCompany;
import com.smartcampus.entity.PlacementDrive;
import com.smartcampus.entity.Student;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlacementExcelExportServiceTest {

    @Test
    void exportsAuthenticXlsxWithRequiredApplicantColumns() throws Exception {
        PlacementExcelExportService service = new PlacementExcelExportService();

        PlacementCompany company = new PlacementCompany();
        ReflectionTestUtils.setField(company, "id", 1L);
        company.setCompanyName("Acme Corp");
        company.setLocation("Hyderabad");

        PlacementDrive drive = new PlacementDrive();
        ReflectionTestUtils.setField(drive, "id", 10L);
        drive.setCompany(company);
        drive.setJobRole("Java Backend Engineer");
        drive.setStatus(DriveStatus.OPEN);

        Student student = new Student();
        ReflectionTestUtils.setField(student, "id", 5L);
        student.setRollNumber("CS2026-01");
        student.setName("Ananya Rao");
        student.setEmail("ananya@campus.edu");
        student.setPhone("9876543210");
        student.setDepartment("Computer Science");
        student.setSemester(7);

        PlacementApplication app = new PlacementApplication();
        ReflectionTestUtils.setField(app, "id", 88L);
        app.setStudent(student);
        app.setPlacementDrive(drive);
        app.setApplicationDate(LocalDate.of(2026, 12, 10));
        app.setStudentCgpa(8.75);
        app.setStatus(ApplicationStatus.SHORTLISTED);
        app.setResumeFileName("ananya_resume.pdf");

        byte[] bytes = service.exportDriveApplicants(drive, List.of(app));
        assertThat(bytes).isNotEmpty();

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(1);
            Sheet sheet = wb.getSheetAt(0);
            Row header = sheet.getRow(0);
            assertThat(header.getCell(0).getStringCellValue()).isEqualTo("Student ID");
            assertThat(header.getCell(1).getStringCellValue()).isEqualTo("Student name");
            assertThat(header.getCell(2).getStringCellValue()).isEqualTo("Email");
            assertThat(header.getCell(3).getStringCellValue()).isEqualTo("Phone");
            assertThat(header.getCell(4).getStringCellValue()).isEqualTo("Department");
            assertThat(header.getCell(5).getStringCellValue()).isEqualTo("Semester");
            assertThat(header.getCell(6).getStringCellValue()).isEqualTo("CGPA");
            assertThat(header.getCell(7).getStringCellValue()).isEqualTo("Job role");
            assertThat(header.getCell(8).getStringCellValue()).isEqualTo("Company");
            assertThat(header.getCell(9).getStringCellValue()).isEqualTo("Application date");
            assertThat(header.getCell(10).getStringCellValue()).isEqualTo("Application status");
            assertThat(header.getCell(11).getStringCellValue()).isEqualTo("Resume reference");

            Row data = sheet.getRow(1);
            assertThat(data.getCell(0).getStringCellValue()).isEqualTo("CS2026-01");
            assertThat(data.getCell(1).getStringCellValue()).isEqualTo("Ananya Rao");
            assertThat(data.getCell(2).getStringCellValue()).isEqualTo("ananya@campus.edu");
            assertThat(data.getCell(3).getStringCellValue()).isEqualTo("9876543210");
            assertThat(data.getCell(4).getStringCellValue()).isEqualTo("Computer Science");
            assertThat((int) data.getCell(5).getNumericCellValue()).isEqualTo(7);
            assertThat(data.getCell(6).getNumericCellValue()).isEqualTo(8.75);
            assertThat(data.getCell(7).getStringCellValue()).isEqualTo("Java Backend Engineer");
            assertThat(data.getCell(8).getStringCellValue()).isEqualTo("Acme Corp");
            assertThat(data.getCell(9).getStringCellValue()).isEqualTo("2026-12-10");
            assertThat(data.getCell(10).getStringCellValue()).isEqualTo("SHORTLISTED");
            assertThat(data.getCell(11).getStringCellValue()).contains("ananya_resume.pdf");
        }
    }
}
