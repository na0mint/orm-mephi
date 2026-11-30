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
import ru.mephi.orm.dto.Courses;
import ru.mephi.orm.service.CourseService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courses;

    @GetMapping("/courses")
    public List<Courses.Summary> courses(@RequestParam(required = false) @Positive Long categoryId) {
        return courses.list(categoryId);
    }

    @GetMapping("/courses/{id}")
    public Courses.Detail course(@PathVariable @Positive long id) {
        return courses.detail(id);
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public Courses.Detail create(@Valid @RequestBody Courses.Input input) {
        return courses.create(input);
    }

    @PutMapping("/courses/{id}")
    public Courses.Detail update(@PathVariable @Positive long id, @Valid @RequestBody Courses.Input input) {
        return courses.update(id, input);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        courses.delete(id);
    }
}
