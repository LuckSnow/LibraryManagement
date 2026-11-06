package com.example.librarymanagement.data.local.model;

public final class SearchHistory {
    public final long userId;
    public final String keyword;
    public final long searchedAt;

    public SearchHistory(long userId, String keyword, long searchedAt) {
        this.userId = userId;
        this.keyword = keyword;
        this.searchedAt = searchedAt;
    }
}
