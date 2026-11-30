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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.orm.dto.Work;
import ru.mephi.orm.service.AssignmentService;
import ru.mephi.orm.service.SubmissionService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AssignmentController {
    private final AssignmentService assignments;
    private final SubmissionService submissions;

    @GetMapping("/assignments/{id}")
    public Work.AssignmentView assignment(@PathVariable @Positive long id) {
        return assignments.get(id);
    }

    @GetMapping("/lessons/{id}/assignments")
    public List<Work.AssignmentView> lessonAssignments(@PathVariable @Positive long id) {
        return assignments.forLesson(id);
    }

    @GetMapping("/users/{id}/assignments")
    public List<Work.AssignmentView> studentAssignments(@PathVariable @Positive long id) {
        return assignments.forStudent(id);
    }

    @PostMapping("/lessons/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public Work.AssignmentView create(@PathVariable @Positive long id, @Valid @RequestBody Work.AssignmentInput input) {
        return assignments.create(id, input);
    }

    @PutMapping("/assignments/{id}")
    public Work.AssignmentView update(@PathVariable @Positive long id, @Valid @RequestBody Work.AssignmentInput input) {
        return assignments.update(id, input);
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        assignments.delete(id);
    }

    @PostMapping("/assignments/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public Work.SubmissionView submit(@PathVariable @Positive long id, @Valid @RequestBody Work.SubmissionInput input) {
        return submissions.submit(id, input);
    }

    @PutMapping("/submissions/{id}/grade")
    public Work.SubmissionView grade(@PathVariable @Positive long id, @Valid @RequestBody Work.Grade input) {
        return submissions.grade(id, input);
    }

    @GetMapping("/submissions/{id}")
    public Work.SubmissionView submission(@PathVariable @Positive long id) {
        return submissions.get(id);
    }

    @GetMapping("/assignments/{id}/submissions")
    public List<Work.SubmissionView> assignmentSubmissions(@PathVariable @Positive long id) {
        return submissions.forAssignment(id);
    }

    @GetMapping("/users/{id}/submissions")
    public List<Work.SubmissionView> studentSubmissions(@PathVariable @Positive long id) {
        return submissions.forStudent(id);
    }
}
