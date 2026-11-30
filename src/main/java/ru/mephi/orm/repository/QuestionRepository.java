package ru.mephi.orm.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.orm.domain.Question;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    @EntityGraph(attributePaths = "options")
    List<Question> findByQuizIdOrderByIdAsc(long quizId);
}
