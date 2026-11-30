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
import ru.mephi.orm.dto.Courses;
import ru.mephi.orm.service.ContentService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContentController {
    private final ContentService content;

    @GetMapping("/modules/{id}")
    public Courses.ModuleView module(@PathVariable @Positive long id) {
        return content.module(id);
    }

    @PostMapping("/courses/{courseId}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public Courses.ModuleView addModule(@PathVariable @Positive long courseId, @Valid @RequestBody Courses.ModuleInput input) {
        return content.addModule(courseId, input);
    }

    @PutMapping("/modules/{id}")
    public Courses.ModuleView updateModule(@PathVariable @Positive long id, @Valid @RequestBody Courses.ModuleInput input) {
        return content.updateModule(id, input);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable @Positive long id) {
        content.deleteModule(id);
    }

    @GetMapping("/lessons/{id}")
    public Courses.LessonView lesson(@PathVariable @Positive long id) {
        return content.lesson(id);
    }

    @PostMapping("/modules/{moduleId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public Courses.LessonView addLesson(@PathVariable @Positive long moduleId, @Valid @RequestBody Courses.LessonInput input) {
        return content.addLesson(moduleId, input);
    }

    @PutMapping("/lessons/{id}")
    public Courses.LessonView updateLesson(@PathVariable @Positive long id, @Valid @RequestBody Courses.LessonInput input) {
        return content.updateLesson(id, input);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable @Positive long id) {
        content.deleteLesson(id);
    }

    @GetMapping("/sessions/{id}")
    public Courses.SessionView session(@PathVariable @Positive long id) {
        return content.session(id);
    }

    @PostMapping("/lessons/{lessonId}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public Courses.SessionView addSession(@PathVariable @Positive long lessonId, @Valid @RequestBody Courses.SessionInput input) {
        return content.addSession(lessonId, input);
    }

    @PutMapping("/sessions/{id}")
    public Courses.SessionView updateSession(@PathVariable @Positive long id, @Valid @RequestBody Courses.SessionInput input) {
        return content.updateSession(id, input);
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSession(@PathVariable @Positive long id) {
        content.deleteSession(id);
    }

    @GetMapping("/courses/{courseId}/schedule")
    public List<Courses.SessionView> schedule(@PathVariable @Positive long courseId) {
        return content.schedule(courseId);
    }
}
