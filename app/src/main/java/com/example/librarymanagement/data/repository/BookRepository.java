package com.example.librarymanagement.data.repository;

import android.database.sqlite.SQLiteConstraintException;
import android.net.Uri;

import com.example.librarymanagement.data.local.dao.BookCategoryDao;
import com.example.librarymanagement.data.local.dao.BookDao;
import com.example.librarymanagement.data.local.dao.CategoryDao;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.domain.ReaderEligibility;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Callable;

public final class BookRepository {
    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_AUTHOR_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 5000;
    private static final int MAX_LANGUAGE_LENGTH = 20;
    private static final int MAX_URL_LENGTH = 2048;
    private static final int MAX_CATEGORY_NAME_LENGTH = 100;
    private static final int MAX_CATEGORY_DESCRIPTION_LENGTH = 500;

    private final BookDao books;
    private final CategoryDao categories;
    private final BookCategoryDao bookCategories;
    private final AuthorizationGuard authorizationGuard;
    private final AppExecutors executors;

    public BookRepository(BookDao books, CategoryDao categories,
                          BookCategoryDao bookCategories,
                          AuthorizationGuard authorizationGuard,
                          AppExecutors executors) {
        this.books = books;
        this.categories = categories;
        this.bookCategories = bookCategories;
        this.authorizationGuard = authorizationGuard;
        this.executors = executors;
    }

    public void getDashboard(ResultCallback<DashboardStats, CatalogError> callback) {
        executeAdmin(() -> Result.success(new DashboardStats(
                books.countAll(), books.countPublished(), books.countDrafts(),
                categories.countAll())), callback);
    }

    public void listAdminBooks(ResultCallback<List<Book>, CatalogError> callback) {
        executeAdmin(() -> Result.success(books.listAdminBooks()), callback);
    }

    public void getBookEditorData(long bookId,
                                  ResultCallback<BookEditorData, CatalogError> callback) {
        executeAdmin(() -> {
            Book book = bookId == 0L ? null : books.findById(bookId);
            if (bookId != 0L && book == null) return Result.failure(CatalogError.BOOK_NOT_FOUND);
            List<Long> selected = book == null
                    ? Collections.emptyList() : bookCategories.listCategoryIds(bookId);
            return Result.success(new BookEditorData(book, categories.listAll(), selected));
        }, callback);
    }

    public void saveManualBook(BookInput input, ResultCallback<Book, CatalogError> callback) {
        executeAdmin(() -> {
            BookInput normalized = normalize(input);
            CatalogError validation = validateBook(normalized);
            if (validation != null) return Result.failure(validation);
            if (books.hasDuplicateManualBook(
                    normalized.title, normalized.author, normalized.id)) {
                return Result.failure(CatalogError.DUPLICATE_BOOK);
            }

            long now = System.currentTimeMillis();
            Book existing = normalized.id == 0L ? null : books.findById(normalized.id);
            if (normalized.id != 0L && existing == null) {
                return Result.failure(CatalogError.BOOK_NOT_FOUND);
            }
            Book book = new Book(
                    normalized.id,
                    existing == null ? null : existing.gutendexId,
                    existing == null ? null : existing.openLibraryWorkId,
                    existing == null ? null : existing.firstPublishYear,
                    normalized.hasEbook,
                    normalized.hasPhysical,
                    normalized.title,
                    normalized.author,
                    emptyToNull(normalized.description),
                    emptyToNull(normalized.coverUrl),
                    emptyToNull(normalized.languageCode),
                    existing == null ? 0 : existing.downloadCount,
                    normalized.readerConfigurationProvided
                            ? emptyToNull(normalized.readFormat)
                            : existing == null ? null : existing.readFormat,
                    normalized.readerConfigurationProvided
                            ? emptyToNull(normalized.readUrl)
                            : existing == null ? null : existing.readUrl,
                    normalized.readerConfigurationProvided
                            ? mimeTypeForFormat(normalized.readFormat)
                            : existing == null ? null : existing.readMimeType,
                    normalized.readerConfigurationProvided
                            ? normalized.rightsApproved ? "APPROVED" : "UNVERIFIED"
                            : existing == null ? "UNVERIFIED" : existing.rightsStatus,
                    normalized.readerConfigurationProvided
                            ? normalized.readable : existing != null && existing.readable,
                    normalized.published,
                    existing == null ? now : existing.createdAt,
                    now);
            try {
                long savedId = books.saveWithCategories(
                        book, new ArrayList<>(normalized.categoryIds));
                return savedId < 0
                        ? Result.failure(CatalogError.BOOK_NOT_FOUND)
                        : Result.success(books.findById(savedId));
            } catch (SQLiteConstraintException constraint) {
                return Result.failure(CatalogError.INVALID_CATEGORY_SELECTION);
            }
        }, callback);
    }

