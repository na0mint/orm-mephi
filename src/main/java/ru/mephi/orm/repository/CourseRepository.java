package ru.mephi.orm.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @EntityGraph(attributePaths = {"teacher", "category"})
    List<Course> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"teacher", "category"})
    List<Course> findByCategoryIdOrderByIdAsc(long categoryId);
}
