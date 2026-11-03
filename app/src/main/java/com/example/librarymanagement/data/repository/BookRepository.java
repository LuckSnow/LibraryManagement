package com.example.librarymanagement.data.repository;

import com.example.librarymanagement.data.local.dao.BookCategoryDao;
import com.example.librarymanagement.data.local.dao.BookDao;
import com.example.librarymanagement.data.local.dao.CategoryDao;
import com.example.librarymanagement.util.AppExecutors;

/** Phase 1 dependency holder. Catalog authorization and workflows begin in Phase 3. */
public final class BookRepository {
    private final BookDao books;
    private final CategoryDao categories;
    private final BookCategoryDao bookCategories;
    private final AppExecutors executors;

    public BookRepository(BookDao books, CategoryDao categories,
                          BookCategoryDao bookCategories, AppExecutors executors) {
        this.books = books;
        this.categories = categories;
        this.bookCategories = bookCategories;
        this.executors = executors;
    }
}
