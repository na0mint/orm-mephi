package ru.mephi.orm.service;

import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Assignment;
import ru.mephi.orm.dto.Work;
import ru.mephi.orm.repository.AssignmentRepository;
import ru.mephi.orm.repository.SubmissionRepository;
import ru.mephi.orm.repository.EnrollmentRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AssignmentService {
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final ContentService content;
    private final Access access;
    private final Clock clock;
    private final EnrollmentRepository enrollments;
    private final Notifications notifications;

    @Value("${app.mail.enabled:false}")
    private boolean emailEnabled;

    public Work.AssignmentView get(long id) {
        var assignment = find(id);
        access.viewContent(assignment.getLesson().getModule().getCourse());
        return Work.AssignmentView.of(assignment);
    }

    public List<Work.AssignmentView> forLesson(long lessonId) {
        var lesson = content.findLesson(lessonId);
        access.viewContent(lesson.getModule().getCourse());
        return lesson.getAssignments().stream().map(Work.AssignmentView::of).toList();
    }

    public List<Work.AssignmentView> forStudent(long studentId) {
        access.own(studentId);
        access.student(studentId);
        return assignments.findByLessonModuleCourseEnrollmentsStudentIdOrderByDueDateAscIdAsc(studentId)
                .stream().map(Work.AssignmentView::of).toList();
    }

    @Transactional
    public Work.AssignmentView create(long lessonId, Work.AssignmentInput input) {
        var lesson = content.findLesson(lessonId);
        access.manage(lesson.getModule().getCourse());
        if (!input.dueDate().isAfter(clock.instant())) {
            throw ApiException.invalid("The assignment deadline must be in the future");
        }
        var assignment = assignments.save(new Assignment(lesson, input.title().strip(),
                input.description(), input.dueDate(), input.maxScore()));
        if (emailEnabled) {
            long courseId = lesson.getModule().getCourse().getId();
            enrollments.findByCourseIdOrderByIdAsc(courseId).forEach(enrollment ->
                    notifications.send(enrollment.getStudent().getEmail(), "Новое учебное задание",
                            assignment.getTitle() + "\nСрок сдачи: " + assignment.getDueDate()));
        }
        return Work.AssignmentView.of(assignment);
    }

    @Transactional
    public Work.AssignmentView update(long id, Work.AssignmentInput input) {
        var assignment = lock(id);
        access.manage(assignment.getLesson().getModule().getCourse());
        if (submissions.existsByAssignmentIdAndScoreGreaterThan(id, input.maxScore())) {
            throw ApiException.conflict("The new maximum is lower than an existing grade");
        }
        assignment.setTitle(input.title().strip());
        assignment.setDescription(input.description());
        assignment.setDueDate(input.dueDate());
        assignment.setMaxScore(input.maxScore());
        return Work.AssignmentView.of(assignment);
    }

    @Transactional
    public void delete(long id) {
        var assignment = lock(id);
        access.manage(assignment.getLesson().getModule().getCourse());
        assignments.delete(assignment);
    }

    Assignment find(long id) {
        return assignments.findById(id).orElseThrow(() -> ApiException.missing("Assignment", id));
    }

    Assignment lock(long id) {
        return assignments.lockById(id).orElseThrow(() -> ApiException.missing("Assignment", id));
    }
}