    public void setPublished(long bookId, boolean published,
                             ResultCallback<Book, CatalogError> callback) {
        executeAdmin(() -> {
            if (books.findById(bookId) == null) {
                return Result.failure(CatalogError.BOOK_NOT_FOUND);
            }
            boolean updated = books.setPublished(bookId, published, System.currentTimeMillis());
            return updated
                    ? Result.success(books.findById(bookId))
                    : Result.failure(CatalogError.BOOK_NOT_FOUND);
        }, callback);
    }

    public void deleteBook(long bookId, ResultCallback<Void, CatalogError> callback) {
        executeAdmin(() -> {
            Book book = books.findById(bookId);
            if (book == null) return Result.failure(CatalogError.BOOK_NOT_FOUND);
            if (books.countUserReferences(bookId) > 0) {
                return Result.failure(CatalogError.BOOK_IN_USE);
            }
            return books.deleteBook(bookId)
                    ? Result.success(null)
                    : Result.failure(CatalogError.BOOK_NOT_FOUND);
        }, callback);
    }

    public void listCategories(ResultCallback<List<Category>, CatalogError> callback) {
        executeAdmin(() -> Result.success(categories.listAll()), callback);
    }

    public void saveCategory(long categoryId, String name, String description,
                             ResultCallback<Category, CatalogError> callback) {
        executeAdmin(() -> {
            String normalizedName = normalizeSpaces(name);
            String normalizedDescription = description == null ? "" : description.trim();
            if (normalizedName.isEmpty() || normalizedName.length() > MAX_CATEGORY_NAME_LENGTH
                    || normalizedDescription.length() > MAX_CATEGORY_DESCRIPTION_LENGTH) {
                return Result.failure(CatalogError.INVALID_CATEGORY);
            }
            Category duplicate = null;
            for (Category existing : categories.listAll()) {
                if (existing.name.equalsIgnoreCase(normalizedName)) {
                    duplicate = existing;
                    break;
                }
            }
            if (duplicate != null && duplicate.id != categoryId) {
                return Result.failure(CatalogError.DUPLICATE_CATEGORY);
            }
            if (categoryId != 0L && categories.findById(categoryId) == null) {
                return Result.failure(CatalogError.CATEGORY_NOT_FOUND);
            }
            Category category = new Category(
                    categoryId, normalizedName, emptyToNull(normalizedDescription));
            try {
                long savedId;
                if (categoryId == 0L) {
                    savedId = categories.insert(category);
                } else {
                    if (!categories.update(category)) {
                        return Result.failure(CatalogError.CATEGORY_NOT_FOUND);
                    }
                    savedId = categoryId;
                }
                return Result.success(categories.findById(savedId));
            } catch (SQLiteConstraintException duplicateConstraint) {
                return Result.failure(CatalogError.DUPLICATE_CATEGORY);
            }
        }, callback);
    }

