package com.example.librarymanagement.data.local.model;

public final class Favorite {
    public final long userId;
    public final long bookId;
    public final long createdAt;

    public Favorite(long userId, long bookId, long createdAt) {
        this.userId = userId;
        this.bookId = bookId;
        this.createdAt = createdAt;
    }
}
