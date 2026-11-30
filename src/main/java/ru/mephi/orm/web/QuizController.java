package ru.mephi.orm.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.orm.dto.Quizzes;
import ru.mephi.orm.service.QuizAttemptService;
import ru.mephi.orm.service.QuizService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuizController {
    private final QuizService quizzes;
    private final QuizAttemptService attempts;

    @GetMapping("/quizzes/{id}")
    public Quizzes.QuizView quiz(@PathVariable @Positive long id) {
        return quizzes.get(id);
    }

    @GetMapping("/modules/{id}/quiz")
    public Quizzes.QuizView moduleQuiz(@PathVariable @Positive long id) {
        return quizzes.forModule(id);
    }

    @PostMapping("/modules/{id}/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public Quizzes.QuizView create(@PathVariable @Positive long id, @Valid @RequestBody Quizzes.QuizInput input) {
        return quizzes.create(id, input);
    }

    @PutMapping("/quizzes/{id}")
    public Quizzes.QuizView update(@PathVariable @Positive long id, @Valid @RequestBody Quizzes.QuizInput input) {
        return quizzes.update(id, input);
    }

    @DeleteMapping("/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        quizzes.delete(id);
    }

    @PostMapping("/quizzes/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public Quizzes.QuestionView addQuestion(@PathVariable @Positive long id, @Valid @RequestBody Quizzes.QuestionInput input) {
        return quizzes.addQuestion(id, input);
    }

    @PutMapping("/questions/{id}")
    public Quizzes.QuestionView updateQuestion(@PathVariable @Positive long id, @Valid @RequestBody Quizzes.QuestionInput input) {
        return quizzes.updateQuestion(id, input);
    }

    @DeleteMapping("/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuestion(@PathVariable @Positive long id) {
        quizzes.deleteQuestion(id);
    }

    @PostMapping("/quizzes/{id}/start")
    public Quizzes.Attempt start(@PathVariable @Positive long id) {
        return attempts.start(id);
    }

    @PostMapping("/quizzes/{id}/submit")
    public Quizzes.Result submit(@PathVariable @Positive long id, @Valid @RequestBody Quizzes.Answers input) {
        return attempts.submit(id, input);
    }

    @GetMapping("/quizzes/{id}/results")
    public List<Quizzes.Result> results(@PathVariable @Positive long id) {
        return attempts.forQuiz(id);
    }

    @GetMapping("/users/{id}/quiz-results")
    public List<Quizzes.Result> studentResults(@PathVariable @Positive long id) {
        return attempts.forStudent(id);
    }
}