    public void deleteCategory(long categoryId, ResultCallback<Void, CatalogError> callback) {
        executeAdmin(() -> {
            if (categories.findById(categoryId) == null) {
                return Result.failure(CatalogError.CATEGORY_NOT_FOUND);
            }
            if (categories.isReferenced(categoryId)) {
                return Result.failure(CatalogError.CATEGORY_IN_USE);
            }
            try {
                return categories.delete(categoryId)
                        ? Result.success(null)
                        : Result.failure(CatalogError.CATEGORY_NOT_FOUND);
            } catch (SQLiteConstraintException inUse) {
                return Result.failure(CatalogError.CATEGORY_IN_USE);
            }
        }, callback);
    }

    private <T> void executeAdmin(Callable<Result<T, CatalogError>> operation,
                                  ResultCallback<T, CatalogError> callback) {
        authorizationGuard.requireRole(AuthRepository.ROLE_ADMIN, authorization -> {
            if (!authorization.isSuccess()) {
                callback.onResult(Result.failure(CatalogError.UNAUTHORIZED));
                return;
            }
            executors.diskIo().execute(() -> {
                Result<T, CatalogError> result;
                try {
                    result = operation.call();
                } catch (Exception databaseFailure) {
                    result = Result.failure(CatalogError.DATABASE_ERROR);
                }
                Result<T, CatalogError> delivered = result;
                executors.mainThread().execute(() -> callback.onResult(delivered));
            });
        });
    }

    private static BookInput normalize(BookInput input) {
        if (input == null) return new BookInput(0, "", "", "", "", "", false,
                false, false, Collections.emptyList());
        BookInput normalized = new BookInput(
                input.id,
                normalizeSpaces(input.title),
                normalizeSpaces(input.author),
                input.description == null ? "" : input.description.trim(),
                input.coverUrl == null ? "" : input.coverUrl.trim(),
                input.languageCode == null
                        ? "" : input.languageCode.trim().toLowerCase(Locale.ROOT),
                input.published,
                input.hasEbook,
                input.hasPhysical,
                input.categoryIds == null
                        ? Collections.emptyList() : new ArrayList<>(input.categoryIds));
        if (!input.readerConfigurationProvided) return normalized;
        return new BookInput(normalized.id, normalized.title, normalized.author,
                normalized.description, normalized.coverUrl, normalized.languageCode,
                normalized.published, normalized.hasEbook, normalized.hasPhysical,
                normalized.categoryIds,
                input.readFormat == null ? "" : input.readFormat.trim().toUpperCase(Locale.ROOT),
                input.readUrl == null ? "" : input.readUrl.trim(),
                input.rightsApproved, input.readable);
    }

    private static CatalogError validateBook(BookInput input) {
        if (input.title.isEmpty() || input.title.length() > MAX_TITLE_LENGTH
                || input.author.isEmpty() || input.author.length() > MAX_AUTHOR_LENGTH
                || input.description.length() > MAX_DESCRIPTION_LENGTH
                || input.languageCode.length() > MAX_LANGUAGE_LENGTH
                || input.coverUrl.length() > MAX_URL_LENGTH
                || input.readUrl.length() > MAX_URL_LENGTH) {
            return CatalogError.INVALID_BOOK;
        }
        if (!input.coverUrl.isEmpty()) {
            Uri uri = Uri.parse(input.coverUrl);
            String scheme = uri.getScheme();
            if (scheme == null || !("https".equalsIgnoreCase(scheme)
                    || "http".equalsIgnoreCase(scheme)) || uri.getHost() == null) {
                return CatalogError.INVALID_COVER_URL;
            }
        }
        boolean hasReaderSource = !input.readFormat.isEmpty() || !input.readUrl.isEmpty();
        if (input.readerConfigurationProvided && hasReaderSource
                && (!ReaderEligibility.isSupportedFormat(input.readFormat)
                || !ReaderEligibility.isSafeHttpsUrl(input.readUrl))) {
            return CatalogError.INVALID_READER_SOURCE;
        }
        if (input.readerConfigurationProvided && input.readable
                && (!input.hasEbook || !input.rightsApproved || !hasReaderSource)) {
            return CatalogError.INVALID_READER_SOURCE;
        }
        return null;
    }

