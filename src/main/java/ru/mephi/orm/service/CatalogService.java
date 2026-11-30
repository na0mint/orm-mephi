package ru.mephi.orm.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Category;
import ru.mephi.orm.domain.Tag;
import ru.mephi.orm.dto.Catalog;
import ru.mephi.orm.repository.CategoryRepository;
import ru.mephi.orm.repository.TagRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CatalogService {
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final Access access;

    public List<Catalog.Entry> categories() {
        return categories.findAllByOrderByNameAsc().stream()
                .map(category -> new Catalog.Entry(category.getId(), category.getName())).toList();
    }

    public Catalog.Entry category(long id) {
        var category = findCategory(id);
        return new Catalog.Entry(category.getId(), category.getName());
    }

    @Transactional
    public Catalog.Entry createCategory(Catalog.Name input) {
        access.admin();
        var category = categories.save(new Category(input.name().strip()));
        return new Catalog.Entry(category.getId(), category.getName());
    }

    @Transactional
    public Catalog.Entry renameCategory(long id, Catalog.Name input) {
        access.admin();
        var category = findCategory(id);
        category.setName(input.name().strip());
        return new Catalog.Entry(id, category.getName());
    }

    @Transactional
    public void deleteCategory(long id) {
        access.admin();
        categories.delete(findCategory(id));
    }

    public List<Catalog.Entry> tags() {
        return tags.findAllByOrderByNameAsc().stream().map(tag -> new Catalog.Entry(tag.getId(), tag.getName())).toList();
    }

    public Catalog.Entry tag(long id) {
        var tag = findTag(id);
        return new Catalog.Entry(tag.getId(), tag.getName());
    }

    @Transactional
    public Catalog.Entry createTag(Catalog.Name input) {
        access.admin();
        var tag = tags.save(new Tag(input.name().strip()));
        return new Catalog.Entry(tag.getId(), tag.getName());
    }

    @Transactional
    public Catalog.Entry renameTag(long id, Catalog.Name input) {
        access.admin();
        var tag = findTag(id);
        tag.setName(input.name().strip());
        return new Catalog.Entry(id, tag.getName());
    }

    @Transactional
    public void deleteTag(long id) {
        access.admin();
        tags.delete(findTag(id));
    }

    Category findCategory(long id) {
        return categories.findById(id).orElseThrow(() -> ApiException.missing("Category", id));
    }

    Tag findTag(long id) {
        return tags.findById(id).orElseThrow(() -> ApiException.missing("Tag", id));
    }
}
