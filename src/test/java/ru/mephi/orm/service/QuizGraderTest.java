package ru.mephi.orm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import ru.mephi.orm.domain.Question;
import ru.mephi.orm.domain.QuestionType;
import ru.mephi.orm.dto.Quizzes;

class QuizGraderTest {
    @Test
    void singleChoiceScoresOneForTheCorrectOption() {
        assertThat(QuizGrader.score(List.of(single()), Map.of(10L, List.of(1L)))).isEqualTo(1);
    }

    @Test
    void missingAndIncorrectAnswersScoreZero() {
        assertThat(QuizGrader.score(List.of(single()), Map.of())).isZero();
        assertThat(QuizGrader.score(List.of(single()), Map.of(10L, List.of(2L)))).isZero();
    }

    @Test
    void multipleChoiceRequiresTheExactSetInAnyOrder() {
        var question = question(QuestionType.MULTIPLE, true, false, true);
        assertThat(QuizGrader.score(List.of(question), Map.of(10L, List.of(3L, 1L)))).isEqualTo(1);
        assertThat(QuizGrader.score(List.of(question), Map.of(10L, List.of(1L)))).isZero();
        assertThat(QuizGrader.score(List.of(question), Map.of(10L, List.of(1L, 2L, 3L)))).isZero();
    }

    @Test
    void rejectsUnknownQuestions() {
        assertBadRequest(() -> QuizGrader.score(List.of(single()), Map.of(99L, List.of(1L))));
    }

    @Test
    void rejectsUnknownOptionsAndDuplicateChoices() {
        assertBadRequest(() -> QuizGrader.score(List.of(single()), Map.of(10L, List.of(99L))));
        assertBadRequest(() -> QuizGrader.score(List.of(single()), Map.of(10L, List.of(1L, 1L))));
    }

    @Test
    void rejectsMultipleSelectionsForASingleChoiceQuestion() {
        assertBadRequest(() -> QuizGrader.score(List.of(single()), Map.of(10L, List.of(1L, 2L))));
    }

    @Test
    void rejectsInvalidAnswerKeysAndDuplicateOptionTexts() {
        var right = new Quizzes.OptionInput("Right", true);
        var wrong = new Quizzes.OptionInput("Wrong", false);
        var alsoRight = new Quizzes.OptionInput("Also right", true);
        QuizGrader.validateQuestion(new Quizzes.QuestionInput("A", QuestionType.MULTIPLE,
                List.of(right, alsoRight, wrong)));
        assertBadRequest(() -> QuizGrader.validateQuestion(new Quizzes.QuestionInput("A", QuestionType.SINGLE,
                List.of(right, alsoRight, wrong))));
        assertBadRequest(() -> QuizGrader.validateQuestion(new Quizzes.QuestionInput("A", QuestionType.MULTIPLE,
                List.of(right, alsoRight))));
        assertBadRequest(() -> QuizGrader.validateQuestion(new Quizzes.QuestionInput("A", QuestionType.SINGLE,
                List.of(right, new Quizzes.OptionInput(" Right ", false)))));
    }

    private static Question single() {
        return question(QuestionType.SINGLE, true, false);
    }

    private static Question question(QuestionType type, boolean... correctness) {
        var question = new Question(null, "Example", type);
        ReflectionTestUtils.setField(question, "id", 10L);
        for (int i = 0; i < correctness.length; i++) {
            question.addOption("Option " + i, correctness[i]);
            ReflectionTestUtils.setField(question.getOptions().getLast(), "id", i + 1L);
        }
        return question;
    }

    private static void assertBadRequest(ThrowingAction action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
                error -> assertThat(error.status()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run();
    }
}
