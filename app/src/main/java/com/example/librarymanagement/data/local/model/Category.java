package com.example.librarymanagement.data.local.model;

public final class Category {
    public final long id;
    public final String name;
    public final String description;

    public Category(long id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }
}
