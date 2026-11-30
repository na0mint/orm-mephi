package ru.mephi.orm.service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.QuizSubmission;
import ru.mephi.orm.dto.Quizzes;
import ru.mephi.orm.repository.QuizSubmissionRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class QuizAttemptService {
    private final QuizService quizzes;
    private final QuizSubmissionRepository attempts;
    private final Access access;
    private final Clock clock;

    @Transactional
    public Quizzes.Attempt start(long quizId) {
        var student = access.student(access.actor().id());
        var quiz = quizzes.lock(quizId);
        access.enrolled(quiz.getModule().getCourse().getId(), student.getId());
        var now = clock.instant();
        var existing = attempts.findByQuizIdAndStudentId(quizId, student.getId());
        if (existing.isPresent()) {
            var attempt = existing.get();
            if (attempt.getTakenAt() != null || !now.isBefore(attempt.getExpiresAt())) {
                throw ApiException.conflict("The quiz attempt has already ended");
            }
            return Quizzes.Attempt.of(attempt);
        }
        int count = quiz.getQuestions().size();
        if (count == 0) {
            throw ApiException.conflict("Add questions before taking the quiz");
        }
        var attempt = new QuizSubmission(quiz, student, now, now.plus(quiz.getTimeLimit(), ChronoUnit.MINUTES),
                null, null, count);
        return Quizzes.Attempt.of(attempts.save(attempt));
    }

    @Transactional
    public Quizzes.Result submit(long quizId, Quizzes.Answers input) {
        var student = access.student(access.actor().id());
        var quiz = quizzes.lock(quizId);
        access.enrolled(quiz.getModule().getCourse().getId(), student.getId());
        var attempt = attempts.findByQuizIdAndStudentId(quizId, student.getId())
                .orElseThrow(() -> ApiException.conflict("Start the quiz before submitting answers"));
        var now = clock.instant();
        if (attempt.getTakenAt() != null || !now.isBefore(attempt.getExpiresAt())) {
            throw ApiException.conflict("The quiz attempt has already ended");
        }
        int score = QuizGrader.score(quizzes.questions(quizId), input.answers());
        attempt.setScore(score);
        attempt.setTakenAt(now);
        return Quizzes.Result.of(attempt);
    }

    public List<Quizzes.Result> forQuiz(long quizId) {
        access.manage(quizzes.find(quizId).getModule().getCourse());
        return attempts.findByQuizIdAndTakenAtIsNotNullOrderByIdAsc(quizId).stream().map(Quizzes.Result::of).toList();
    }

    public List<Quizzes.Result> forStudent(long studentId) {
        access.own(studentId);
        access.student(studentId);
        return attempts.findByStudentIdAndTakenAtIsNotNullOrderByIdAsc(studentId).stream()
                .map(Quizzes.Result::of).toList();
    }
}
