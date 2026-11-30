package ru.mephi.orm.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Course;
import ru.mephi.orm.domain.Role;
import ru.mephi.orm.domain.User;
import ru.mephi.orm.dto.Catalog;
import ru.mephi.orm.dto.Courses;
import ru.mephi.orm.repository.CourseRepository;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CourseService {
    private final CourseRepository courses;
    private final CatalogService catalog;
    private final Access access;

    public List<Courses.Summary> list(Long categoryId) {
        if (categoryId != null) {
            catalog.findCategory(categoryId);
            return courses.findByCategoryIdOrderByIdAsc(categoryId).stream().map(Courses.Summary::of).toList();
        }
        return courses.findAllByOrderByIdAsc().stream().map(Courses.Summary::of).toList();
    }

    public Courses.Detail detail(long id) {
        return detail(find(id));
    }

    @Transactional
    public Courses.Detail create(Courses.Input input) {
        var actor = access.actor();
        if (actor.role() != Role.ADMIN && (actor.role() != Role.TEACHER || !actor.id().equals(input.teacherId()))) {
            throw ApiException.forbidden();
        }
        var course = new Course(catalog.findCategory(input.categoryId()), teacher(input.teacherId()),
                input.title().strip(), input.description(), input.duration().strip(), input.startDate());
        updateTags(course, input.tagIds());
        courses.save(course);
        log.info("Created course {}", course.getId());
        return detail(course);
    }

    @Transactional
    public Courses.Detail update(long id, Courses.Input input) {
        var course = find(id);
        access.manage(course);
        if (!course.getTeacher().getId().equals(input.teacherId())) {
            access.admin();
            course.setTeacher(teacher(input.teacherId()));
        }
        course.setCategory(catalog.findCategory(input.categoryId()));
        course.setTitle(input.title().strip());
        course.setDescription(input.description());
        course.setDuration(input.duration().strip());
        course.setStartDate(input.startDate());
        updateTags(course, input.tagIds());
        return detail(course);
    }

    @Transactional
    public void delete(long id) {
        var course = find(id);
        access.manage(course);
        courses.delete(course);
    }

    Course find(long id) {
        return courses.findById(id).orElseThrow(() -> ApiException.missing("Course", id));
    }

    private User teacher(long id) {
        var user = access.user(id);
        if (user.getRole() != Role.TEACHER) {
            throw ApiException.invalid("The course teacher must have the TEACHER role");
        }
        return user;
    }

    private Courses.Detail detail(Course course) {
        var tags = course.getTagLinks().stream().map(link -> link.getTag())
                .map(tag -> new Catalog.Entry(tag.getId(), tag.getName())).toList();
        var modules = course.getModules().stream().map(Courses.ModuleView::of).toList();
        return new Courses.Detail(Courses.Summary.of(course), tags, modules);
    }

    private void updateTags(Course course, Set<Long> tagIds) {
        course.getTagLinks().removeIf(link -> !tagIds.contains(link.getTag().getId()));
        var attached = course.getTagLinks().stream().map(link -> link.getTag().getId()).collect(Collectors.toSet());
        tagIds.stream().sorted().filter(id -> !attached.contains(id))
                .forEach(id -> course.addTag(catalog.findTag(id)));
    }
}
