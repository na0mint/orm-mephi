package ru.mephi.orm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import ru.mephi.orm.domain.Course;
import ru.mephi.orm.domain.Lesson;
import ru.mephi.orm.domain.LessonSession;
import ru.mephi.orm.domain.Module;

public final class Courses {
    private Courses() {
    }

    public record Input(@NotBlank @Size(max = 200) String title,
                        @NotBlank @Size(max = 5000) String description,
                        @NotNull @Positive Long categoryId, @NotNull @Positive Long teacherId,
                        @NotBlank @Size(max = 80) String duration, @NotNull LocalDate startDate,
                        @NotNull @Size(max = 30) Set<@NotNull @Positive Long> tagIds) {
    }

    public record Summary(long id, String title, String description, Catalog.Entry category,
                          Teacher teacher, String duration, LocalDate startDate) {
        public static Summary of(Course course) {
            var category = course.getCategory();
            var teacher = course.getTeacher();
            return new Summary(course.getId(), course.getTitle(), course.getDescription(),
                    new Catalog.Entry(category.getId(), category.getName()), new Teacher(teacher.getId(), teacher.getName()),
                    course.getDuration(), course.getStartDate());
        }
    }

    public record Teacher(long id, String name) {
    }

    public record Detail(Summary course, List<Catalog.Entry> tags, List<ModuleView> modules) {
    }

    public record ModuleInput(@NotBlank @Size(max = 200) String title,
                              @NotNull @Positive Integer orderIndex,
                              @NotBlank @Size(max = 5000) String description) {
    }

    public record ModuleView(long id, long courseId, String title, int orderIndex, String description,
                             List<LessonSummary> lessons) {
        public static ModuleView of(Module module) {
            return new ModuleView(module.getId(), module.getCourse().getId(), module.getTitle(),
                    module.getOrderIndex(), module.getDescription(),
                    module.getLessons().stream().map(LessonSummary::of).toList());
        }
    }

    public record LessonInput(@NotBlank @Size(max = 200) String title,
                              @NotBlank @Size(max = 10000) String content,
                              @Size(max = 500) @Pattern(regexp = "https?://[^\\s]+") String videoUrl) {
    }

    public record LessonSummary(long id, String title) {
        public static LessonSummary of(Lesson lesson) {
            return new LessonSummary(lesson.getId(), lesson.getTitle());
        }
    }

    public record LessonView(long id, long moduleId, String title, String content, String videoUrl) {
        public static LessonView of(Lesson lesson) {
            return new LessonView(lesson.getId(), lesson.getModule().getId(), lesson.getTitle(),
                    lesson.getContent(), lesson.getVideoUrl());
        }
    }

    public record SessionInput(@NotNull Instant startsAt, @NotNull Instant endsAt,
                               @NotBlank @Size(max = 500) String location) {
    }

    public record SessionView(long id, long lessonId, Instant startsAt, Instant endsAt, String location) {
        public static SessionView of(LessonSession session) {
            return new SessionView(session.getId(), session.getLesson().getId(), session.getStartsAt(),
                    session.getEndsAt(), session.getLocation());
        }
    }
}
