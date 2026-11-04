package com.example.librarymanagement.data.local.model;

public final class Book {
    public final long id;
    public final Long gutendexId;
    public final String openLibraryWorkId;
    public final Integer firstPublishYear;
    public final boolean hasEbook;
    public final boolean hasPhysical;
    public final String title;
    public final String author;
    public final String description;
    public final String coverUrl;
    public final String languageCode;
    public final int downloadCount;
    public final String readFormat;
    public final String readUrl;
    public final String readMimeType;
    public final String rightsStatus;
    public final boolean readable;
    public final boolean published;
    public final long createdAt;
    public final long updatedAt;

    public Book(long id, Long gutendexId, String openLibraryWorkId,
                Integer firstPublishYear, boolean hasEbook, boolean hasPhysical,
                String title, String author, String description,
                String coverUrl, String languageCode, int downloadCount, String readFormat,
                String readUrl, String readMimeType, String rightsStatus,
                boolean readable, boolean published,
                long createdAt, long updatedAt) {
        this.id = id;
        this.gutendexId = gutendexId;
        this.openLibraryWorkId = openLibraryWorkId;
        this.firstPublishYear = firstPublishYear;
        this.hasEbook = hasEbook;
        this.hasPhysical = hasPhysical;
        this.title = title;
        this.author = author;
        this.description = description;
        this.coverUrl = coverUrl;
        this.languageCode = languageCode;
        this.downloadCount = downloadCount;
        this.readFormat = readFormat;
        this.readUrl = readUrl;
        this.readMimeType = readMimeType;
        this.rightsStatus = rightsStatus;
        this.readable = readable;
        this.published = published;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
