package ru.mephi.orm.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.orm.domain.Quiz;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quiz q where q.id = :id")
    Optional<Quiz> lockById(long id);

    Optional<Quiz> findByModuleId(long moduleId);
}
