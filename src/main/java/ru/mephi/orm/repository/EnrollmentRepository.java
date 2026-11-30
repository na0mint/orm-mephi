package ru.mephi.orm.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.Enrollment;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByCourseIdAndStudentId(long courseId, long studentId);

    boolean existsByCourseIdAndStudentId(long courseId, long studentId);

    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByCourseIdOrderByIdAsc(long courseId);

    @EntityGraph(attributePaths = {"course", "course.teacher", "course.category"})
    List<Enrollment> findByStudentIdOrderByIdAsc(long studentId);
}
