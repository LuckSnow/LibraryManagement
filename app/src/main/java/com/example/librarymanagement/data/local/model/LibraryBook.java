package com.example.librarymanagement.data.local.model;

public final class LibraryBook {
    public final Book book;
    public final String readingStatus;
    public final ReadingProgress progress;

    public LibraryBook(Book book, String readingStatus, ReadingProgress progress) {
        this.book = book;
        this.readingStatus = readingStatus;
        this.progress = progress;
    }
}
