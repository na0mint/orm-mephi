package ru.mephi.orm.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.CourseReview;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    List<CourseReview> findByCourseIdOrderByIdAsc(long courseId);

    Optional<CourseReview> findByCourseIdAndStudentId(long courseId, long studentId);
}
