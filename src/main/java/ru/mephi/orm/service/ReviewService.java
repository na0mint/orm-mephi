package ru.mephi.orm.service;

import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.CourseReview;
import ru.mephi.orm.domain.EnrollmentStatus;
import ru.mephi.orm.dto.Participation;
import ru.mephi.orm.repository.CourseReviewRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ReviewService {
    private final CourseReviewRepository reviews;
    private final CourseService courses;
    private final EnrollmentService enrollments;
    private final Access access;
    private final Clock clock;

    public List<Participation.Review> list(long courseId) {
        courses.find(courseId);
        return reviews.findByCourseIdOrderByIdAsc(courseId).stream().map(Participation.Review::of).toList();
    }

    @Transactional
    public Participation.Review create(long courseId, Participation.ReviewInput input) {
        var student = access.student(access.actor().id());
        var course = courses.find(courseId);
        if (enrollments.find(courseId, student.getId()).getStatus() != EnrollmentStatus.COMPLETED) {
            throw ApiException.conflict("Complete the course before reviewing it");
        }
        if (reviews.findByCourseIdAndStudentId(courseId, student.getId()).isPresent()) {
            throw ApiException.conflict("The student has already reviewed this course");
        }
        return Participation.Review.of(reviews.save(new CourseReview(course, student, input.rating(),
                input.comment(), clock.instant())));
    }

    @Transactional
    public Participation.Review update(long courseId, Participation.ReviewInput input) {
        var review = findOwn(courseId);
        review.setRating(input.rating());
        review.setComment(input.comment());
        return Participation.Review.of(review);
    }

    @Transactional
    public void delete(long courseId) {
        reviews.delete(findOwn(courseId));
    }

    private CourseReview findOwn(long courseId) {
        long userId = access.actor().id();
        return reviews.findByCourseIdAndStudentId(courseId, userId)
                .orElseThrow(() -> ApiException.missing("Review for course", courseId));
    }
}
