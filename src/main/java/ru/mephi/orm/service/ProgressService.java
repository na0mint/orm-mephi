package ru.mephi.orm.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.repository.QuizSubmissionRepository;
import ru.mephi.orm.repository.SubmissionRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProgressService {
    private final CourseService courses;
    private final Access access;
    private final SubmissionRepository submissions;
    private final QuizSubmissionRepository quizzes;

    public Progress forCourse(long courseId, long studentId) {
        var course = courses.find(courseId);
        if (!access.canManage(course)) {
            access.own(studentId);
        }
        access.student(studentId);
        var work = submissions.findByStudentIdAndAssignmentLessonModuleCourseId(studentId, courseId);
        var graded = work.stream().filter(submission -> submission.getScore() != null).toList();
        var results = quizzes.findByStudentIdAndTakenAtIsNotNullAndQuizModuleCourseId(studentId, courseId);
        return new Progress(courseId, studentId, work.size(),
                totals(graded.size(), graded.stream().mapToLong(s -> s.getScore()).sum(),
                        graded.stream().mapToLong(s -> s.getAssignment().getMaxScore()).sum()),
                totals(results.size(), results.stream().mapToLong(r -> r.getScore()).sum(),
                        results.stream().mapToLong(r -> r.getMaxScore()).sum()));
    }

    private static Totals totals(int count, long earned, long possible) {
        var percent = possible == 0 ? null : BigDecimal.valueOf(earned).movePointRight(2)
                .divide(BigDecimal.valueOf(possible), 2, RoundingMode.HALF_UP);
        return new Totals(count, earned, possible, percent);
    }

    public record Progress(long courseId, long studentId, int submittedAssignments, Totals gradedAssignments,
                           Totals completedQuizzes) {
    }

    public record Totals(int count, long earned, long possible, BigDecimal percent) {
    }
}
