package ru.mephi.orm.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.LessonSession;

public interface LessonSessionRepository extends JpaRepository<LessonSession, Long> {
    List<LessonSession> findByLessonModuleCourseIdOrderByStartsAtAscIdAsc(long courseId);
}
