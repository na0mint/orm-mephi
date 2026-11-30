package ru.mephi.orm.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Lesson;
import ru.mephi.orm.domain.LessonSession;
import ru.mephi.orm.domain.Module;
import ru.mephi.orm.dto.Courses;
import ru.mephi.orm.repository.LessonRepository;
import ru.mephi.orm.repository.LessonSessionRepository;
import ru.mephi.orm.repository.ModuleRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ContentService {
    private final CourseService courses;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final LessonSessionRepository sessions;
    private final Access access;

    public Courses.ModuleView module(long id) {
        return Courses.ModuleView.of(findModule(id));
    }

    @Transactional
    public Courses.ModuleView addModule(long courseId, Courses.ModuleInput input) {
        var course = courses.find(courseId);
        access.manage(course);
        var module = new Module(course, input.title().strip(), input.orderIndex(), input.description());
        return Courses.ModuleView.of(modules.save(module));
    }

    @Transactional
    public Courses.ModuleView updateModule(long id, Courses.ModuleInput input) {
        var module = findModule(id);
        access.manage(module.getCourse());
        module.setTitle(input.title().strip());
        module.setOrderIndex(input.orderIndex());
        module.setDescription(input.description());
        return Courses.ModuleView.of(module);
    }

    @Transactional
    public void deleteModule(long id) {
        var module = findModule(id);
        access.manage(module.getCourse());
        modules.delete(module);
    }

    public Courses.LessonView lesson(long id) {
        var lesson = findLesson(id);
        access.viewContent(lesson.getModule().getCourse());
        return Courses.LessonView.of(lesson);
    }

    @Transactional
    public Courses.LessonView addLesson(long moduleId, Courses.LessonInput input) {
        var module = findModule(moduleId);
        access.manage(module.getCourse());
        return Courses.LessonView.of(lessons.save(new Lesson(module, input.title().strip(), input.content(),
                input.videoUrl())));
    }

    @Transactional
    public Courses.LessonView updateLesson(long id, Courses.LessonInput input) {
        var lesson = findLesson(id);
        access.manage(lesson.getModule().getCourse());
        lesson.setTitle(input.title().strip());
        lesson.setContent(input.content());
        lesson.setVideoUrl(input.videoUrl());
        return Courses.LessonView.of(lesson);
    }

    @Transactional
    public void deleteLesson(long id) {
        var lesson = findLesson(id);
        access.manage(lesson.getModule().getCourse());
        lessons.delete(lesson);
    }

    public List<Courses.SessionView> schedule(long courseId) {
        access.viewContent(courses.find(courseId));
        return sessions.findByLessonModuleCourseIdOrderByStartsAtAscIdAsc(courseId).stream()
                .map(Courses.SessionView::of).toList();
    }

    public Courses.SessionView session(long id) {
        var session = findSession(id);
        access.viewContent(session.getLesson().getModule().getCourse());
        return Courses.SessionView.of(session);
    }

    @Transactional
    public Courses.SessionView addSession(long lessonId, Courses.SessionInput input) {
        var lesson = findLesson(lessonId);
        access.manage(lesson.getModule().getCourse());
        validateSession(input);
        return Courses.SessionView.of(sessions.save(new LessonSession(lesson, input.startsAt(),
                input.endsAt(), input.location().strip())));
    }

    @Transactional
    public Courses.SessionView updateSession(long id, Courses.SessionInput input) {
        var session = findSession(id);
        access.manage(session.getLesson().getModule().getCourse());
        validateSession(input);
        session.setStartsAt(input.startsAt());
        session.setEndsAt(input.endsAt());
        session.setLocation(input.location().strip());
        return Courses.SessionView.of(session);
    }

    @Transactional
    public void deleteSession(long id) {
        var session = findSession(id);
        access.manage(session.getLesson().getModule().getCourse());
        sessions.delete(session);
    }

    Module findModule(long id) {
        return modules.findById(id).orElseThrow(() -> ApiException.missing("Module", id));
    }

    Lesson findLesson(long id) {
        return lessons.findById(id).orElseThrow(() -> ApiException.missing("Lesson", id));
    }

    private LessonSession findSession(long id) {
        return sessions.findById(id).orElseThrow(() -> ApiException.missing("Lesson session", id));
    }

    private static void validateSession(Courses.SessionInput input) {
        if (!input.endsAt().isAfter(input.startsAt())) {
            throw ApiException.invalid("endsAt must be later than startsAt");
        }
    }
}
