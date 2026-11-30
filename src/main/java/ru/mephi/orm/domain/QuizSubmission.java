package ru.mephi.orm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Entity
@Table(name = "quiz_submissions", uniqueConstraints = @UniqueConstraint(columnNames = {"quiz_id", "student_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuizSubmission extends Identified {
    @Setter
    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Setter
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Setter
    @Column(name = "taken_at")
    private Instant takenAt;

    @Setter
    @Column(name = "score")
    private Integer score;

    @Setter
    @Column(name = "max_score", nullable = false)
    private int maxScore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    public QuizSubmission(Quiz quiz, User student, Instant startedAt, Instant expiresAt, Instant takenAt, Integer score, int maxScore) {
        this.quiz = quiz;
        this.student = student;
        this.startedAt = startedAt;
        this.expiresAt = expiresAt;
        this.takenAt = takenAt;
        this.score = score;
        this.maxScore = maxScore;
    }
}
