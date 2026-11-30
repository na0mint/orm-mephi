package ru.mephi.orm.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "course_tags", uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "tag_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseTag extends Identified {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tag_id", nullable = false)
    private Tag tag;

    public CourseTag(Course course, Tag tag) {
        this.course = course;
        this.tag = tag;
    }
}
