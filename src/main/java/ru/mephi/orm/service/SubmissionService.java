package ru.mephi.orm.service;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Submission;
import ru.mephi.orm.dto.Work;
import ru.mephi.orm.repository.SubmissionRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class SubmissionService {
    private final SubmissionRepository submissions;
    private final AssignmentService assignments;
    private final Access access;
    private final Clock clock;
    private final EntityManager entityManager;
    private final Notifications notifications;

    @Value("${app.mail.enabled:false}")
    private boolean emailEnabled;

    @Transactional
    public Work.SubmissionView submit(long assignmentId, Work.SubmissionInput input) {
        access.own(input.studentId());
        var student = access.student(input.studentId());
        var assignment = assignments.lock(assignmentId);
        access.enrolled(assignment.getLesson().getModule().getCourse().getId(), student.getId());
        if (submissions.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw ApiException.conflict("The student has already submitted this assignment");
        }
        var now = clock.instant();
        if (now.isAfter(assignment.getDueDate())) {
            throw ApiException.conflict("The assignment deadline has passed");
        }
        return Work.SubmissionView.of(submissions.save(new Submission(assignment, student, now, input.content(),
                null, null)));
    }

    @Transactional
    public Work.SubmissionView grade(long id, Work.Grade input) {
        var submission = find(id);
        var assignment = assignments.lock(submission.getAssignment().getId());
        access.manage(assignment.getLesson().getModule().getCourse());
        if (input.score() > assignment.getMaxScore()) {
            throw ApiException.invalid("The score must not exceed " + assignment.getMaxScore());
        }
        entityManager.refresh(submission);
        submission.setScore(input.score());
        submission.setFeedback(input.feedback());
        if (emailEnabled) {
            notifications.send(submission.getStudent().getEmail(), "Работа проверена",
                    assignment.getTitle() + "\nБаллы: " + input.score() + "/" + assignment.getMaxScore());
        }
        return Work.SubmissionView.of(submission);
    }

    public Work.SubmissionView get(long id) {
        var submission = find(id);
        if (!access.canManage(submission.getAssignment().getLesson().getModule().getCourse())) {
            access.own(submission.getStudent().getId());
        }
        return Work.SubmissionView.of(submission);
    }

    public List<Work.SubmissionView> forAssignment(long id) {
        var assignment = assignments.find(id);
        access.manage(assignment.getLesson().getModule().getCourse());
        return submissions.findByAssignmentIdOrderByIdAsc(id).stream().map(Work.SubmissionView::of).toList();
    }

    public List<Work.SubmissionView> forStudent(long studentId) {
        access.own(studentId);
        access.student(studentId);
        return submissions.findByStudentIdOrderByIdAsc(studentId).stream().map(Work.SubmissionView::of).toList();
    }

    private Submission find(long id) {
        return submissions.findById(id).orElseThrow(() -> ApiException.missing("Submission", id));
    }
}
