package ru.mephi.orm.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import ru.mephi.orm.domain.AnswerOption;
import ru.mephi.orm.domain.Question;
import ru.mephi.orm.domain.QuestionType;
import ru.mephi.orm.dto.Quizzes;

final class QuizGrader {
    private QuizGrader() {
    }

    static void validateQuestion(Quizzes.QuestionInput input) {
        long correct = input.options().stream().filter(Quizzes.OptionInput::correct).count();
        if (correct == 0 || correct == input.options().size()
                || (input.type() == QuestionType.SINGLE && correct != 1)) {
            throw ApiException.invalid("A question needs correct and incorrect options; SINGLE requires one correct option");
        }
        long distinct = input.options().stream().map(option -> option.text().strip()).distinct().count();
        if (distinct != input.options().size()) {
            throw ApiException.invalid("Answer option texts must be distinct");
        }
    }

    static int score(List<Question> questions, Map<Long, List<Long>> answers) {
        var questionIds = questions.stream().map(Question::getId).collect(Collectors.toSet());
        if (!questionIds.containsAll(answers.keySet())) {
            throw ApiException.invalid("An answer references a question outside this quiz");
        }

        int score = 0;
        for (var question : questions) {
            var selected = answers.getOrDefault(question.getId(), List.of());
            if (matches(question, selected)) {
                score++;
            }
        }
        return score;
    }

    private static boolean matches(Question question, List<Long> selection) {
        var selected = new HashSet<>(selection);
        var allowed = question.getOptions().stream().map(AnswerOption::getId).collect(Collectors.toSet());
        if (selected.size() != selection.size() || !allowed.containsAll(selected)
                || (question.getType() == QuestionType.SINGLE && selected.size() > 1)) {
            throw ApiException.invalid("Invalid options for question " + question.getId());
        }
        var correct = question.getOptions().stream().filter(AnswerOption::isCorrect)
                .map(AnswerOption::getId).collect(Collectors.toSet());
        return selected.equals(correct);
    }
}
