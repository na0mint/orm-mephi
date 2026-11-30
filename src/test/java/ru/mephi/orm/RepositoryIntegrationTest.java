package ru.mephi.orm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import ru.mephi.orm.domain.Assignment;
import ru.mephi.orm.domain.Category;
import ru.mephi.orm.domain.Course;
import ru.mephi.orm.domain.Enrollment;
import ru.mephi.orm.domain.EnrollmentStatus;
import ru.mephi.orm.domain.Lesson;
import ru.mephi.orm.domain.Profile;
import ru.mephi.orm.domain.Question;
import ru.mephi.orm.domain.QuestionType;
import ru.mephi.orm.domain.Quiz;
import ru.mephi.orm.domain.QuizSubmission;
import ru.mephi.orm.domain.Role;
import ru.mephi.orm.domain.Submission;
import ru.mephi.orm.domain.Tag;
import ru.mephi.orm.domain.User;
import ru.mephi.orm.repository.AssignmentRepository;
import ru.mephi.orm.repository.CategoryRepository;
import ru.mephi.orm.repository.CourseRepository;
import ru.mephi.orm.repository.CourseTagRepository;
import ru.mephi.orm.repository.EnrollmentRepository;
import ru.mephi.orm.repository.LessonRepository;
import ru.mephi.orm.repository.ModuleRepository;
import ru.mephi.orm.repository.ProfileRepository;
import ru.mephi.orm.repository.QuizRepository;
import ru.mephi.orm.repository.QuizSubmissionRepository;
import ru.mephi.orm.repository.SubmissionRepository;
import ru.mephi.orm.repository.TagRepository;
import ru.mephi.orm.repository.UserRepository;
import ru.mephi.orm.service.CourseService;

@SpringBootTest
@ActiveProfiles("test")
class RepositoryIntegrationTest {
    @Autowired CourseRepository courses;
    @Autowired CategoryRepository categories;
    @Autowired TagRepository tags;
    @Autowired CourseTagRepository courseTags;
    @Autowired ModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;
    @Autowired QuizRepository quizzes;
    @Autowired QuizSubmissionRepository quizSubmissions;
    @Autowired EnrollmentRepository enrollments;
    @Autowired UserRepository users;
    @Autowired ProfileRepository profiles;
    @Autowired CourseService courseService;
    @Autowired TransactionTemplate transactions;
    @Autowired EntityManager entityManager;

    @Test
    void cascadePersistAndReadCourseGraphAfterClearingContext() {
        var saved = createCourse();
        transactions.executeWithoutResult(status -> {
            entityManager.clear();
            var reloaded = courses.findById(saved.course()).orElseThrow();
            assertThat(reloaded.getTitle()).isEqualTo("ORM");
            assertThat(reloaded.getModules()).singleElement().satisfies(module -> {
                assertThat(module.getId()).isEqualTo(saved.module());
                assertThat(module.getLessons()).singleElement()
                        .satisfies(lesson -> assertThat(lesson.getId()).isEqualTo(saved.lesson()));
            });
            assertThat(reloaded.getTagLinks()).singleElement()
                    .satisfies(link -> assertThat(link.getTag().getId()).isEqualTo(saved.tag()));
        });
    }

    @Test
    void updateCourseAndGradeSurviveSeparateTransactions() {
        var saved = createCourse();
        var work = addSubmission(saved);
        transactions.executeWithoutResult(status -> {
            courses.findById(saved.course()).orElseThrow().setDescription("Updated description");
            var submission = submissions.findById(work.submission()).orElseThrow();
            submission.setScore(8);
            submission.setFeedback("Good");
        });
        assertThat(courses.findById(saved.course()).orElseThrow().getDescription()).isEqualTo("Updated description");
        var graded = submissions.findById(work.submission()).orElseThrow();
        assertThat(graded.getScore()).isEqualTo(8);
        assertThat(graded.getFeedback()).isEqualTo("Good");
    }

