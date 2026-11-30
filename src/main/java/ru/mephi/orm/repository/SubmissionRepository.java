package ru.mephi.orm.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.Submission;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    boolean existsByAssignmentIdAndStudentId(long assignmentId, long studentId);

    boolean existsByAssignmentIdAndScoreGreaterThan(long assignmentId, int score);

    List<Submission> findByAssignmentIdOrderByIdAsc(long assignmentId);

    List<Submission> findByStudentIdOrderByIdAsc(long studentId);

    @EntityGraph(attributePaths = {"assignment", "assignment.lesson", "assignment.lesson.module"})
    List<Submission> findByStudentIdAndAssignmentLessonModuleCourseId(long studentId, long courseId);
}
