package ru.mephi.orm.web;

import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.orm.service.ProgressService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProgressController {
    private final ProgressService progress;

    @GetMapping("/courses/{courseId}/students/{studentId}/progress")
    public ProgressService.Progress progress(@PathVariable @Positive long courseId, @PathVariable @Positive long studentId) {
        return progress.forCourse(courseId, studentId);
    }
}
