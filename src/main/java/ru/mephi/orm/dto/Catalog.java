package ru.mephi.orm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class Catalog {
    private Catalog() {
    }

    public record Name(@NotBlank @Size(max = 100) String name) {
    }

    public record Entry(long id, String name) {
    }
}
