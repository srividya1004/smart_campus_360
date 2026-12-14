package com.smartcampus.dto;

import java.util.List;

public class StudentAcademicDashboardDto {

    private Long studentId;
    private String rollNumber;
    private String studentName;
    private String department;
    private Integer semester;
    private String section;

    private long totalClasses;
    private long attendedClasses;
    private long absentClasses;
    private double overallAttendancePercentage;

    private List<StudentSubjectEnrollmentDto> enrolledSubjects;
    private List<SubjectAttendanceBreakdownDto> subjectAttendance;
    private List<ExamResultDto> marksAndResults;
    private List<TimetableEntryDto> timetable;

    public static class SubjectAttendanceBreakdownDto {
        private Long subjectId;
        private String subjectCode;
        private String subjectName;
        private long totalClasses;
        private long presentCount;
        private long lateCount;
        private long absentCount;
        private long attendedClasses;
        private double attendancePercentage;

        public Long getSubjectId() {
            return subjectId;
        }

        public void setSubjectId(Long subjectId) {
            this.subjectId = subjectId;
        }

        public String getSubjectCode() {
            return subjectCode;
        }

        public void setSubjectCode(String subjectCode) {
            this.subjectCode = subjectCode;
        }

        public String getSubjectName() {
            return subjectName;
        }

        public void setSubjectName(String subjectName) {
            this.subjectName = subjectName;
        }

        public long getTotalClasses() {
            return totalClasses;
        }

        public void setTotalClasses(long totalClasses) {
            this.totalClasses = totalClasses;
        }

        public long getPresentCount() {
            return presentCount;
        }

        public void setPresentCount(long presentCount) {
            this.presentCount = presentCount;
        }

        public long getLateCount() {
            return lateCount;
        }

        public void setLateCount(long lateCount) {
            this.lateCount = lateCount;
        }

        public long getAbsentCount() {
            return absentCount;
        }

        public void setAbsentCount(long absentCount) {
            this.absentCount = absentCount;
        }

        public long getAttendedClasses() {
            return attendedClasses;
        }

        public void setAttendedClasses(long attendedClasses) {
            this.attendedClasses = attendedClasses;
        }

        public double getAttendancePercentage() {
            return attendancePercentage;
        }

        public void setAttendancePercentage(double attendancePercentage) {
            this.attendancePercentage = attendancePercentage;
        }
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public void setRollNumber(String rollNumber) {
        this.rollNumber = rollNumber;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Integer getSemester() {
        return semester;
    }

    public void setSemester(Integer semester) {
        this.semester = semester;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public long getTotalClasses() {
        return totalClasses;
    }

    public void setTotalClasses(long totalClasses) {
        this.totalClasses = totalClasses;
    }

    public long getAttendedClasses() {
        return attendedClasses;
    }

    public void setAttendedClasses(long attendedClasses) {
        this.attendedClasses = attendedClasses;
    }

    public long getAbsentClasses() {
        return absentClasses;
    }

    public void setAbsentClasses(long absentClasses) {
        this.absentClasses = absentClasses;
    }

    public double getOverallAttendancePercentage() {
        return overallAttendancePercentage;
    }

    public void setOverallAttendancePercentage(double overallAttendancePercentage) {
        this.overallAttendancePercentage = overallAttendancePercentage;
    }

    public List<StudentSubjectEnrollmentDto> getEnrolledSubjects() {
        return enrolledSubjects;
    }

    public void setEnrolledSubjects(List<StudentSubjectEnrollmentDto> enrolledSubjects) {
        this.enrolledSubjects = enrolledSubjects;
    }

    public List<SubjectAttendanceBreakdownDto> getSubjectAttendance() {
        return subjectAttendance;
    }

    public void setSubjectAttendance(List<SubjectAttendanceBreakdownDto> subjectAttendance) {
        this.subjectAttendance = subjectAttendance;
    }

    public List<ExamResultDto> getMarksAndResults() {
        return marksAndResults;
    }

    public void setMarksAndResults(List<ExamResultDto> marksAndResults) {
        this.marksAndResults = marksAndResults;
    }

    public List<TimetableEntryDto> getTimetable() {
        return timetable;
    }

    public void setTimetable(List<TimetableEntryDto> timetable) {
        this.timetable = timetable;
    }
}
