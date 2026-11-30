package ru.mephi.orm.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.orm.domain.Assignment;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Assignment a where a.id = :id")
    Optional<Assignment> lockById(long id);

    @EntityGraph(attributePaths = {"lesson", "lesson.module"})
    List<Assignment> findByLessonModuleCourseEnrollmentsStudentIdOrderByDueDateAscIdAsc(long studentId);
}
