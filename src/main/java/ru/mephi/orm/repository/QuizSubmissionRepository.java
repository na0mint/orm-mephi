package ru.mephi.orm.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.QuizSubmission;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
    Optional<QuizSubmission> findByQuizIdAndStudentId(long quizId, long studentId);

    boolean existsByQuizId(long quizId);

    List<QuizSubmission> findByQuizIdAndTakenAtIsNotNullOrderByIdAsc(long quizId);

    List<QuizSubmission> findByStudentIdAndTakenAtIsNotNullOrderByIdAsc(long studentId);

    List<QuizSubmission> findByStudentIdAndTakenAtIsNotNullAndQuizModuleCourseId(long studentId, long courseId);
}
