package ru.mephi.orm.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ru.mephi.orm.domain.Category;
import ru.mephi.orm.domain.CourseReview;
import ru.mephi.orm.domain.Profile;
import ru.mephi.orm.domain.Tag;
import ru.mephi.orm.repository.CategoryRepository;
import ru.mephi.orm.repository.CourseReviewRepository;
import ru.mephi.orm.repository.ProfileRepository;
import ru.mephi.orm.repository.TagRepository;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoLookups {
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final ProfileRepository profiles;
    private final CourseReviewRepository reviews;

    Category category(String name) {
        return categories.findByName(name).orElseGet(() -> categories.save(new Category(name)));
    }

    Tag tag(String name) {
        return tags.findByName(name).orElseGet(() -> tags.save(new Tag(name)));
    }

    void addProfile(Profile profile) {
        profiles.save(profile);
    }

    void addReview(CourseReview review) {
        reviews.save(review);
    }
}
