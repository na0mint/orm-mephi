package ru.mephi.orm.config;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Assignment;
import ru.mephi.orm.domain.Category;
import ru.mephi.orm.domain.Course;
import ru.mephi.orm.domain.CourseReview;
import ru.mephi.orm.domain.Enrollment;
import ru.mephi.orm.domain.EnrollmentStatus;
import ru.mephi.orm.domain.Lesson;
import ru.mephi.orm.domain.LessonSession;
import ru.mephi.orm.domain.Profile;
import ru.mephi.orm.domain.Question;
import ru.mephi.orm.domain.QuestionType;
import ru.mephi.orm.domain.Quiz;
import ru.mephi.orm.domain.QuizSubmission;
import ru.mephi.orm.domain.Role;
import ru.mephi.orm.domain.Submission;
import ru.mephi.orm.domain.Tag;
import ru.mephi.orm.domain.User;
import ru.mephi.orm.repository.CourseRepository;
import ru.mephi.orm.repository.QuizRepository;
import ru.mephi.orm.repository.UserRepository;
import ru.mephi.orm.service.AccountService;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoBootstrap implements ApplicationRunner {
    private static final String TEACHER = "teacher@example.test";

    private final UserRepository users;
    private final CourseRepository courses;
    private final QuizRepository quizzes;
    private final DemoLookups lookups;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String password;

    public DemoBootstrap(UserRepository users, CourseRepository courses, QuizRepository quizzes,
                         DemoLookups lookups, PasswordEncoder encoder, Clock clock,
                         @Value("${app.demo.password}") String password) {
        this.users = users;
        this.courses = courses;
        this.quizzes = quizzes;
        this.lookups = lookups;
        this.encoder = encoder;
        this.clock = clock;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.findByEmail(TEACHER).isPresent()) {
            return;
        }
        var teacher = new User("Анна Воронова", TEACHER, Role.TEACHER,
                AccountService.hashPassword(encoder, password));
        var student = new User("Иван Орлов", "student@example.test", Role.STUDENT,
                AccountService.hashPassword(encoder, password));
        var secondStudent = new User("Мария Соколова", "learner@example.test", Role.STUDENT,
                AccountService.hashPassword(encoder, password));
        users.save(teacher);
        users.save(student);
        users.save(secondStudent);
        var now = clock.instant();
        var today = LocalDate.now(clock);
        var course = createCourse(teacher, student, secondStudent, today, now);
        lookups.addProfile(new Profile(teacher, "Преподаватель курса по Hibernate.", null));
        lookups.addReview(new CourseReview(course, student, 5, "Понравились практические задания.", now));
        var followUp = new Course(lookups.category("Базы данных"), teacher, "Практикум по ORM",
                "Проектирование схемы для учебной платформы", "2 недели", today.plusDays(28));
        followUp.addTag(lookups.tag("JPA"));
        followUp.addModule("Моделирование", 1, "Связи между сущностями");
        courses.save(followUp);
        log.info("Loaded demonstration courses {} and {}", course.getId(), followUp.getId());
    }

    private Course createCourse(User teacher, User student, User learner, LocalDate today, Instant now) {
        var course = new Course(lookups.category("Базы данных"), teacher, "Основы Hibernate",
                "Практика JPA, связей и ленивой загрузки", "4 недели", today);
        course.addTag(lookups.tag("JPA"));
        course.addTag(lookups.tag("Hibernate"));
        course.addModule("Сущности и связи", 1, "От таблиц к модели");
        course.addModule("Производительность", 2, "Ленивая загрузка и план выборки");
        course.getEnrollments().add(new Enrollment(student, course, today, EnrollmentStatus.COMPLETED));
        course.getEnrollments().add(new Enrollment(learner, course, today, EnrollmentStatus.ACTIVE));
        var first = course.getModules().getFirst();
        var lesson = new Lesson(first, "Модель данных JPA", "Разберём @Entity, @Id и ключи.", null);
        first.getLessons().add(lesson);
        first.getLessons().add(new Lesson(first, "Связи JPA", "Владельцы связей и каскады.", null));
        var second = course.getModules().getLast();
        second.getLessons().add(new Lesson(second, "Ленивая загрузка", "Разберём границы сессии Hibernate.", null));
        var start = now.plus(1, ChronoUnit.DAYS);
        lesson.getSessions().add(new LessonSession(lesson, start, start.plus(90, ChronoUnit.MINUTES), "Онлайн"));
        var assignment = new Assignment(lesson, "Спроектировать сущности", "Опишите связи курса и модулей.",
                now.plus(14, ChronoUnit.DAYS), 10);
        lesson.getAssignments().add(assignment);
        assignment.getSubmissions().add(new Submission(assignment, student, now, "Course 1:N Module",
                9, "Добавьте ограничения для внешнего ключа."));
        courses.save(course);
        var quiz = new Quiz(first, "JPA и связи", 15);
        var question = new Question(quiz, "Какая аннотация задаёт ключ сущности?", QuestionType.SINGLE);
        question.addOption("@Id", true);
        question.addOption("@Table", false);
        quiz.addQuestion(question);
        quiz.getResults().add(new QuizSubmission(quiz, student, now.minusSeconds(60), now.plusSeconds(840),
                now, 1, 1));
        quizzes.save(quiz);
        return course;
    }
}