    @Test
    void courseDeletionCascadesToDependentRecordsAndPreservesSharedReferences() {
        var saved = createCourse();
        var work = addSubmission(saved);
        var student = users.findById(work.student()).orElseThrow();
        var course = courses.findById(saved.course()).orElseThrow();
        enrollments.save(new Enrollment(student, course, LocalDate.now(), EnrollmentStatus.ACTIVE));
        var quiz = new Quiz(modules.findById(saved.module()).orElseThrow(), "ORM quiz", 10);
        var question = new Question(quiz, "Which?", QuestionType.SINGLE);
        question.addOption("First", true);
        question.addOption("Second", false);
        quiz.addQuestion(question);
        var now = Instant.now();
        var attempt = new QuizSubmission(quiz, student, now.minusSeconds(60), now.plusSeconds(60), now, 1, 1);
        quiz.getResults().add(attempt);
        quizzes.save(quiz);

        courses.deleteById(saved.course());

        assertThat(courses.existsById(saved.course())).isFalse();
        assertThat(modules.existsById(saved.module())).isFalse();
        assertThat(lessons.existsById(saved.lesson())).isFalse();
        assertThat(assignments.existsById(work.assignment())).isFalse();
        assertThat(submissions.existsById(work.submission())).isFalse();
        assertThat(quizzes.existsById(quiz.getId())).isFalse();
        assertThat(quizSubmissions.existsById(attempt.getId())).isFalse();
        assertThat(enrollments.findByCourseIdAndStudentId(saved.course(), student.getId())).isEmpty();
        assertThat(courseTags.findByCourseIdOrderByIdAsc(saved.course())).isEmpty();
        assertThat(categories.existsById(saved.category())).isTrue();
        assertThat(tags.existsById(saved.tag())).isTrue();
        assertThat(users.existsById(student.getId())).isTrue();
    }

    @Test
    void databasePreventsDuplicateEnrollmentAndSubmission() {
        var saved = createCourse();
        var work = addSubmission(saved);
        var course = courses.findById(saved.course()).orElseThrow();
        var student = users.findById(work.student()).orElseThrow();
        var assignment = assignments.findById(work.assignment()).orElseThrow();
        enrollments.save(new Enrollment(student, course, LocalDate.now(), EnrollmentStatus.ACTIVE));
        assertThatThrownBy(() -> enrollments.saveAndFlush(
                new Enrollment(student, course, LocalDate.now(), EnrollmentStatus.ACTIVE)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> submissions.saveAndFlush(
                new Submission(assignment, student, Instant.now(), "Duplicate", null, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void profileIsOneToOneAndCascadesOnUserDelete() {
        var user = users.save(account(Role.STUDENT));
        var profile = profiles.save(new Profile(user, "Bio", null));
        assertThat(profiles.findByUserId(user.getId())).get()
                .extracting(Profile::getId).isEqualTo(profile.getId());
        assertThatThrownBy(() -> profiles.saveAndFlush(new Profile(user, "Duplicate", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
        users.deleteById(user.getId());
        assertThat(profiles.findByUserId(user.getId())).isEmpty();
    }

    @Test
    void lazyCollectionFailsOutsideSessionWhileDtoRemainsReadable() {
        var saved = createCourse();
        var detached = transactions.execute(status -> {
            var course = courses.findById(saved.course()).orElseThrow();
            assertThat(Hibernate.isInitialized(course.getModules())).isFalse();
            return course;
        });
        assertThatThrownBy(() -> detached.getModules().size()).isInstanceOf(LazyInitializationException.class);
        var dto = courseService.detail(saved.course());
        assertThat(dto.modules().getFirst().lessons().getFirst().title()).isEqualTo("First lesson");
    }

    @Test
    void databaseProtectsSharedCategoryAndTagFromDeletion() {
        var saved = createCourse();
        assertThatThrownBy(() -> categories.deleteById(saved.category()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> tags.deleteById(saved.tag())).isInstanceOf(DataIntegrityViolationException.class);
    }

    private CourseGraph createCourse() {
        return transactions.execute(status -> {
            var category = categories.save(new Category("category-" + UUID.randomUUID()));
            var tag = tags.save(new Tag("tag-" + UUID.randomUUID()));
            var teacher = users.save(account(Role.TEACHER));
            var course = new Course(category, teacher, "ORM", "Original description", "4 weeks", LocalDate.now());
            course.addTag(tag);
            course.addModule("First", 1, "Mapping");
            var module = course.getModules().getFirst();
            var lesson = new Lesson(module, "First lesson", "Example", null);
            module.getLessons().add(lesson);
            courses.saveAndFlush(course);
            return new CourseGraph(course.getId(), module.getId(), lesson.getId(), category.getId(), tag.getId());
        });
    }

    private WorkGraph addSubmission(CourseGraph saved) {
        var student = users.save(account(Role.STUDENT));
        var lesson = lessons.findById(saved.lesson()).orElseThrow();
        var assignment = assignments.save(new Assignment(lesson, "Homework", "Do the work",
                Instant.now().plusSeconds(3600), 10));
        var submission = submissions.save(new Submission(assignment, student, Instant.now(), "My solution",
                null, null));
        return new WorkGraph(assignment.getId(), submission.getId(), student.getId());
    }

    private static User account(Role role) {
        return new User(role.name(), UUID.randomUUID() + "@example.test", role, "unused-in-repository-test");
    }

    private record CourseGraph(long course, long module, long lesson, long category, long tag) {
    }

    private record WorkGraph(long assignment, long submission, long student) {
    }
}
