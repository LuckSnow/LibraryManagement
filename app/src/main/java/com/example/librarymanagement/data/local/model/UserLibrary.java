package com.example.librarymanagement.data.local.model;

public final class UserLibrary {
    public final long userId;
    public final long bookId;
    public final String readingStatus;
    public final long addedAt;
    public final long updatedAt;

    public UserLibrary(long userId, long bookId, String readingStatus, long addedAt, long updatedAt) {
        this.userId = userId;
        this.bookId = bookId;
        this.readingStatus = readingStatus;
        this.addedAt = addedAt;
        this.updatedAt = updatedAt;
    }
}
