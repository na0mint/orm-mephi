package ru.mephi.orm.service;

import java.util.Objects;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import ru.mephi.orm.config.AccountPrincipal;
import ru.mephi.orm.domain.Course;
import ru.mephi.orm.domain.Role;
import ru.mephi.orm.domain.User;
import ru.mephi.orm.repository.EnrollmentRepository;
import ru.mephi.orm.repository.UserRepository;

@Component
public class Access {
    private final UserRepository users;
    private final EnrollmentRepository enrollments;

    public Access(UserRepository users, EnrollmentRepository enrollments) {
        this.users = users;
        this.enrollments = enrollments;
    }

    public AccountPrincipal actor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
            return principal;
        }
        throw ApiException.forbidden();
    }

    public void admin() {
        if (actor().role() != Role.ADMIN) {
            throw ApiException.forbidden();
        }
    }

    public void manage(Course course) {
        if (!canManage(course)) {
            throw ApiException.forbidden();
        }
    }

    public boolean canManage(Course course) {
        var account = actor();
        return account.role() == Role.ADMIN || Objects.equals(account.id(), course.getTeacher().getId());
    }

    public void own(long userId) {
        var account = actor();
        if (account.role() != Role.ADMIN && account.id() != userId) {
            throw ApiException.forbidden();
        }
    }

    public User student(long id) {
        var user = user(id);
        if (user.getRole() != Role.STUDENT) {
            throw ApiException.invalid("The account must have the STUDENT role");
        }
        return user;
    }

    public User user(long id) {
        return users.findById(id).orElseThrow(() -> ApiException.missing("User", id));
    }

    public void enrolled(long courseId, long studentId) {
        if (!enrollments.existsByCourseIdAndStudentId(courseId, studentId)) {
            throw ApiException.forbidden();
        }
    }

    public void viewContent(Course course) {
        if (!canManage(course)) {
            enrolled(course.getId(), actor().id());
        }
    }
}
