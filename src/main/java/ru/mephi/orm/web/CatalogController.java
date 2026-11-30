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
import ru.mephi.orm.dto.Catalog;
import ru.mephi.orm.service.CatalogService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;

    @GetMapping("/categories")
    public List<Catalog.Entry> categories() {
        return catalog.categories();
    }

    @GetMapping("/categories/{id}")
    public Catalog.Entry category(@PathVariable @Positive long id) {
        return catalog.category(id);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Catalog.Entry createCategory(@Valid @RequestBody Catalog.Name input) {
        return catalog.createCategory(input);
    }

    @PutMapping("/categories/{id}")
    public Catalog.Entry renameCategory(@PathVariable @Positive long id, @Valid @RequestBody Catalog.Name input) {
        return catalog.renameCategory(id, input);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable @Positive long id) {
        catalog.deleteCategory(id);
    }

    @GetMapping("/tags")
    public List<Catalog.Entry> tags() {
        return catalog.tags();
    }

    @GetMapping("/tags/{id}")
    public Catalog.Entry tag(@PathVariable @Positive long id) {
        return catalog.tag(id);
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public Catalog.Entry createTag(@Valid @RequestBody Catalog.Name input) {
        return catalog.createTag(input);
    }

    @PutMapping("/tags/{id}")
    public Catalog.Entry renameTag(@PathVariable @Positive long id, @Valid @RequestBody Catalog.Name input) {
        return catalog.renameTag(id, input);
    }

    @DeleteMapping("/tags/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTag(@PathVariable @Positive long id) {
        catalog.deleteTag(id);
    }
}
