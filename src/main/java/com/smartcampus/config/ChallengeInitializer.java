package com.smartcampus.config;

import com.smartcampus.entity.ChallengeQuestion;
import com.smartcampus.entity.ChallengeType;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.SkillChallenge;
import com.smartcampus.entity.SkillLevelLabel;
import com.smartcampus.repository.ChallengeQuestionRepository;
import com.smartcampus.repository.SkillChallengeRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class ChallengeInitializer implements CommandLineRunner {

    private final ObjectProvider<SkillChallengeRepository> challengeRepositoryProvider;
    private final ObjectProvider<ChallengeQuestionRepository> questionRepositoryProvider;
    private SkillChallengeRepository challengeRepository;
    private ChallengeQuestionRepository questionRepository;

    public ChallengeInitializer(
            ObjectProvider<SkillChallengeRepository> challengeRepositoryProvider,
            ObjectProvider<ChallengeQuestionRepository> questionRepositoryProvider) {
        this.challengeRepositoryProvider = challengeRepositoryProvider;
        this.questionRepositoryProvider = questionRepositoryProvider;
    }

    @Override
    @Transactional
    public void run(String... args) {
        this.challengeRepository = challengeRepositoryProvider.getIfAvailable();
        this.questionRepository = questionRepositoryProvider.getIfAvailable();
        if (this.challengeRepository == null || this.questionRepository == null) {
            return;
        }
        seedJavaQuiz();
        seedJavaCodingExercise();
        seedPythonQuiz();
        seedCCodingExercise();
        seedCppQuiz();
        seedSqlCodingExercise();
        seedHtmlCssQuiz();
        seedJavaScriptQuiz();
        seedAptitudeQuiz();
        seedCommunicationQuiz();
        seedInterviewQuiz();
    }

    private void seedChallengeWithQuestions(
            String title,
            String description,
            ChallengeType type,
            SkillCategory category,
            String topic,
            SkillLevelLabel difficulty,
            int xpReward,
            Integer timeLimitMinutes,
            boolean daily,
            List<ChallengeQuestion> questions) {
        if (challengeRepository.findByTitleIgnoreCase(title).isPresent()) {
            return;
        }
        SkillChallenge challenge = new SkillChallenge();
        challenge.setTitle(title);
        challenge.setDescription(description);
        challenge.setChallengeType(type);
        challenge.setSkillCategory(category);
        challenge.setSkillTopic(topic);
        challenge.setDifficulty(difficulty);
        challenge.setXpReward(xpReward);
        challenge.setTimeLimitMinutes(timeLimitMinutes);
        challenge.setDailyChallenge(daily);
        challenge.setActive(true);
        challenge.setCreatedBy("system-curriculum");
        challenge.setCreatedDate(LocalDate.now());
        SkillChallenge saved = challengeRepository.save(challenge);

        int order = 1;
        for (ChallengeQuestion q : questions) {
            q.setChallenge(saved);
            q.setQuestionOrder(order++);
            questionRepository.save(q);
        }
    }

    private void seedJavaQuiz() {
        seedChallengeWithQuestions(
                "Java Core & OOP Foundations",
                "Test your understanding of Java object-oriented principles, collections, and memory basics.",
                ChallengeType.QUIZ,
                SkillCategory.PROGRAMMING_LANGUAGES,
                "Java",
                SkillLevelLabel.BEGINNER,
                40,
                10,
                true,
                List.of(
                        mcq("Which keyword guarantees a variable's reference cannot be reassigned once initialized in Java?",
                                null, "static", "final", "abstract", "volatile", "B",
                                "Declaring a variable as 'final' prevents reassigning it after initialization.", 10),
                        mcq("Which Java collection preserves insertion order and allows duplicate elements?",
                                null, "HashSet", "TreeSet", "ArrayList", "HashMap", "C",
                                "ArrayList implements List, maintaining insertion order and permitting duplicate elements.", 10),
                        mcq("Which statement accurately describes method overriding in Java?",
                                null,
                                "Changing only the return type in the same class",
                                "Providing a subclass implementation with the same method signature",
                                "Overloading two static methods with different parameters",
                                "Calling a private constructor inside a static block",
                                "B",
                                "Method overriding occurs when a subclass provides a specific implementation of a method declared in its superclass with the same signature.", 10)
                )
        );
    }

    private void seedJavaCodingExercise() {
        seedChallengeWithQuestions(
                "Java Output & Stream Tracing Exercise",
                "Analyze the given Java snippets and provide the exact output produced without running an external compiler.",
                ChallengeType.CODING_EXERCISE,
                SkillCategory.PROGRAMMING_LANGUAGES,
                "Java",
                SkillLevelLabel.INTERMEDIATE,
                50,
                12,
                false,
                List.of(
                        coding("Predict the exact console output printed by the Java Streams snippet below.",
                                "List<Integer> nums = List.of(2, 3, 4, 5);\nint sum = nums.stream().filter(n -> n % 2 == 0).mapToInt(n -> n * n).sum();\nSystem.out.println(sum);",
                                "nums = [2, 3, 4, 5]",
                                "Single integer (2^2 + 4^2)",
                                "20",
                                "Filtering evens keeps 2 and 4; squaring yields 4 and 16, whose sum is 20.", 15),
                        coding("What exact output does this Java String pool comparison print?",
                                "String a = \"campus\";\nString b = new String(\"campus\");\nSystem.out.println(a.equals(b) + \"-\" + (a == b));",
                                "Two Strings with value 'campus'",
                                "boolean-boolean format (e.g. true-true)",
                                "true-false",
                                "equals() compares character values (true), whereas == compares object references where new String creates a distinct heap instance (false).", 15)
                )
        );
    }

    private void seedPythonQuiz() {
        seedChallengeWithQuestions(
                "Python Data Structures & Control Flow Quiz",
                "Verify fundamentals of Python lists, tuples, dictionaries, and slicing.",
                ChallengeType.QUIZ,
                SkillCategory.PROGRAMMING_LANGUAGES,
                "Python",
                SkillLevelLabel.BEGINNER,
                35,
                8,
                false,
                List.of(
                        mcq("What is the result of len({1, 2, 2, 3}) in Python?",
                                null, "4", "3", "2", "Raises TypeError", "B",
                                "A Python set removes duplicate items, leaving {1, 2, 3} with length 3.", 10),
                        mcq("Which built-in Python type is immutable?",
                                null, "list", "dict", "set", "tuple", "D",
                                "A tuple cannot be modified after creation, unlike list, dict, and set.", 10),
                        mcq("What does 'smart'[::-1] evaluate to in Python?",
                                null, "smart", "trams", "smar", "t", "B",
                                "Using step -1 reverses the string to 'trams'.", 10)
                )
        );
    }

    private void seedCCodingExercise() {
        seedChallengeWithQuestions(
                "C Pointers & Array Trace Exercise",
                "Trace pointer arithmetic and loop accumulation in C and submit the expected program output.",
                ChallengeType.CODING_EXERCISE,
                SkillCategory.PROGRAMMING_LANGUAGES,
                "C",
                SkillLevelLabel.INTERMEDIATE,
                50,
                12,
                false,
                List.of(
                        coding("Determine the exact integer printed by the C pointer snippet.",
                                "int arr[] = {10, 20, 30, 40};\nint *p = arr + 1;\nprintf(\"%d\", *(p + 2));",
                                "arr = {10, 20, 30, 40}",
                                "Single integer value",
                                "40",
                                "arr + 1 points to index 1 (20); p + 2 advances two ints to index 3, whose value is 40.", 15),
                        coding("What is the output of this C bitwise and loop snippet?",
                                "int x = 1;\nfor (int i = 0; i < 3; i++) { x = x << 1; }\nprintf(\"%d\", x);",
                                "x starts at 1, loop runs 3 times",
                                "Single integer value",
                                "8",
                                "Left-shifting 1 three times computes 1 * 2^3 = 8.", 15)
                )
        );
    }

    private void seedCppQuiz() {
        seedChallengeWithQuestions(
                "Modern C++ & STL Complexity Quiz",
                "Evaluate knowledge of STL containers, references, and asymptotic lookup complexity in C++.",
                ChallengeType.QUIZ,
                SkillCategory.PROGRAMMING_LANGUAGES,
                "C++",
                SkillLevelLabel.ADVANCED,
                60,
                12,
                false,
                List.of(
                        mcq("What is the average time complexity of std::unordered_map::find?",
                                null, "O(log n)", "O(n)", "O(1)", "O(n log n)", "C",
                                "std::unordered_map uses hash buckets, providing O(1) average lookup.", 15),
                        mcq("Which C++ smart pointer enforces exclusive single ownership without reference counting overhead?",
                                null, "std::shared_ptr", "std::unique_ptr", "std::weak_ptr", "std::auto_ptr", "B",
                                "std::unique_ptr models sole ownership with zero reference counting overhead.", 15)
                )
        );
    }

    private void seedSqlCodingExercise() {
        seedChallengeWithQuestions(
                "SQL Query Result & Aggregation Exercise",
                "Analyze relational SQL schemas and compute the exact query output or missing clause.",
                ChallengeType.CODING_EXERCISE,
                SkillCategory.DATABASE_SKILLS,
                "SQL",
                SkillLevelLabel.INTERMEDIATE,
                50,
                10,
                false,
                List.of(
                        coding("Given table scores(id, dept, marks) with rows (1,'CS',80), (2,'CS',90), (3,'ECE',70), what exact integer does SELECT COUNT(*) FROM scores WHERE marks >= 80; return?",
                                "SELECT COUNT(*) FROM scores WHERE marks >= 80;",
                                "Rows: (1,'CS',80), (2,'CS',90), (3,'ECE',70)",
                                "Single integer row count",
                                "2",
                                "Rows with marks >= 80 are id 1 (80) and id 2 (90), so COUNT(*) returns 2.", 15),
                        mcq("Which SQL clause filters grouped aggregate results AFTER GROUP BY executes?",
                                null, "WHERE", "HAVING", "ORDER BY", "DISTINCT", "B",
                                "WHERE filters individual rows before grouping; HAVING filters groups after GROUP BY.", 10)
                )
        );
    }

    private void seedHtmlCssQuiz() {
        seedChallengeWithQuestions(
                "HTML & CSS Web Foundations Quiz",
                "Check essential frontend markup semantics, Flexbox/Grid layout rules, and CSS specificity.",
                ChallengeType.QUIZ,
                SkillCategory.TECHNICAL_SKILLS,
                "HTML",
                SkillLevelLabel.BEGINNER,
                35,
                8,
                false,
                List.of(
                        mcq("Which HTML attribute explicitly associates a <label> element with an <input id=\"email\"> control?",
                                null, "name", "for", "aria-role", "target", "B",
                                "Using for=\"email\" links the label to the input with id=\"email\" for accessibility and click focus.", 10),
                        mcq("In CSS Flexbox, which property aligns flex items along the main axis?",
                                null, "align-items", "justify-content", "grid-template-columns", "place-self", "B",
                                "justify-content controls distribution along the main axis, while align-items aligns along the cross axis.", 10)
                )
        );
    }

    private void seedJavaScriptQuiz() {
        seedChallengeWithQuestions(
                "JavaScript Execution & Async Quiz",
                "Master JavaScript equality rules, closures, promises, and array helpers.",
                ChallengeType.QUIZ,
                SkillCategory.PROGRAMMING_LANGUAGES,
                "JavaScript",
                SkillLevelLabel.INTERMEDIATE,
                45,
                10,
                false,
                List.of(
                        mcq("What does Array.prototype.filter() always return?",
                                null,
                                "The first matching element",
                                "A new array containing elements that pass the predicate test",
                                "The modified original array length",
                                "A Promise resolving to boolean",
                                "B",
                                "filter() creates and returns a shallow copy array containing only elements for which the callback returned truthy.", 10),
                        mcq("Why should strict equality (===) generally be preferred over loose equality (==) in JavaScript?",
                                null,
                                "=== coerces strings into numbers automatically",
                                "=== checks both value and type without implicit coercion",
                                "== cannot compare numbers",
                                "=== runs asynchronously",
                                "B",
                                "Strict equality (===) avoids surprising type coercion bugs such as 0 == '' evaluating to true.", 10)
                )
        );
    }

    private void seedAptitudeQuiz() {
        seedChallengeWithQuestions(
                "Campus Placement Aptitude & Reasoning Sprint",
                "Sharpen speed and accuracy on quantitative percentages, time-work, and logical series.",
                ChallengeType.QUIZ,
                SkillCategory.APTITUDE_PROBLEM_SOLVING,
                "Aptitude",
                SkillLevelLabel.INTERMEDIATE,
                50,
                10,
                false,
                List.of(
                        mcq("A student scores 45 out of 60 in an assessment. What is the percentage score?",
                                null, "70%", "72.5%", "75%", "80%", "C",
                                "(45 / 60) * 100 = 0.75 * 100 = 75%.", 10),
                        mcq("A train travels 180 km in 3 hours. What is its average speed in meters per second (m/s)?",
                                null, "15 m/s", "16.67 m/s", "18 m/s", "60 m/s", "B",
                                "Speed = 60 km/h; 60 * (5 / 18) = 16.67 m/s.", 10),
                        mcq("Find the next number in the sequence: 3, 6, 11, 18, 27, ...",
                                null, "35", "36", "38", "40", "C",
                                "Differences increase by +2 each step (+3, +5, +7, +9, +11): 27 + 11 = 38.", 10)
                )
        );
    }

    private void seedCommunicationQuiz() {
        seedChallengeWithQuestions(
                "Workplace Communication & Clarity Quiz",
                "Strengthen structured explanation, concise reporting, and active listening for interviews.",
                ChallengeType.QUIZ,
                SkillCategory.COMMUNICATION,
                "Communication",
                SkillLevelLabel.BEGINNER,
                35,
                8,
                false,
                List.of(
                        mcq("What does the 'STAR' framework stand for when answering behavioral questions?",
                                null,
                                "Strategy, Target, Analysis, Review",
                                "Situation, Task, Action, Result",
                                "Summary, Timeline, Achievement, Reflection",
                                "Skill, Training, Aptitude, Readiness",
                                "B",
                                "STAR stands for Situation, Task, Action, Result, keeping project examples concise and outcome-focused.", 10),
                        mcq("When writing a technical summary email to a busy engineering manager, what is the best structure?",
                                null,
                                "Put the conclusion/action item first, followed by brief supporting context",
                                "Start with a 500-word chronological log before stating the issue",
                                "Omit blockers so the message sounds positive",
                                "Send raw stack traces with no explanation",
                                "A",
                                "Leading with the bottom-line summary and action items respects reader time and improves clarity.", 10)
                )
        );
    }

    private void seedInterviewQuiz() {
        seedChallengeWithQuestions(
                "Full-Stack Technical Interview Readiness",
                "Prepare for technical rounds covering HTTP status codes, database indexing, and complexity tradeoffs.",
                ChallengeType.QUIZ,
                SkillCategory.INTERVIEW_PREPARATION,
                "Technical Interview",
                SkillLevelLabel.ADVANCED,
                60,
                12,
                false,
                List.of(
                        mcq("In a REST API, which HTTP status code best indicates a request failed because a duplicate unique resource already exists?",
                                null, "201 Created", "401 Unauthorized", "409 Conflict", "503 Service Unavailable", "C",
                                "409 Conflict signals a conflict with the current state of the target resource, such as a duplicate key.", 15),
                        mcq("Which data structure is best suited for checking balanced parentheses in an expression in O(n) time?",
                                null, "Queue", "Stack", "Binary Heap", "Adjacency Matrix", "B",
                                "A Stack follows LIFO order, letting you match the most recent opening bracket in O(1) per character.", 15)
                )
        );
    }

    private ChallengeQuestion mcq(
            String prompt,
            String codeSnippet,
            String a,
            String b,
            String c,
            String d,
            String correctOption,
            String explanation,
            int points) {
        ChallengeQuestion q = new ChallengeQuestion();
        q.setPrompt(prompt);
        q.setCodeSnippet(codeSnippet);
        q.setOptionA(a);
        q.setOptionB(b);
        q.setOptionC(c);
        q.setOptionD(d);
        q.setCorrectOption(correctOption);
        q.setExplanation(explanation);
        q.setPoints(points);
        return q;
    }

    private ChallengeQuestion coding(
            String prompt,
            String codeSnippet,
            String sampleInput,
            String expectedOutputHint,
            String expectedTextAnswer,
            String explanation,
            int points) {
        ChallengeQuestion q = new ChallengeQuestion();
        q.setPrompt(prompt);
        q.setCodeSnippet(codeSnippet);
        q.setSampleInput(sampleInput);
        q.setExpectedOutputHint(expectedOutputHint);
        q.setExpectedTextAnswer(expectedTextAnswer);
        q.setExplanation(explanation);
        q.setPoints(points);
        return q;
    }
}
