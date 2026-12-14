package com.smartcampus.config;

import com.smartcampus.entity.RoleAssessmentQuestion;
import com.smartcampus.entity.SkillCategory;
import com.smartcampus.entity.TargetJobRole;
import com.smartcampus.repository.RoleAssessmentQuestionRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Seeds idempotent reference curriculum questions for each of the seven supported
 * Placement Gap Analyzer target roles. Contains zero user, student, or assessment attempt records.
 */
@Component
public class RoleAssessmentQuestionInitializer implements CommandLineRunner {

    private final ObjectProvider<RoleAssessmentQuestionRepository> repositoryProvider;

    public RoleAssessmentQuestionInitializer(ObjectProvider<RoleAssessmentQuestionRepository> repositoryProvider) {
        this.repositoryProvider = repositoryProvider;
    }

    @Override
    @Transactional
    public void run(String... args) {
        RoleAssessmentQuestionRepository repository = repositoryProvider.getIfAvailable();
        if (repository == null) {
            return;
        }
        for (RoleAssessmentQuestion q : buildRoleCurriculum()) {
            if (!repository.existsByTargetRoleAndQuestionOrder(q.getTargetRole(), q.getQuestionOrder())) {
                repository.save(q);
            }
        }
    }

    private List<RoleAssessmentQuestion> buildRoleCurriculum() {
        List<RoleAssessmentQuestion> all = new ArrayList<>();
        seedJavaDeveloper(all);
        seedPythonDeveloper(all);
        seedFullStackDeveloper(all);
        seedFrontendDeveloper(all);
        seedBackendDeveloper(all);
        seedDataAnalyst(all);
        seedSoftwareTester(all);
        return all;
    }

