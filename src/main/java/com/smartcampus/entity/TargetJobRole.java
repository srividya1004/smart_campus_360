package com.smartcampus.entity;

public enum TargetJobRole {
    JAVA_DEVELOPER(
            "Java Developer",
            "Core Java, OOP, JDBC/SQL, REST fundamentals, algorithmic aptitude, and technical interviews."
    ),
    PYTHON_DEVELOPER(
            "Python Developer",
            "Python data structures, SQL querying, web/API foundations, problem-solving aptitude, and interviews."
    ),
    FULL_STACK_DEVELOPER(
            "Full Stack Developer",
            "End-to-end engineering combining Java backend, JavaScript, HTML/CSS UI, and relational SQL."
    ),
    FRONTEND_DEVELOPER(
            "Frontend Developer",
            "Semantic HTML, modern CSS layout, JavaScript execution/DOM, web accessibility, and communication."
    ),
    BACKEND_DEVELOPER(
            "Backend Developer",
            "Server-side Java architecture, SQL query optimization, web/API protocols, system interviews, and communication."
    ),
    DATA_ANALYST(
            "Data Analyst",
            "SQL analytics, Python data processing, quantitative aptitude, stakeholder communication, and interviews."
    ),
    SOFTWARE_TESTER(
            "Software Tester",
            "Test automation Java basics, backend SQL verification, web/HTTP inspection, test logic aptitude, and defect reporting."
    );

    private final String displayName;
    private final String description;

    TargetJobRole(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
