package ru.mephi.orm.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import ru.mephi.orm.domain.Question;
import ru.mephi.orm.domain.QuestionType;
import ru.mephi.orm.domain.Quiz;
import ru.mephi.orm.domain.QuizSubmission;

public final class Quizzes {
    private Quizzes() {
    }

    public record QuizInput(@NotBlank @Size(max = 200) String title,
                            @NotNull @Min(1) @Max(180) Integer timeLimit) {
    }

    public record QuizView(long id, long moduleId, String title, int timeLimit, List<QuestionView> questions) {
        public static QuizView of(Quiz quiz, List<QuestionView> questions) {
            return new QuizView(quiz.getId(), quiz.getModule().getId(), quiz.getTitle(), quiz.getTimeLimit(),
                    questions);
        }
    }

    public record OptionInput(@NotBlank @Size(max = 1000) String text, @NotNull Boolean correct) {
    }

    public record QuestionInput(@NotBlank @Size(max = 2000) String text, @NotNull QuestionType type,
                                @NotNull @Size(min = 2, max = 20) List<@NotNull @Valid OptionInput> options) {
    }

    public record OptionView(long id, String text, @JsonInclude(JsonInclude.Include.NON_NULL) Boolean correct) {
    }

    public record QuestionView(long id, String text, QuestionType type, List<OptionView> options) {
        public static QuestionView of(Question question, boolean showKey) {
            var options = question.getOptions().stream().map(option -> new OptionView(option.getId(),
                    option.getText(), showKey ? Boolean.valueOf(option.isCorrect()) : null)).toList();
            return new QuestionView(question.getId(), question.getText(), question.getType(), options);
        }
    }

    public record Answers(@NotNull @Size(max = 100)
                          Map<@NotNull @Positive Long, @NotNull @Size(max = 20)
                                  List<@NotNull @Positive Long>> answers) {
    }

    public record Attempt(long id, long quizId, Instant startedAt, Instant expiresAt) {
        public static Attempt of(QuizSubmission attempt) {
            return new Attempt(attempt.getId(), attempt.getQuiz().getId(), attempt.getStartedAt(),
                    attempt.getExpiresAt());
        }
    }

    public record Result(long id, long quizId, long studentId, int score, int maxScore, Instant takenAt) {
        public static Result of(QuizSubmission attempt) {
            return new Result(attempt.getId(), attempt.getQuiz().getId(), attempt.getStudent().getId(),
                    attempt.getScore(), attempt.getMaxScore(), attempt.getTakenAt());
        }
    }
}
