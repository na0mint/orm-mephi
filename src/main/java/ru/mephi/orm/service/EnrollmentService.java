package ru.mephi.orm.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Enrollment;
import ru.mephi.orm.domain.EnrollmentStatus;
import ru.mephi.orm.dto.Participation;
import ru.mephi.orm.repository.EnrollmentRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EnrollmentService {
    private final EnrollmentRepository enrollments;
    private final CourseService courses;
    private final Access access;
    private final Clock clock;

    @Transactional
    public Participation.EnrollmentView enroll(long courseId, long studentId) {
        access.own(studentId);
        var course = courses.find(courseId);
        var student = access.student(studentId);
        if (enrollments.existsByCourseIdAndStudentId(courseId, studentId)) {
            throw ApiException.conflict("The student is already enrolled in this course");
        }
        var enrollment = new Enrollment(student, course, LocalDate.now(clock), EnrollmentStatus.ACTIVE);
        return Participation.EnrollmentView.of(enrollments.save(enrollment));
    }

    @Transactional
    public void withdraw(long courseId, long studentId) {
        access.own(studentId);
        enrollments.delete(find(courseId, studentId));
    }

    @Transactional
    public Participation.EnrollmentView update(long courseId, long studentId, Participation.Status input) {
        access.manage(courses.find(courseId));
        var enrollment = find(courseId, studentId);
        enrollment.setStatus(input.status());
        return Participation.EnrollmentView.of(enrollment);
    }

    public List<Participation.EnrollmentView> students(long courseId) {
        access.manage(courses.find(courseId));
        return enrollments.findByCourseIdOrderByIdAsc(courseId).stream().map(Participation.EnrollmentView::of).toList();
    }

    public List<Participation.EnrollmentView> courses(long studentId) {
        access.own(studentId);
        access.student(studentId);
        return enrollments.findByStudentIdOrderByIdAsc(studentId).stream().map(Participation.EnrollmentView::of).toList();
    }

    Enrollment find(long courseId, long studentId) {
        return enrollments.findByCourseIdAndStudentId(courseId, studentId)
                .orElseThrow(() -> ApiException.missing("Enrollment for student", studentId));
    }
}
