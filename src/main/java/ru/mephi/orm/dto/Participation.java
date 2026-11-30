package ru.mephi.orm.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import ru.mephi.orm.domain.CourseReview;
import ru.mephi.orm.domain.Enrollment;
import ru.mephi.orm.domain.EnrollmentStatus;

public final class Participation {
    private Participation() {
    }

    public record EnrollmentView(long id, long courseId, String courseTitle, long studentId, String studentName,
                                 LocalDate enrollDate, EnrollmentStatus status) {
        public static EnrollmentView of(Enrollment enrollment) {
            return new EnrollmentView(enrollment.getId(), enrollment.getCourse().getId(),
                    enrollment.getCourse().getTitle(), enrollment.getStudent().getId(),
                    enrollment.getStudent().getName(), enrollment.getEnrollDate(), enrollment.getStatus());
        }
    }

    public record Status(@NotNull EnrollmentStatus status) {
    }

    public record ReviewInput(@NotNull @Min(1) @Max(5) Integer rating,
                              @NotBlank @Size(max = 5000) String comment) {
    }

    public record Review(long id, long studentId, int rating, String comment, Instant createdAt) {
        public static Review of(CourseReview review) {
            return new Review(review.getId(), review.getStudent().getId(), review.getRating(),
                    review.getComment(), review.getCreatedAt());
        }
    }
}
