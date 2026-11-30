package ru.mephi.orm.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.orm.dto.Participation;
import ru.mephi.orm.service.EnrollmentService;
import ru.mephi.orm.service.ReviewService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ParticipationController {
    private final EnrollmentService enrollments;
    private final ReviewService reviews;

    @PostMapping("/courses/{id}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public Participation.EnrollmentView enroll(@PathVariable @Positive long id, @RequestParam @Positive long user) {
        return enrollments.enroll(id, user);
    }

    @DeleteMapping("/courses/{id}/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable @Positive long id, @RequestParam @Positive long user) {
        enrollments.withdraw(id, user);
    }

    @PutMapping("/courses/{courseId}/enrollments/{studentId}")
    public Participation.EnrollmentView update(@PathVariable @Positive long courseId, @PathVariable @Positive long studentId, @Valid @RequestBody Participation.Status input) {
        return enrollments.update(courseId, studentId, input);
    }

    @GetMapping("/courses/{id}/students")
    public List<Participation.EnrollmentView> students(@PathVariable @Positive long id) {
        return enrollments.students(id);
    }

    @GetMapping("/users/{id}/courses")
    public List<Participation.EnrollmentView> courses(@PathVariable @Positive long id) {
        return enrollments.courses(id);
    }

    @GetMapping("/courses/{id}/reviews")
    public List<Participation.Review> reviews(@PathVariable @Positive long id) {
        return reviews.list(id);
    }

    @PostMapping("/courses/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Participation.Review review(@PathVariable @Positive long id, @Valid @RequestBody Participation.ReviewInput input) {
        return reviews.create(id, input);
    }

    @PutMapping("/courses/{id}/reviews/me")
    public Participation.Review updateReview(@PathVariable @Positive long id, @Valid @RequestBody Participation.ReviewInput input) {
        return reviews.update(id, input);
    }

    @DeleteMapping("/courses/{id}/reviews/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(@PathVariable @Positive long id) {
        reviews.delete(id);
    }
}
