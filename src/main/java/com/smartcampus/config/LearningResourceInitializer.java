package com.smartcampus.config;

import com.smartcampus.entity.LearningResource;
import com.smartcampus.entity.ResourceCostType;
import com.smartcampus.entity.ResourceType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.repository.LearningResourceRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LearningResourceInitializer implements CommandLineRunner {

    private final ObjectProvider<LearningResourceRepository> repositoryProvider;

    public LearningResourceInitializer(ObjectProvider<LearningResourceRepository> repositoryProvider) {
        this.repositoryProvider = repositoryProvider;
    }

    @Override
    public void run(String... args) {
        LearningResourceRepository learningResourceRepository = repositoryProvider.getIfAvailable();
        if (learningResourceRepository == null) {
            return;
        }
        for (LearningResource resource : verifiedStarterCatalogue()) {
            if (learningResourceRepository.findByUrlIgnoreCase(resource.getUrl()).isEmpty()) {
                learningResourceRepository.save(resource);
            }
        }
    }

    private List<LearningResource> verifiedStarterCatalogue() {
        return List.of(
                starter(
                        SkillCategory.PROGRAMMING_LANGUAGES, "Java",
                        "Dev.java: Learn Java",
                        "Oracle Dev.java",
                        "Official modern Java learning path covering syntax, OOP, collections, streams, and the interactive Java Playground.",
                        ResourceType.TUTORIAL, SkillLevelLabel.BEGINNER,
                        "https://dev.java/learn/",
                        ResourceCostType.FREE,
                        "Complete the Java Basics modules and run 5 OOP snippets in the Dev.java Playground."
                ),
                starter(
                        SkillCategory.PROGRAMMING_LANGUAGES, "Java",
                        "The Java Tutorials: Learning the Java Language",
                        "Oracle Java SE Docs",
                        "Official Oracle Java SE documentation covering classes, inheritance, interfaces, packages, and annotations.",
                        ResourceType.DOCUMENTATION, SkillLevelLabel.INTERMEDIATE,
                        "https://docs.oracle.com/javase/tutorial/",
                        ResourceCostType.FREE,
                        "Build a small class hierarchy demonstrating interface implementation, inheritance, and exception handling."
                ),
                starter(
                        SkillCategory.PROGRAMMING_LANGUAGES, "Python",
                        "The Python Tutorial",
                        "Python.org Documentation",
                        "Official Python 3 tutorial covering control flow, data structures, modules, file I/O, exceptions, and classes.",
                        ResourceType.TUTORIAL, SkillLevelLabel.BEGINNER,
                        "https://docs.python.org/3/tutorial/",
                        ResourceCostType.FREE,
                        "Implement 5 list, dictionary, and file-handling exercises using the Python 3 interpreter."
                ),
                starter(
                        SkillCategory.PROGRAMMING_LANGUAGES, "C",
                        "C Language & Standard Library Reference",
                        "cppreference.com",
                        "Technical reference covering core C constructs, pointers, memory management, and standard C library headers.",
                        ResourceType.DOCUMENTATION, SkillLevelLabel.INTERMEDIATE,
                        "https://en.cppreference.com/w/c",
                        ResourceCostType.FREE,
                        "Write C programs implementing pointer-based string manipulation and dynamic memory allocation checks."
                ),
                starter(
                        SkillCategory.PROGRAMMING_LANGUAGES, "C++",
                        "LearnCpp.com Modern C++ Tutorial",
                        "LearnCpp.com",
                        "Structured modern C++ guide covering fundamentals, object-oriented programming, references, pointers, and best practices.",
                        ResourceType.COURSE, SkillLevelLabel.BEGINNER,
                        "https://www.learncpp.com/",
                        ResourceCostType.FREE,
                        "Solve chapter exercises covering functions, classes, and standard vector containers."
                ),
                starter(
                        SkillCategory.PROGRAMMING_LANGUAGES, "C++",
                        "C++ Core & Standard Library Reference",
                        "cppreference.com",
                        "Comprehensive C++ language and STL reference for containers, iterators, algorithms, and complexity guarantees.",
                        ResourceType.DOCUMENTATION, SkillLevelLabel.ADVANCED,
                        "https://en.cppreference.com/w/cpp",
                        ResourceCostType.FREE,
                        "Implement sorting and lookup routines using std::vector, std::unordered_map, and <algorithm>."
                ),
                starter(
                        SkillCategory.DATABASE_SKILLS, "SQL",
                        "SQLBolt: Learn SQL with Interactive Exercises",
                        "SQLBolt",
                        "Interactive browser-based lessons teaching SELECT queries, joins, aggregations, and relational table design.",
                        ResourceType.PRACTICE, SkillLevelLabel.BEGINNER,
                        "https://sqlbolt.com/",
                        ResourceCostType.FREE,
                        "Complete the interactive SQLBolt exercises on JOINs, GROUP BY aggregations, and filtering."
                ),
                starter(
                        SkillCategory.DATABASE_SKILLS, "SQL",
                        "MySQL 8.4 Reference Manual: Tutorial",
                        "MySQL Official Docs",
                        "Official MySQL 8.4 tutorial covering database creation, table querying, indexing, and common SQL operations.",
                        ResourceType.DOCUMENTATION, SkillLevelLabel.INTERMEDIATE,
                        "https://dev.mysql.com/doc/refman/8.4/en/tutorial.html",
                        ResourceCostType.FREE,
                        "Practice normalized relational queries, foreign-key joins, and aggregate reports in MySQL."
                ),
                starter(
                        SkillCategory.TECHNICAL_SKILLS, "HTML",
                        "MDN Web Docs: HTML Guides & Elements Reference",
                        "MDN Web Docs",
                        "Official Mozilla guide covering semantic HTML structure, tables, links, accessibility, and web forms.",
                        ResourceType.DOCUMENTATION, SkillLevelLabel.BEGINNER,
                        "https://developer.mozilla.org/en-US/docs/Web/HTML",
                        ResourceCostType.FREE,
                        "Create a semantic multi-section form page using accessible labels, tables, and validation attributes."
                ),
                starter(
                        SkillCategory.TECHNICAL_SKILLS, "CSS",
                        "MDN Web Docs: CSS Styling & Layout Reference",
                        "MDN Web Docs",
                        "Official Mozilla reference covering CSS selectors, Flexbox, Grid, responsive styling, and typography.",
                        ResourceType.DOCUMENTATION, SkillLevelLabel.BEGINNER,
                        "https://developer.mozilla.org/en-US/docs/Web/CSS",
                        ResourceCostType.FREE,
                        "Build a responsive card grid and navigation bar using CSS Grid, Flexbox, and media queries."
                ),
                starter(
                        SkillCategory.PROGRAMMING_LANGUAGES, "JavaScript",
                        "MDN Web Docs: JavaScript Guide",
                        "MDN Web Docs",
                        "Official Mozilla tutorial covering JavaScript fundamentals, closures, asynchronous code, and browser APIs.",
                        ResourceType.TUTORIAL, SkillLevelLabel.INTERMEDIATE,
                        "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide",
                        ResourceCostType.FREE,
                        "Implement array transformations and async fetch error handling exercises."
                ),
                starter(
                        SkillCategory.TECHNICAL_SKILLS, "Web Development",
                        "MDN Learn Web Development Curriculum",
                        "MDN Web Docs",
                        "Self-paced curriculum combining HTML, CSS, JavaScript, accessibility, and interactive coding assessments.",
                        ResourceType.COURSE, SkillLevelLabel.INTERMEDIATE,
                        "https://developer.mozilla.org/en-US/docs/Learn",
                        ResourceCostType.FREE,
                        "Complete the MDN Test Your Skills challenges across HTML, CSS layout, and JavaScript events."
                ),
                starter(
                        SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude",
                        "GeeksforGeeks Aptitude Questions and Answers",
                        "GeeksforGeeks",
                        "Topic-wise quantitative aptitude, logical reasoning, and verbal ability questions with worked solutions.",
                        ResourceType.PRACTICE, SkillLevelLabel.BEGINNER,
                        "https://www.geeksforgeeks.org/aptitude-questions-answers/",
                        ResourceCostType.UNSPECIFIED,
                        "Solve 20 timed questions across percentages, ratios, time-work, and probability."
                ),
                starter(
                        SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude",
                        "GeeksforGeeks Aptitude Topics for Placements",
                        "GeeksforGeeks",
                        "Structured placement aptitude practice covering number systems, permutations, data interpretation, and reasoning.",
                        ResourceType.PRACTICE, SkillLevelLabel.INTERMEDIATE,
                        "https://www.geeksforgeeks.org/aptitude-topics-for-placements/",
                        ResourceCostType.UNSPECIFIED,
                        "Complete two timed placement-style quantitative and logical reasoning sets in 30 minutes."
                ),
                starter(
                        SkillCategory.COMMUNICATION, "Communication",
                        "The Engineering Student's Guide to Effective Technical Communication",
                        "MIT OpenCourseWare",
                        "Short workshop videos and activities focused on technical clarity, presentations, and engineering communication.",
                        ResourceType.VIDEO, SkillLevelLabel.BEGINNER,
                        "https://ocw.mit.edu/courses/res-16-9960-the-engineering-students-guide-to-effective-technical-communication-spring-2026/",
                        ResourceCostType.FREE,
                        "Prepare and rehearse a crisp 3-minute walkthrough of one academic software project."
                ),
                starter(
                        SkillCategory.COMMUNICATION, "Communication",
                        "Introduction to Technical Communication",
                        "MIT OpenCourseWare",
                        "Course materials covering clear technical prose, audience framing, organizing data, and formal presentations.",
                        ResourceType.COURSE, SkillLevelLabel.INTERMEDIATE,
                        "https://ocw.mit.edu/courses/21w-732-introduction-to-technical-communication-spring-2000/",
                        ResourceCostType.FREE,
                        "Draft a 1-page technical summary of your project architecture and review it for clarity."
                ),
                starter(
                        SkillCategory.INTERVIEW_PREPARATION, "Technical Interview",
                        "Tech Interview Handbook",
                        "Tech Interview Handbook",
                        "Structured software engineering interview preparation spanning coding frameworks, DSA cheatsheets, and system design.",
                        ResourceType.TUTORIAL, SkillLevelLabel.INTERMEDIATE,
                        "https://www.techinterviewhandbook.org/",
                        ResourceCostType.FREE,
                        "Review the coding interview cheatsheet and solve 5 array/string problems explaining complexity aloud."
                ),
                starter(
                        SkillCategory.INTERVIEW_PREPARATION, "Behavioral Interview",
                        "Behavioral Interview Preparation Guide",
                        "Tech Interview Handbook",
                        "Practical behavioral interview preparation covering STAR response frameworks, rubrics, and common questions.",
                        ResourceType.TUTORIAL, SkillLevelLabel.BEGINNER,
                        "https://www.techinterviewhandbook.org/behavioral-interview-prep/",
                        ResourceCostType.FREE,
                        "Write 4 STAR-method stories covering teamwork, technical challenge, failure recovery, and ownership."
                )
        );
    }

    private LearningResource starter(
            SkillCategory category,
            String topic,
            String title,
            String platform,
            String description,
            ResourceType resourceType,
            SkillLevelLabel targetLevel,
            String url,
            ResourceCostType costType,
            String practiceExercise) {
        LearningResource entity = new LearningResource();
        entity.setSkillCategory(category);
        entity.setSkillTopic(topic);
        entity.setTitle(title);
        entity.setPlatform(platform);
        entity.setDescription(description);
        entity.setResourceType(resourceType);
        entity.setTargetLevel(targetLevel);
        entity.setUrl(url);
        entity.setCostType(costType);
        entity.setPracticeExercise(practiceExercise);
        entity.setActive(true);
        entity.setVerifiedStarter(true);
        entity.setCreatedBy("system-verified-starter");
        return entity;
    }
}
