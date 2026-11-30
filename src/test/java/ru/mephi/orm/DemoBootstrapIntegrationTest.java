package ru.mephi.orm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.mephi.orm.config.DemoBootstrap;
import ru.mephi.orm.repository.CourseRepository;
import ru.mephi.orm.repository.UserRepository;

@SpringBootTest(properties = {"app.demo.enabled=true", "app.demo.password=disposable-test-password"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DemoBootstrapIntegrationTest {
    @Autowired DemoBootstrap bootstrap;
    @Autowired UserRepository users;
    @Autowired CourseRepository courses;
    @Autowired MockMvc mvc;

    @Test
    void seedsAUsableAndIdempotentDemo() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        var teacher = users.findByEmail("teacher@example.test").orElseThrow();
        var student = users.findByEmail("student@example.test").orElseThrow();
        assertThat(student.getPasswordHash()).isNotEqualTo(teacher.getPasswordHash());
        var course = courses.findAllByOrderByIdAsc().stream()
                .filter(candidate -> candidate.getTitle().equals("Основы Hibernate")).findFirst().orElseThrow();
        long initialCount = courses.count();
        bootstrap.run(new DefaultApplicationArguments(new String[0]));
        assertThat(courses.count()).isEqualTo(initialCount);

        var login = mvc.perform(post("/api/session").with(csrf()).param("email", student.getEmail())
                        .param("password", "disposable-test-password"))
                .andExpect(status().isNoContent()).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(get("/api/courses/{id}", course.getId()).session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.modules.length()").value(2));
        mvc.perform(get("/api/courses/{id}/schedule", course.getId()).session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].location").value("Онлайн"));
        mvc.perform(get("/api/courses/{courseId}/students/{studentId}/progress", course.getId(), student.getId())
                        .session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.gradedAssignments.earned").value(9))
                .andExpect(jsonPath("$.completedQuizzes.earned").value(1));
    }
}
