package com.example.librarymanagement.data.local.model;

public final class ReadingProgress {
    public final long userId;
    public final long bookId;
    public final String locator;
    public final double progressPercent;
    public final long updatedAt;

    public ReadingProgress(long userId, long bookId, String locator,
                           double progressPercent, long updatedAt) {
        this.userId = userId;
        this.bookId = bookId;
        this.locator = locator;
        this.progressPercent = progressPercent;
        this.updatedAt = updatedAt;
    }
}