    private void seedJavaDeveloper(List<RoleAssessmentQuestion> out) {
        TargetJobRole r = TargetJobRole.JAVA_DEVELOPER;
        int o = 1;
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "Which Java collection guarantees unique elements in insertion order?",
                "HashSet", "TreeSet", "LinkedHashSet", "ArrayList", "C",
                "LinkedHashSet maintains a hash table paired with a doubly-linked list to preserve insertion order without duplicates."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "What is the primary contract between equals() and hashCode() in Java?",
                "Unequal objects must have different hashCodes", "Equal objects must produce the same hashCode",
                "hashCode() is only used by ArrayList", "equals() replaces == for primitives", "B",
                "If a.equals(b) is true, a.hashCode() == b.hashCode() must also be true for hash-based collections like HashMap to function correctly."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "In Java, why is String immutable?",
                "To allow string-pool sharing, thread safety, and safe hash caching", "So String can extend StringBuilder",
                "Because Java has no heap memory for characters", "To prevent concatenation at runtime", "A",
                "String immutability enables the String constant pool, safe use as HashMap keys, and thread safety."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Which SQL clause filters grouped aggregate rows after GROUP BY has been evaluated?",
                "WHERE", "HAVING", "ORDER BY", "DISTINCT", "B",
                "WHERE filters individual rows before grouping; HAVING filters grouped aggregate results after GROUP BY."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "What does an INNER JOIN return when joining two relational tables?",
                "All rows from both tables with NULLs where unmatched", "Only rows matching the join condition in both tables",
                "Only unmatched rows from the left table", "Cartesian product ignoring the ON condition", "B",
                "INNER JOIN returns strictly the rows that satisfy the join predicate across both tables."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Why are database indexes created on foreign-key or frequently queried columns?",
                "To automatically encrypt rows", "To speed up search and join lookups at the cost of write overhead",
                "To remove primary-key uniqueness constraints", "To store BLOB files inside tables", "B",
                "Indexes build fast B-tree lookup structures for SELECT/JOIN filters while adding slight overhead on INSERT/UPDATE/DELETE."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "Which HTTP method is idempotent and typically used to replace an existing REST resource cleanly?",
                "POST", "PUT", "CONNECT", "TRACE", "B",
                "PUT replaces the target resource state and is idempotent—repeating the identical PUT leaves the server state unchanged."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "Which HTTP status code indicates a request succeeded and created a new server resource?",
                "200 OK", "201 Created", "204 No Content", "409 Conflict", "B",
                "201 Created signals that a new resource was created in response to the request."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 3, o++,
                "What is the time complexity of binary search on a sorted array of n elements?",
                "O(1)", "O(log n)", "O(n)", "O(n log n)", "B",
                "Binary search halves the remaining search space on every comparison, yielding O(log n) time."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 3, o++,
                "An API handles 120 requests in 15 seconds. At the same rate, how many requests does it handle in 2 minutes?",
                "480", "720", "960", "1080", "C",
                "120 / 15 = 8 requests per second; in 120 seconds (2 minutes), 8 * 120 = 960 requests."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Technical Interview", 3, o++,
                "Why is constructor-based dependency injection generally preferred in Spring Boot?",
                "It allows immutable final fields and clear unit testing without reflection hacks",
                "It disables transaction management", "It skips bean validation", "It eliminates all service interfaces", "A",
                "Constructor injection supports final dependencies, enforces required beans at startup, and simplifies unit testing."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Technical Interview", 3, o++,
                "Which practice prevents SQL injection vulnerabilities in Java database queries?",
                "Concatenating request strings directly into SQL", "Using parameterized PreparedStatements or JPA bound parameters",
                "Validating passwords in CSS", "Returning stack traces to clients", "B",
                "Parameterized queries bind user values separately from SQL syntax so input cannot alter query structure."));
    }

    private void seedPythonDeveloper(List<RoleAssessmentQuestion> out) {
        TargetJobRole r = TargetJobRole.PYTHON_DEVELOPER;
        int o = 1;
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Python", 4, o++,
                "What is the difference between a Python list and a tuple?",
                "Lists are fixed-length while tuples are dynamically resized", "Lists are mutable whereas tuples are immutable",
                "Tuples cannot hold mixed types", "Lists require hashable elements", "B",
                "Lists can be modified after creation (append/remove), while tuples are immutable sequences."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Python", 4, o++,
                "Which Python construct ensures a file handle is automatically closed even when an exception occurs?",
                "try-import block", "with open(...) context manager", "global file variable", "del keyword alone", "B",
                "The 'with' statement invokes __enter__ and __exit__, guaranteeing deterministic resource cleanup."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Python", 4, o++,
                "Why is a dictionary lookup key in Python O(1) average time?",
                "Python stores dictionary keys sorted in an array", "Python dictionaries use hash tables mapping keys to buckets",
                "Keys are stored inside SQLite automatically", "Keys are always scanned linearly", "B",
                "Python dict relies on hashing key objects for constant average lookup complexity."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Which SQL keyword removes duplicate rows from a SELECT query result?",
                "UNIQUE_FILTER", "DISTINCT", "GROUP_ONLY", "TRIM", "B",
                "SELECT DISTINCT eliminates duplicate result tuples from the returned query output."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "What is the result of COUNT(column_name) compared to COUNT(*) in SQL?",
                "COUNT(column_name) skips NULL values while COUNT(*) counts all rows",
                "Both produce identical numbers when NULLs exist", "COUNT(*) ignores primary keys", "COUNT(column_name) deletes NULLs", "A",
                "COUNT(*) counts every row including NULLs, whereas COUNT(col) counts only non-NULL entries in that column."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Which constraint enforces referential integrity between a child table row and a parent primary key?",
                "CHECK", "DEFAULT", "FOREIGN KEY", "NOT NULL", "C",
                "A FOREIGN KEY ensures child values match an existing parent key value (unless NULL where allowed)."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "What does HTTP status code 401 Unauthorized signify in a web API?",
                "The server crashed permanently", "Authentication is missing or invalid",
                "The URL moved permanently", "JSON parsing succeeded", "B",
                "401 indicates the request lacks valid authentication credentials."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "Which data interchange format is most widely used by Python REST APIs for structured request/response payloads?",
                "BMP", "JSON", "WAV", "INI", "B",
                "JSON (JavaScript Object Notation) is standard, lightweight, and maps directly to Python dicts/lists."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 3, o++,
                "A batch job processes 240 records in 40 seconds, while a second worker adds 50% throughput. How long for 240 records?",
                "20 seconds", "26.67 seconds", "30 seconds", "32 seconds", "B",
                "At 1.5x throughput (rate = 3/2), time becomes 40 / 1.5 = 26.67 seconds."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 3, o++,
                "In a sequence 3, 7, 15, 31, 63, what is the next number?",
                "95", "125", "127", "129", "C",
                "Each term follows 2*prev + 1: 63*2 + 1 = 127."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Technical Interview", 3, o++,
                "Why are Python virtual environments (venv) recommended per project?",
                "To make Python compile to machine code", "To isolate package versions and avoid dependency conflicts",
                "To increase RAM clock speed", "To bypass syntax errors", "B",
                "Virtual environments isolate installed third-party dependencies so projects don't break one another."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Technical Interview", 3, o++,
                "What makes a good explanation of time/space complexity during a coding interview?",
                "Memorizing Big-O without checking loops", "Tracing dominant operations relative to input size n and discussing trade-offs",
                "Always claiming O(1)", "Avoiding edge cases completely", "B",
                "Interviewers evaluate how clearly you analyze loop nesting, auxiliary memory, and edge-case trade-offs."));
    }

    private void seedFullStackDeveloper(List<RoleAssessmentQuestion> out) {
        TargetJobRole r = TargetJobRole.FULL_STACK_DEVELOPER;
        int o = 1;
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "In Spring Boot REST controllers, which annotation maps incoming JSON request bodies into a Java DTO?",
                "@RequestParam", "@PathVariable", "@RequestBody", "@ResponseStatus", "C",
                "@RequestBody uses Jackson deserialization to bind HTTP JSON body content into the target DTO parameter."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "What does wrapping a multi-step service method in @Transactional achieve?",
                "Compiles frontend JS", "Ensures all database changes commit together or roll back atomically on failure",
                "Turns GET into POST", "Disables authentication checks", "B",
                "@Transactional provides ACID atomicity so partial failures roll back safely instead of leaving corrupt state."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "Why should API controllers accept and return DTOs rather than exposing raw JPA entities directly?",
                "DTOs run SQL faster automatically", "DTOs decouple API contracts, avoid lazy-loading serialization issues, and hide internal fields",
                "Entities cannot hold String fields", "Spring Security rejects entities", "B",
                "DTOs protect sensitive internal fields (like password hashes) and avoid unintended persistence or N+1 serialization traps."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "JavaScript", 4, o++,
                "What does async/await syntax simplify in browser JavaScript?",
                "Writing CSS Grid templates", "Working cleanly with Promises for asynchronous operations like fetch()",
                "Bypassing CORS security", "Compiling Java bytecode in Chrome", "B",
                "async/await makes asynchronous Promise chains read sequentially with standard try/catch error handling."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "JavaScript", 4, o++,
                "Which DOM security risk happens if untrusted server text is injected directly via innerHTML without escaping?",
                "CSS Flexbox overflow", "Cross-Site Scripting (XSS)", "SQL deadlock", "Heap overflow in JVM", "B",
                "Unescaped user strings placed in innerHTML can execute malicious scripts (XSS); use textContent or HTML escaping."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "JavaScript", 4, o++,
                "What does Array.prototype.map() return compared to forEach()?",
                "Mutates the array in-place and returns undefined", "Returns a new transformed array of the same length",
                "Removes elements matching a predicate", "Sorts elements alphabetically", "B",
                "map() returns a newly projected array; forEach() iterates for side effects and returns undefined."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "HTML", 3, o++,
                "Why should interactive clickable controls use <button> instead of a plain <div>?",
                "Buttons automatically fetch backend APIs", "Native <button> provides built-in keyboard focus, Enter/Space activation, and screen-reader semantics",
                "Div tags cannot have click handlers", "Buttons skip CSS layout", "B",
                "Semantic <button> elements support keyboard accessibility and assistive technologies out of the box."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "HTML", 3, o++,
                "Which attribute pairs a <label> element cleanly with an <input> element?",
                "name matching class", "for matching the input's id", "href matching title", "placeholder matching type", "B",
                "Setting <label for=\"fieldId\"> associates the label with <input id=\"fieldId\"> for accessibility and click focus."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "CSS", 3, o++,
                "Which CSS layout module is two-dimensional, controlling both rows and columns simultaneously?",
                "Flexbox", "CSS Grid", "float: left", "z-index", "B",
                "CSS Grid handles two-dimensional row+column layouts natively, whereas Flexbox is primarily one-dimensional."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "CSS", 3, o++,
                "What does box-sizing: border-box change about an element's width calculation?",
                "Excludes margins and borders entirely", "Includes padding and border inside the declared width/height",
                "Forces elements onto a new row", "Removes border radius", "B",
                "With border-box, declared width and height include content, padding, and border, preventing unexpected overflow."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Which SQL join preserves every row from the left table even if no matching row exists in the right table?",
                "INNER JOIN", "LEFT JOIN", "CROSS JOIN", "SELF JOIN only", "B",
                "LEFT JOIN retains all rows from the left table and fills unmatched right-side columns with NULL."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Why is Flyway used alongside Hibernate ddl-auto=validate in production Spring Boot applications?",
                "To generate random test rows on startup", "To version-control deterministic additive schema migrations safely",
                "To drop tables before every deployment", "To replace MySQL indexes", "B",
                "Flyway tracks incremental versioned SQL migrations cleanly while ddl-auto=validate confirms JPA entities match the schema."));
    }

    private void seedFrontendDeveloper(List<RoleAssessmentQuestion> out) {
        TargetJobRole r = TargetJobRole.FRONTEND_DEVELOPER;
        int o = 1;
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "HTML", 4, o++,
                "Which HTML5 landmark tag should wrap the primary unique page content?",
                "<section>", "<div>", "<main>", "<span>", "C",
                "<main> identifies the primary body content landmark for browsers and screen readers."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "HTML", 4, o++,
                "Why is an informative alt attribute important on meaningful <img> tags?",
                "It increases image pixel resolution", "It gives screen readers and fallback displays meaningful text descriptions",
                "It loads CSS faster", "It encrypts the image URL", "B",
                "Descriptive alt text ensures accessibility for visually impaired users and displays context if an image fails to load."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "HTML", 4, o++,
                "Which input attribute enforces client-side form submission check for non-empty values?",
                "readonly", "required", "hidden", "tabindex", "B",
                "Adding required tells the browser not to submit the form while the field is empty."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "CSS", 4, o++,
                "How does 'grid-template-columns: repeat(auto-fit, minmax(240px, 1fr))' behave?",
                "Fixes strictly 4 columns on every screen", "Wraps cards responsively to fit available width with at least 240px per column",
                "Hides cards below 240px", "Stacks elements alphabetically", "B",
                "auto-fit with minmax lets Grid automatically adapt column count across mobile, tablet, and desktop widths."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "CSS", 4, o++,
                "Which CSS specificity order ranks selectors from lowest to highest?",
                "ID < class < element", "element < class < ID", "class < inline style < element", "universal * > ID", "B",
                "Specificity rises from type/element selectors (0,0,1) to class/attribute (0,1,0) to ID (1,0,0)."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "CSS", 4, o++,
                "What is the best practice for CSS custom properties (variables like --sc-primary)?",
                "Redefining hex codes manually in 50 rules", "Declaring theme tokens in :root for consistent maintainable theming",
                "Using variables only in inline style", "Putting CSS inside SQL tables", "B",
                "Centralizing design tokens in :root ensures consistent color palettes and effortless global updates."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "JavaScript", 4, o++,
                "In fetch(), why should code check 'if (!response.ok)' even when the Promise resolves?",
                "fetch() does not reject on HTTP 404 or 500 error responses", "JSON cannot be parsed on 200 OK",
                "fetch() blocks GET requests otherwise", "It cancels CSRF headers", "A",
                "fetch() only rejects on network failures; HTTP 4xx/5xx responses resolve normally with response.ok === false."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "JavaScript", 4, o++,
                "What does event delegation accomplish when attaching one click listener to a parent <tbody>?",
                "Stops forms from submitting", "Handles dynamically rendered child buttons efficiently without rebinding per row",
                "Prevents CSS hover effects", "Clears localStorage", "B",
                "Using e.target.closest('[data-action]') on a parent container handles dynamically updated rows cleanly."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "Why are CSRF tokens required on state-changing POST/PUT/DELETE browser requests in session-auth apps?",
                "To compress HTML", "To ensure state-changing requests originate from the trusted app session rather than a forged third-party site",
                "To speed up CSS rendering", "To replace HTTPS", "B",
                "CSRF protection prevents malicious third-party sites from triggering unwanted actions with a user's session cookie."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "What does responsive viewport <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"> do?",
                "Locks the page to 1280px desktop width", "Instructs mobile browsers to match CSS pixels to device screen width",
                "Disables CSS media queries", "Forces landscape mode", "B",
                "Without the viewport meta tag, mobile browsers shrink desktop layouts awkwardly instead of applying responsive breakpoints."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 3, o++,
                "When reporting a UI alignment bug to backend/QA teammates, what is most helpful to include?",
                "Only 'the page looks broken'", "Viewport size, steps to reproduce, actual vs expected behavior, and browser console/network errors",
                "Database password", "Unrelated code files", "B",
                "Clear reproduction steps, screen width, and console/API errors allow teammates to diagnose UI issues rapidly."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 3, o++,
                "Why should empty tables show clear empty-state messages instead of blank whitespace?",
                "Blank space looks like a loading failure, whereas empty states clarify there are simply no records yet",
                "Empty states double backend performance", "HTML forbids empty tables", "Empty states disable scrolling", "A",
                "Explicit empty states confirm the API responded cleanly and guide the user on the next action."));
    }

    private void seedBackendDeveloper(List<RoleAssessmentQuestion> out) {
        TargetJobRole r = TargetJobRole.BACKEND_DEVELOPER;
        int o = 1;
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "What causes a LazyInitializationException in JPA/Hibernate?",
                "Closing a transaction and then accessing an unfetched LAZY association outside the session",
                "Using @Id on Long fields", "Running Flyway before Hibernate", "Returning ResponseEntity.ok()", "A",
                "Accessing a LAZY proxy after the Hibernate Session closes fails unless eagerly fetched via @EntityGraph or mapped inside @Transactional."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "Why is BCrypt preferred over plain SHA-256 for storing user passwords?",
                "BCrypt is reversible", "BCrypt incorporates automatic per-password salts and adaptive computational cost",
                "SHA-256 produces longer strings", "BCrypt stores passwords in plaintext", "B",
                "BCrypt's slow hashing work factor and built-in random salt resist brute-force and rainbow-table attacks."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 4, o++,
                "Why should global exception handling avoid leaking full Java stack traces in production JSON errors?",
                "Stack traces expose internal architecture/queries and confuse end users", "Stack traces break HTTP 200",
                "Spring Security deletes controllers", "JSON cannot contain line breaks", "A",
                "APIs should log stack traces server-side while returning sanitized, structured error payloads to callers."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "What does a UNIQUE constraint on (student_id, drive_id) guarantee at the database layer?",
                "Fast alphabetical sorting", "Prevents duplicate application rows even under concurrent requests",
                "Allows null student IDs", "Auto-deletes old rows", "B",
                "Database-level unique constraints act as the final concurrency-safe guard against duplicate business records."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "In SQL optimization, what is the N+1 query problem?",
                "Adding 1 to primary keys", "Executing 1 parent query followed by N extra child queries inside a loop instead of joining",
                "Creating N tables per user", "Using LIMIT 1", "B",
                "Fetching N parent rows and lazily loading a child association per row triggers N+1 round trips; solve with JOIN FETCH or @EntityGraph."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Which transaction isolation anomaly happens when dirty uncommitted changes from another transaction are read?",
                "Phantom lock only", "Dirty Read", "Index scan", "Foreign-key cascade", "B",
                "READ COMMITTED prevents dirty reads by ensuring transactions only see committed data."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 4, o++,
                "Why should file uploads validate both file extension AND file magic bytes on the backend?",
                "Client filenames and MIME headers can be spoofed trivially", "Magic bytes resize images",
                "Extensions cannot be read in Java", "Browsers encrypt PDFs automatically", "A",
                "Verifying magic bytes (e.g., %PDF- or ZIP/DOCX PK header) alongside extension/MIME prevents disguised executable uploads."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 4, o++,
                "Why must uploaded files be saved outside src/main/resources/static and served through authorized endpoints?",
                "So files are compiled into JAR classes", "Public static directories allow unauthenticated direct URL access bypassing authorization",
                "Spring Boot cannot read outside static/", "Files outside static auto-compress", "B",
                "Private filesystem directories paired with authorized download controllers ensure role/ownership checks execute on every download."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Technical Interview", 4, o++,
                "Why must role and ownership authorization be enforced in backend services/controllers rather than frontend UI hiding alone?",
                "Frontend CSS speeds up databases", "Attackers can call APIs directly via curl/DevTools bypassing hidden UI buttons",
                "Frontend JS hides endpoints from network", "MySQL ignores Spring Security", "B",
                "UI hiding is strictly UX; real security enforces role and resource ownership checks server-side on every request."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Technical Interview", 4, o++,
                "What makes a REST API endpoint idempotent?",
                "It requires authentication", "Multiple identical calls produce the same resulting server state as a single call",
                "It always returns 500", "It uses query strings only", "B",
                "GET, PUT, and DELETE are designed to be idempotent when repeated without side-effect accumulation."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 3, o++,
                "What makes backend API documentation clear for frontend developers integrating an endpoint?",
                "Sharing only the Java class name", "Specifying HTTP method, URL, required params/payload fields, status codes, and example JSON",
                "Sending database table dumps", "Omitting validation rules", "B",
                "Documenting method, route, request schema, auth roles, and error statuses prevents integration bugs."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 3, o++,
                "When communicating an API breaking change to a team, what is the best practice?",
                "Change field names silently before release", "Announce field changes, impact, and coordinate updates across backend and frontend consumers",
                "Disable tests", "Rename tables manually without migrations", "B",
                "Proactive alignment across API producers and UI consumers avoids runtime integration failures."));
    }

    private void seedDataAnalyst(List<RoleAssessmentQuestion> out) {
        TargetJobRole r = TargetJobRole.DATA_ANALYST;
        int o = 1;
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Which SQL query pattern calculates total applicants per department accurately?",
                "SELECT department, SUM(id) FROM applications",
                "SELECT department, COUNT(*) FROM applications GROUP BY department",
                "SELECT COUNT(*) WHERE department = *",
                "SELECT DISTINCT department ORDER BY id", "B",
                "GROUP BY department combined with COUNT(*) aggregates applicant counts accurately per department."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "When calculating average marks with AVG(marks), how does SQL treat rows where marks is NULL?",
                "Treats NULL as zero", "Ignores NULL entries in both numerator and denominator",
                "Throws a division-by-zero error", "Includes NULL as 100", "B",
                "Standard SQL AVG() excludes NULL values; use COALESCE(marks, 0) explicitly if missing marks should count as 0."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 4, o++,
                "Which SQL clause filters top-performing groups having an average score >= 75?",
                "WHERE AVG(score) >= 75", "GROUP BY student_id HAVING AVG(score) >= 75",
                "ORDER BY AVG(score) >= 75", "LIMIT AVG(score)", "B",
                "Aggregate predicates like AVG(score) >= 75 must appear in HAVING after GROUP BY rather than WHERE."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Python", 4, o++,
                "Which Python data structure maps category labels cleanly to frequency counts with key lookup?",
                "set", "dict", "float", "range", "B",
                "Python dictionaries store key-value pairs cleanly, ideal for category frequency tables and aggregations."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Python", 4, o++,
                "What does a Python list comprehension like '[x for x in scores if x >= 60]' do?",
                "Sorts scores descending", "Creates a new filtered list keeping scores >= 60",
                "Deletes elements from a CSV file", "Computes standard deviation automatically", "B",
                "List comprehensions filter and transform iterables concisely into a new list."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Python", 4, o++,
                "Why is handling missing values (None / NaN) critical before computing analytical metrics?",
                "Missing values make Python run faster", "Unhandled missing entries can skew averages or raise runtime TypeErrors",
                "Missing values automatically convert to median", "Python deletes rows silently", "B",
                "Data cleaning ensures nulls/anomalies are explicitly dropped or imputed consistently before reporting KPIs."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 4, o++,
                "Placement applications rose from 80 last year to 100 this year. What is the percentage increase?",
                "20%", "25%", "18%", "80%", "B",
                "Increase = 20; percentage increase = (20 / 80) * 100 = 25%."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 4, o++,
                "If 5 students scored an average of 72 and a 6th student scored 90, what is the new overall average?",
                "74", "75", "78", "81", "B",
                "Total = 5*72 + 90 = 360 + 90 = 450; average across 6 students = 450 / 6 = 75."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 3, o++,
                "When presenting placement readiness metrics to faculty stakeholders, which visual choice is clearest?",
                "3D exploding pie charts with 15 slices", "Bar/comparison charts comparing current vs target metrics with clear labels and units",
                "Raw unformatted database IDs", "Hiding sample size", "B",
                "Clean labeled bar/comparison charts paired with sample sizes communicate trends without visual distortion."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 3, o++,
                "Why should an analyst clearly state assumptions and data gaps alongside summary numbers?",
                "To make slides longer", "So decision-makers understand reliability and avoid misinterpreting incomplete cohorts",
                "To replace SQL queries", "To hide outliers", "B",
                "Transparent caveats (e.g., missing attendance records) ensure stakeholders interpret dashboards accurately."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Behavioral Interview", 3, o++,
                "What does the STAR framework stand for when answering behavioral interview questions?",
                "Speed, Testing, Analysis, Result", "Situation, Task, Action, Result",
                "Strategy, Team, Architecture, Review", "Skill, Target, Assessment, Ranking", "B",
                "STAR structures concise, evidence-backed stories around Situation, Task, Action, and measurable Result."));
        out.add(q(r, SkillCategory.INTERVIEW_PREPARATION, "Behavioral Interview", 3, o++,
                "How should you describe a mistake or wrong assumption made during an analysis project?",
                "Blame teammates completely", "Explain how you caught it, corrected the query/data, validated the fix, and added a safeguard",
                "Claim you never make mistakes", "Skip talking about results", "B",
                "Ownership, systematic verification, and process improvement demonstrate analytical maturity."));
    }

    private void seedSoftwareTester(List<RoleAssessmentQuestion> out) {
        TargetJobRole r = TargetJobRole.SOFTWARE_TESTER;
        int o = 1;
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 3, o++,
                "In JUnit 5, which annotation marks a test method to execute cleanly as an automated test case?",
                "@RunMethod", "@Test", "@Verify", "@BeforeAll", "B",
                "@Test identifies a method as an executable JUnit 5 test case."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 3, o++,
                "Why are MockMvc tests with @WithMockUser / authenticated sessions valuable in Spring Boot?",
                "They test HTTP status codes, JSON contracts, validation errors, and security rules end-to-end",
                "They skip Java compilation", "They disable CSRF", "They replace MySQL forever", "A",
                "MockMvc verifies real controller routing, validation, exception mapping, and Spring Security access enforcement."));
        out.add(q(r, SkillCategory.PROGRAMMING_LANGUAGES, "Java", 3, o++,
                "What makes an automated test case reliable across repeated CI runs?",
                "Depending on leftover records from previous manual runs", "Isolating test data via transactions or cleanup and avoiding hard-coded environment assumptions",
                "Always returning true", "Using Thread.sleep(60000) everywhere", "B",
                "Isolated, deterministic test data keeps test suites green regardless of execution order or existing DB data."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 3, o++,
                "After testing a student placement application in the UI, how does a QA engineer verify persistence via SQL?",
                "Check only CSS classes", "Query placement_applications filtering by student_id and drive_id to verify saved status and resume filename",
                "Truncate all tables", "Inspect favicon.ico", "B",
                "Validating saved rows and foreign-key relationships in MySQL confirms UI actions persisted accurately."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 3, o++,
                "What does checking a unique index violation during concurrent duplicate submission verify?",
                "UI color theme", "Database integrity prevents duplicate records even if double-clicked",
                "HTML table responsiveness", "Tomcat startup time", "B",
                "Verifying 409 Conflict handling confirms duplicate submissions are blocked cleanly without crashing."));
        out.add(q(r, SkillCategory.DATABASE_SKILLS, "SQL", 3, o++,
                "Which SQL statement retrieves the 5 most recently submitted challenge attempts safely without altering data?",
                "DELETE FROM challenge_attempts LIMIT 5",
                "SELECT id, score_earned, submitted_at FROM challenge_attempts ORDER BY submitted_at DESC LIMIT 5",
                "DROP TABLE challenge_attempts",
                "UPDATE challenge_attempts SET xp_awarded = 0", "B",
                "Read-only SELECT ... ORDER BY submitted_at DESC LIMIT 5 safely inspects recent records."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "When testing role-based access in Chrome DevTools, what HTTP status confirms a STUDENT cannot access an ADMIN API?",
                "200 OK", "403 Forbidden", "302 Found to dashboard", "500 Internal Server Error", "B",
                "An authenticated user lacking the required role must receive 403 Forbidden from backend security."));
        out.add(q(r, SkillCategory.TECHNICAL_SKILLS, "Web Development", 3, o++,
                "Why is it critical to test file upload endpoints with a renamed .exe disguised as .pdf?",
                "To verify backend checks actual file magic bytes/headers rather than trusting the filename alone",
                "To improve PDF font rendering", "To test button alignment", "To clear browser cookies", "A",
                "Security QA tests verify magic-byte validation rejects spoofed file extensions cleanly with 400 Bad Request."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 4, o++,
                "For an input accepting proficiency levels 1 to 5, which set best applies Boundary Value Analysis?",
                "Only test 3", "Test 0, 1, 5, 6 (boundaries just inside and just outside valid range)",
                "Test 100 and 200", "Test only alphabetical strings", "B",
                "Boundary Value Analysis targets minimum/maximum edges and immediate out-of-range neighbors (0, 1, 5, 6)."));
        out.add(q(r, SkillCategory.APTITUDE_PROBLEM_SOLVING, "Aptitude", 4, o++,
                "A regression suite has 200 tests. If 98% pass on build 1, how many tests failed?",
                "2", "4", "6", "8", "B",
                "2% of 200 = 0.02 * 200 = 4 failing tests."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 4, o++,
                "What makes a high-quality bug report in an issue tracker?",
                "Title, environment, clear numbered steps, actual result, expected result, and API/error screenshot or log",
                "A one-word title 'broken'", "Posting unmasked user passwords", "Deleting failing tests before reporting", "A",
                "Complete reproduction steps and expected vs actual behavior minimize triage back-and-forth."));
        out.add(q(r, SkillCategory.COMMUNICATION, "Communication", 4, o++,
                "When communicating release readiness to stakeholders, how should open defects be summarized?",
                "Report 'everything passes' while hiding known failures", "State exact tested scope, pass/fail counts, blocker severity, and untested areas honestly",
                "Blame developers", "Skip security scenarios", "B",
                "Accurate, evidence-backed QA reporting enables informed release decisions."));
    }

    private RoleAssessmentQuestion q(
            TargetJobRole role,
            SkillCategory category,
            String skillName,
            int expectedLevel,
            int order,
            String prompt,
            String a,
            String b,
            String c,
            String d,
            String correctOption,
            String explanation) {
        RoleAssessmentQuestion entity = new RoleAssessmentQuestion();
        entity.setTargetRole(role);
        entity.setSkillCategory(category);
        entity.setSkillName(skillName);
        entity.setExpectedLevel(expectedLevel);
        entity.setQuestionOrder(order);
        entity.setPrompt(prompt);
        entity.setOptionA(a);
        entity.setOptionB(b);
        entity.setOptionC(c);
        entity.setOptionD(d);
        entity.setCorrectOption(correctOption);
        entity.setExplanation(explanation);
        entity.setActive(true);
        return entity;
    }
}