    private static String normalizeSpaces(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static String mimeTypeForFormat(String format) {
        if (ReaderEligibility.FORMAT_HTML.equals(format)) return "text/html";
        if (ReaderEligibility.FORMAT_TEXT.equals(format)) {
            return "text/plain; charset=utf-8";
        }
        return null;
    }

    public enum CatalogError {
        UNAUTHORIZED,
        INVALID_BOOK,
        INVALID_COVER_URL,
        INVALID_READER_SOURCE,
        DUPLICATE_BOOK,
        BOOK_NOT_FOUND,
        BOOK_IN_USE,
        INVALID_CATEGORY_SELECTION,
        INVALID_CATEGORY,
        DUPLICATE_CATEGORY,
        CATEGORY_NOT_FOUND,
        CATEGORY_IN_USE,
        DATABASE_ERROR
    }

    public static final class DashboardStats {
        public final int totalBooks;
        public final int publishedBooks;
        public final int draftBooks;
        public final int totalCategories;

        public DashboardStats(int totalBooks, int publishedBooks, int draftBooks,
                              int totalCategories) {
            this.totalBooks = totalBooks;
            this.publishedBooks = publishedBooks;
            this.draftBooks = draftBooks;
            this.totalCategories = totalCategories;
        }
    }

    public static final class BookEditorData {
        public final Book book;
        public final List<Category> categories;
        public final Set<Long> selectedCategoryIds;

        public BookEditorData(Book book, List<Category> categories,
                              List<Long> selectedCategoryIds) {
            this.book = book;
            this.categories = Collections.unmodifiableList(new ArrayList<>(categories));
            this.selectedCategoryIds = Collections.unmodifiableSet(
                    new LinkedHashSet<>(selectedCategoryIds));
        }
    }

    public static final class BookInput {
        public final long id;
        public final String title;
        public final String author;
        public final String description;
        public final String coverUrl;
        public final String languageCode;
        public final boolean published;
        public final boolean hasEbook;
        public final boolean hasPhysical;
        public final List<Long> categoryIds;
        public final String readFormat;
        public final String readUrl;
        public final boolean rightsApproved;
        public final boolean readable;
        public final boolean readerConfigurationProvided;

        public BookInput(long id, String title, String author, String description,
                         String coverUrl, String languageCode, boolean published,
                         boolean hasEbook, boolean hasPhysical,
                         List<Long> categoryIds) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.description = description;
            this.coverUrl = coverUrl;
            this.languageCode = languageCode;
            this.published = published;
            this.hasEbook = hasEbook;
            this.hasPhysical = hasPhysical;
            this.categoryIds = categoryIds;
            this.readFormat = "";
            this.readUrl = "";
            this.rightsApproved = false;
            this.readable = false;
            this.readerConfigurationProvided = false;
        }

        public BookInput(long id, String title, String author, String description,
                         String coverUrl, String languageCode, boolean published,
                         boolean hasEbook, boolean hasPhysical,
                         List<Long> categoryIds, String readFormat, String readUrl,
                         boolean rightsApproved, boolean readable) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.description = description;
            this.coverUrl = coverUrl;
            this.languageCode = languageCode;
            this.published = published;
            this.hasEbook = hasEbook;
            this.hasPhysical = hasPhysical;
            this.categoryIds = categoryIds;
            this.readFormat = readFormat;
            this.readUrl = readUrl;
            this.rightsApproved = rightsApproved;
            this.readable = readable;
            this.readerConfigurationProvided = true;
        }

        public BookInput(long id, String title, String author, String description,
                         String coverUrl, String languageCode, boolean published,
                         List<Long> categoryIds) {
            this(id, title, author, description, coverUrl, languageCode, published,
                    false, false, categoryIds);
        }
    }
}
