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
@Table(name = "submissions", uniqueConstraints = @UniqueConstraint(columnNames = {"assignment_id", "student_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Submission extends Identified {
    @Setter
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Setter
    @Column(name = "content", nullable = false, length = 20000)
    private String content;

    @Setter
    @Column(name = "score")
    private Integer score;

    @Setter
    @Column(name = "feedback", length = 5000)
    private String feedback;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    public Submission(Assignment assignment, User student, Instant submittedAt, String content, Integer score, String feedback) {
        this.assignment = assignment;
        this.student = student;
        this.submittedAt = submittedAt;
        this.content = content;
        this.score = score;
        this.feedback = feedback;
    }
}
