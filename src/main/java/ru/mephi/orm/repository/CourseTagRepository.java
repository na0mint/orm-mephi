package ru.mephi.orm.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.CourseTag;

public interface CourseTagRepository extends JpaRepository<CourseTag, Long> {
    List<CourseTag> findByCourseIdOrderByIdAsc(long courseId);
}
