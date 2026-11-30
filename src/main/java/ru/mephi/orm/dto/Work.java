package ru.mephi.orm.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import ru.mephi.orm.domain.Assignment;
import ru.mephi.orm.domain.Submission;

public final class Work {
    private Work() {
    }

    public record AssignmentInput(@NotBlank @Size(max = 200) String title,
                                  @NotBlank @Size(max = 5000) String description,
                                  @NotNull Instant dueDate,
                                  @NotNull @Min(1) @Max(1000) Integer maxScore) {
    }

    public record AssignmentView(long id, long lessonId, String title, String description, Instant dueDate,
                                 int maxScore) {
        public static AssignmentView of(Assignment assignment) {
            return new AssignmentView(assignment.getId(), assignment.getLesson().getId(), assignment.getTitle(),
                    assignment.getDescription(), assignment.getDueDate(), assignment.getMaxScore());
        }
    }

    public record SubmissionInput(@NotNull @Positive Long studentId,
                                  @NotBlank @Size(max = 20000) String content) {
    }

    public record Grade(@NotNull @Min(0) @Max(1000) Integer score, @Size(max = 5000) String feedback) {
    }

    public enum SubmissionStatus {
        SUBMITTED, GRADED
    }

    public record SubmissionView(long id, long assignmentId, long studentId, Instant submittedAt,
                                 String content, Integer score, String feedback, SubmissionStatus status) {
        public static SubmissionView of(Submission submission) {
            return new SubmissionView(submission.getId(), submission.getAssignment().getId(),
                    submission.getStudent().getId(), submission.getSubmittedAt(), submission.getContent(),
                    submission.getScore(), submission.getFeedback(), submission.getScore() == null
                            ? SubmissionStatus.SUBMITTED : SubmissionStatus.GRADED);
        }
    }
}
