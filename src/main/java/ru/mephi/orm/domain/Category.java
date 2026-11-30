package ru.mephi.orm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Entity
@Table(name = "categories")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category extends Identified {
    @Setter
    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    public Category(String name) {
        this.name = name;
    }
}
