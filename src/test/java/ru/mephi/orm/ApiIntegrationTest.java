package ru.mephi.orm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ru.mephi.orm.config.AccountPrincipal;
import ru.mephi.orm.domain.Category;
import ru.mephi.orm.domain.Course;
import ru.mephi.orm.domain.Enrollment;
import ru.mephi.orm.domain.EnrollmentStatus;
import ru.mephi.orm.domain.Lesson;
import ru.mephi.orm.domain.Module;
import ru.mephi.orm.domain.Role;
import ru.mephi.orm.domain.Tag;
import ru.mephi.orm.domain.User;
import ru.mephi.orm.repository.CategoryRepository;
import ru.mephi.orm.repository.CourseRepository;
import ru.mephi.orm.repository.EnrollmentRepository;
import ru.mephi.orm.repository.LessonRepository;
import ru.mephi.orm.repository.ModuleRepository;
import ru.mephi.orm.repository.QuizSubmissionRepository;
import ru.mephi.orm.repository.TagRepository;
import ru.mephi.orm.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    private static final String PASSWORD = "Integration-2026-password";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired CourseRepository courses;
    @Autowired CategoryRepository categories;
    @Autowired TagRepository tags;
    @Autowired ModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired EnrollmentRepository enrollments;
    @Autowired PasswordEncoder passwords;
    @Autowired QuizSubmissionRepository quizSubmissions;

    private User teacher;
    private User student;
    private User outsider;
    private Category category;
    private Course course;
    private Module module;
    private Lesson lesson;

    @BeforeEach
    void createFixture() {
        teacher = account(Role.TEACHER);
        student = account(Role.STUDENT);
        outsider = account(Role.STUDENT);
        category = categories.save(new Category(unique("Databases")));
        course = courses.save(new Course(category, teacher, "JPA", "Mapping", "4 weeks", LocalDate.now()));
        module = modules.save(new Module(course, "Hibernate", 1, "Relations"));
        lesson = lessons.save(new Lesson(module, "Entities", "Content", null));
    }

    @Test
    void sessionRegistrationLoginAndLogout() throws Exception {
        mvc.perform(get("/api/courses")).andExpect(status().isUnauthorized());
        var email = unique("new") + "@example.test";
        var request = post("/api/users");
        var registration = Map.of("name", "Maria", "email", email, "password", PASSWORD);
        mvc.perform(body(request, registration)).andExpect(status().isForbidden());
        var signupSession = new MockHttpSession();
        var csrf = view(mvc.perform(get("/api/csrf").session(signupSession)));
        var registered = view(mvc.perform(body(post("/api/users").session(signupSession)
                .header(csrf.get("headerName").asText(), csrf.get("token").asText()), registration))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("STUDENT")));
        assertThat(registered.has("passwordHash")).isFalse();
        var login = mvc.perform(post("/api/session").session(signupSession)
                        .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                        .param("email", email.toUpperCase(java.util.Locale.ROOT)).param("password", PASSWORD))
                .andExpect(status().isNoContent()).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(get("/api/users/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(registered.get("id").asLong()));
        var freshToken = view(mvc.perform(get("/api/csrf").session(session)));
        mvc.perform(post("/api/session/logout").session(session)
                        .header(freshToken.get("headerName").asText(), freshToken.get("token").asText()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void courseCrudEnforcesOwnershipAndReturnsDetachedOutline() throws Exception {
        var tag = tags.save(new Tag(unique("Hibernate")));
        var input = Map.of("title", "ORM basics", "description", "JPA", "duration", "2 weeks",
                "startDate", LocalDate.now().plusDays(1).toString(), "teacherId", teacher.getId(),
                "categoryId", category.getId(), "tagIds", List.of(tag.getId()));
        var created = view(actor(body(post("/api/courses"), input), teacher).andExpect(status().isCreated()));
        long id = created.at("/course/id").asLong();
        assertThat(created.at("/tags/0/id").asLong()).isEqualTo(tag.getId());
        var newModule = view(actor(body(post("/api/courses/{id}/modules", id), Map.of(
                "title", "Queries", "description", "JPQL", "orderIndex", 2)), teacher).andExpect(status().isCreated()));
        var lessonInput = Map.of("title", "JOIN FETCH", "content", "Join in one query");
        actor(body(post("/api/modules/{id}/lessons", newModule.get("id").asLong()), lessonInput), teacher)
                .andExpect(status().isCreated());
        actor(get("/api/courses/{id}", id), outsider).andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].lessons[0].title").value("JOIN FETCH"));
        actor(body(put("/api/courses/{id}", id), input), outsider).andExpect(status().isForbidden());
        var changed = new java.util.HashMap<>(input);
        changed.put("description", "Advanced mapping");
        changed.put("tagIds", List.of());
        actor(body(put("/api/courses/{id}", id), changed), teacher).andExpect(status().isOk())
                .andExpect(jsonPath("$.course.description").value("Advanced mapping"))
                .andExpect(jsonPath("$.tags").isEmpty());
        actor(delete("/api/courses/{id}", id), teacher).andExpect(status().isNoContent());
        actor(get("/api/courses/{id}", id), teacher).andExpect(status().isNotFound());
        assertThat(modules.existsById(newModule.get("id").asLong())).isFalse();
        assertThat(tags.existsById(tag.getId())).isTrue();
    }

    @Test
    void enrollListCompleteReviewAndWithdraw() throws Exception {
        actor(post("/api/courses/{id}/enroll", course.getId()).param("user", student.getId().toString()), student)
                .andExpect(status().isCreated());
        actor(post("/api/courses/{id}/enroll", course.getId()).param("user", student.getId().toString()), student)
                .andExpect(status().isConflict());
        actor(get("/api/courses/{id}/students", course.getId()), teacher).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(student.getId()));
        actor(get("/api/users/{id}/courses", student.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseId").value(course.getId()));
        var review = Map.of("rating", 5, "comment", "Useful exercises");
        actor(body(post("/api/courses/{id}/reviews", course.getId()), review), student)
                .andExpect(status().isConflict());
        actor(body(put("/api/courses/{course}/enrollments/{student}", course.getId(), student.getId()),
                Map.of("status", "COMPLETED")), teacher).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        actor(body(post("/api/courses/{id}/reviews", course.getId()), review), student)
                .andExpect(status().isCreated());
        actor(get("/api/courses/{id}/reviews", course.getId()), outsider).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rating").value(5));
        actor(delete("/api/courses/{id}/enroll", course.getId()).param("user", student.getId().toString()), student)
                .andExpect(status().isNoContent());
        actor(get("/api/users/{id}/courses", student.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void concurrentEnrollmentCreatesExactlyOneRecord() throws Exception {
        var ready = new CountDownLatch(2);
        try (var workers = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Integer> enroll = () -> {
                ready.countDown();
                if (!ready.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Concurrent clients did not start in time");
                }
                return actor(post("/api/courses/{id}/enroll", course.getId())
                        .param("user", student.getId().toString()), student).andReturn().getResponse().getStatus();
            };
            var first = workers.submit(enroll);
            var second = workers.submit(enroll);
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        }
        assertThat(enrollments.findByCourseIdOrderByIdAsc(course.getId())).hasSize(1);
    }

    @Test
    void assignmentSubmissionGradingAndProgress() throws Exception {
        enroll();
        var input = Map.of("title", "Map a course", "description", "Define the entities",
                "maxScore", 10, "dueDate", Instant.now().plus(2, ChronoUnit.DAYS).toString());
        long assignmentId = view(actor(body(post("/api/lessons/{id}/assignments", lesson.getId()), input), teacher)
                .andExpect(status().isCreated())).get("id").asLong();
        var solution = Map.of("studentId", student.getId(), "content", "Course one-to-many Module");
        actor(body(post("/api/assignments/{id}/submit", assignmentId), solution), outsider)
                .andExpect(status().isForbidden());
        long submissionId = view(actor(body(post("/api/assignments/{id}/submit", assignmentId), solution), student)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("SUBMITTED")))
                .get("id").asLong();
        actor(body(post("/api/assignments/{id}/submit", assignmentId), solution), student)
                .andExpect(status().isConflict());
        actor(body(put("/api/submissions/{id}/grade", submissionId), Map.of("score", 11)), teacher)
                .andExpect(status().isBadRequest());
        actor(body(put("/api/submissions/{id}/grade", submissionId), Map.of("score", 8, "feedback", "Explain cascade")),
                student).andExpect(status().isForbidden());
        actor(body(put("/api/submissions/{id}/grade", submissionId), Map.of("score", 8, "feedback", "Explain cascade")),
                teacher).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("GRADED"));
        actor(get("/api/users/{id}/assignments", student.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(assignmentId));
        actor(get("/api/assignments/{id}/submissions", assignmentId), teacher).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].score").value(8));
        actor(get("/api/users/{id}/submissions", student.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].feedback").value("Explain cascade"));
        actor(get("/api/courses/{course}/students/{student}/progress", course.getId(), student.getId()), student)
                .andExpect(status().isOk()).andExpect(jsonPath("$.gradedAssignments.percent").value(80.0));
    }

    @Test
    void quizUsesServerScoringAndHidesAnswerKey() throws Exception {
        enroll();
        long quizId = createQuiz();
        var question = addQuestion(quizId);
        long option = question.at("/options/0/id").asLong();
        long questionId = question.get("id").asLong();
        var answers = Map.of("answers", Map.of(Long.toString(questionId), List.of(option)));
        actor(get("/api/modules/{id}/quiz", module.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist());
        actor(get("/api/quizzes/{id}", quizId), outsider).andExpect(status().isForbidden());
        actor(body(post("/api/quizzes/{id}/submit", quizId), answers), student).andExpect(status().isConflict());
        var start = view(actor(post("/api/quizzes/{id}/start", quizId), student).andExpect(status().isOk()));
        assertThat(view(actor(post("/api/quizzes/{id}/start", quizId), student)).get("id")).isEqualTo(start.get("id"));
        actor(delete("/api/questions/{id}", questionId), teacher).andExpect(status().isConflict());
        actor(body(post("/api/quizzes/{id}/submit", quizId), Map.of("answers",
                        Map.of(Long.toString(questionId), List.of(option, option)))), student)
                .andExpect(status().isBadRequest());
        actor(body(post("/api/quizzes/{id}/submit", quizId), answers), student).andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(1)).andExpect(jsonPath("$.maxScore").value(1));
        actor(body(post("/api/quizzes/{id}/submit", quizId), answers), student).andExpect(status().isConflict());
        actor(get("/api/quizzes/{id}/results", quizId), teacher).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(student.getId()));
        actor(get("/api/users/{id}/quiz-results", student.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].score").value(1));
    }

    @Test
    void rejectsAnExpiredQuizOutsideTheResultList() throws Exception {
        enroll();
        long quizId = createQuiz();
        addQuestion(quizId);
        actor(post("/api/quizzes/{id}/start", quizId), student).andExpect(status().isOk());
        var attempt = quizSubmissions.findByQuizIdAndStudentId(quizId, student.getId()).orElseThrow();
        attempt.setStartedAt(Instant.now().minusSeconds(1200));
        attempt.setExpiresAt(Instant.now().minusSeconds(600));
        quizSubmissions.saveAndFlush(attempt);
        actor(body(post("/api/quizzes/{id}/submit", quizId), Map.of("answers", Map.of())), student)
                .andExpect(status().isConflict());
        actor(post("/api/quizzes/{id}/start", quizId), student).andExpect(status().isConflict());
        actor(get("/api/users/{id}/quiz-results", student.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void teacherCanReplaceOptionsBeforeTheFirstAttempt() throws Exception {
        long quizId = createQuiz();
        var question = addQuestion(quizId);
        var edited = Map.of("text", "Which stores the row id?", "type", "SINGLE",
                "options", List.of(Map.of("text", "@Id", "correct", true),
                        Map.of("text", "@Entity", "correct", false)));
        var updated = view(actor(body(put("/api/questions/{id}", question.get("id").asLong()), edited), teacher)
                .andExpect(status().isOk()).andExpect(jsonPath("$.options[1].text").value("@Entity")));
        assertThat(updated.at("/options/0/id").asLong()).isPositive()
                .isNotEqualTo(question.at("/options/0/id").asLong());
        actor(get("/api/quizzes/{id}", quizId), teacher).andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options.length()").value(2));
    }

    @Test
    void scheduleAndValidationErrors() throws Exception {
        enroll();
        var from = Instant.parse("2030-01-01T10:00:00Z");
        var invalid = Map.of("startsAt", from, "endsAt", from.minusSeconds(1), "location", "Online");
        actor(body(post("/api/lessons/{id}/sessions", lesson.getId()), invalid), teacher)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("endsAt must be later than startsAt"));
        var valid = Map.of("startsAt", from, "endsAt", from.plusSeconds(3600), "location", "Online");
        actor(body(post("/api/lessons/{id}/sessions", lesson.getId()), valid), teacher)
                .andExpect(status().isCreated());
        actor(get("/api/courses/{id}/schedule", course.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].location").value("Online"));
        actor(get("/api/courses/{id}/schedule", course.getId()), outsider).andExpect(status().isForbidden());
        actor(body(post("/api/lessons/{id}/assignments", lesson.getId()), Map.of("title", "")), teacher)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[?(@.field == 'title')]").isNotEmpty());
        actor(get("/api/courses/-1"), teacher).andExpect(status().isBadRequest());
    }

    @Test
    void profileLifecycleAndUniquenessOfEmail() throws Exception {
        var profile = Map.of("bio", "Learning Hibernate", "avatarUrl", "https://example.test/avatar.png");
        actor(body(put("/api/users/{id}/profile", student.getId()), profile), student).andExpect(status().isOk());
        actor(get("/api/users/{id}/profile", student.getId()), outsider).andExpect(status().isForbidden());
        actor(get("/api/users/{id}/profile", student.getId()), student).andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Learning Hibernate"));
        actor(delete("/api/users/{id}/profile", student.getId()), student).andExpect(status().isNoContent());
        actor(get("/api/users/{id}/profile", student.getId()), student).andExpect(status().isNotFound());
        mvc.perform(body(post("/api/users"), Map.of("name", "Duplicate", "email", student.getEmail(),
                        "password", PASSWORD)).with(csrf())).andExpect(status().isConflict());
    }

    private long createQuiz() throws Exception {
        return view(actor(body(post("/api/modules/{id}/quiz", module.getId()),
                        Map.of("title", "ORM quiz", "timeLimit", 10)), teacher)
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode addQuestion(long quizId) throws Exception {
        return view(actor(body(post("/api/quizzes/{id}/questions", quizId), Map.of(
                "text", "Which defines the primary key?", "type", "SINGLE",
                "options", List.of(Map.of("text", "@Id", "correct", true), Map.of("text", "@Table", "correct", false)))),
                teacher).andExpect(status().isCreated()));
    }

    private void enroll() {
        enrollments.save(new Enrollment(student, course, LocalDate.now(), EnrollmentStatus.ACTIVE));
    }

    private User account(Role role) {
        return users.save(new User(role.name(), unique(role.name().toLowerCase(java.util.Locale.ROOT)) + "@example.test",
                role, passwords.encode(PASSWORD)));
    }

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Object value) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(value));
    }

    private ResultActions actor(MockHttpServletRequestBuilder request, User account) throws Exception {
        return mvc.perform(request.with(user(new AccountPrincipal(account))).with(csrf()));
    }

    private JsonNode view(ResultActions response) throws Exception {
        return json.readTree(response.andReturn().getResponse().getContentAsByteArray());
    }
}
