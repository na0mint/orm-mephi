package ru.mephi.orm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Entity
@Table(name = "lesson_sessions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LessonSession extends Identified {
    @Setter
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Setter
    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Setter
    @Column(name = "location", nullable = false, length = 500)
    private String location;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    public LessonSession(Lesson lesson, Instant startsAt, Instant endsAt, String location) {
        this.lesson = lesson;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.location = location;
    }
}
