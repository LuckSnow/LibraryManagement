package com.example.librarymanagement.data.repository;

import com.example.librarymanagement.data.local.dao.FavoriteDao;
import com.example.librarymanagement.data.local.dao.ReadingProgressDao;
import com.example.librarymanagement.data.local.dao.UserLibraryDao;
import com.example.librarymanagement.util.AppExecutors;

/** Phase 1 dependency holder. Session-scoped operations begin in later phases. */
public final class LibraryRepository {
    private final FavoriteDao favorites;
    private final UserLibraryDao library;
    private final ReadingProgressDao progress;
    private final AppExecutors executors;

    public LibraryRepository(FavoriteDao favorites, UserLibraryDao library,
                             ReadingProgressDao progress, AppExecutors executors) {
        this.favorites = favorites;
        this.library = library;
        this.progress = progress;
        this.executors = executors;
    }
}
