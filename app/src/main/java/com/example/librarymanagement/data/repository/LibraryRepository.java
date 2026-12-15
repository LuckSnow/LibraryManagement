package com.example.librarymanagement.data.repository;

import android.database.sqlite.SQLiteConstraintException;

import com.example.librarymanagement.data.local.dao.BookCategoryDao;
import com.example.librarymanagement.data.local.dao.BookDao;
import com.example.librarymanagement.data.local.dao.CategoryDao;
import com.example.librarymanagement.data.local.dao.FavoriteDao;
import com.example.librarymanagement.data.local.dao.ReadingProgressDao;
import com.example.librarymanagement.data.local.dao.SearchHistoryDao;
import com.example.librarymanagement.data.local.dao.UserLibraryDao;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.data.local.model.LibraryBook;
import com.example.librarymanagement.data.local.model.ReadingProgress;
import com.example.librarymanagement.data.local.model.SearchHistory;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.domain.ReaderEligibility;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class LibraryRepository {
    public static final String STATUS_WANT_TO_READ = "WANT_TO_READ";
    public static final String STATUS_READING = "READING";
    public static final String STATUS_FINISHED = "FINISHED";
    private final BookDao books;
    private final CategoryDao categories;
    private final BookCategoryDao bookCategories;
    private final FavoriteDao favorites;
    private final UserLibraryDao library;
    private final ReadingProgressDao progress;
    private final SearchHistoryDao searchHistory;
    private final AuthorizationGuard authorizationGuard;
    private final AppExecutors executors;

    public LibraryRepository(BookDao books, CategoryDao categories,
                             BookCategoryDao bookCategories, FavoriteDao favorites,
                             UserLibraryDao library, ReadingProgressDao progress,
                             SearchHistoryDao searchHistory,
                             AuthorizationGuard authorizationGuard,
                             AppExecutors executors) {
        this.books = books;
        this.categories = categories;
        this.bookCategories = bookCategories;
        this.favorites = favorites;
        this.library = library;
        this.progress = progress;
        this.searchHistory = searchHistory;
        this.authorizationGuard = authorizationGuard;
        this.executors = executors;
    }

    public void getHome(ResultCallback<HomeData, LibraryError> callback) {
        executeUser(user -> {
            List<LibraryBook> entries = library.listEntriesForUser(user.id);
            return Result.success(new HomeData(
                    user, categories.listAll(), books.listRecentlyUpdated(8),
                    books.listExplore(10), favorites.listBookIdsForUser(user.id),
                    continueReading(entries)));
        }, callback);
    }

    public void discover(String query, Long categoryId,
                         ResultCallback<BookListData, LibraryError> callback) {
        String normalized = normalizeQuery(query);
        executeUser(user -> Result.success(new BookListData(
                books.searchPublishedBooks(normalized, categoryId),
                favorites.listBookIdsForUser(user.id), categories.listAll())), callback);
    }

    public void searchPublished(String query,
                                ResultCallback<BookListData, LibraryError> callback) {
        String normalized = normalizeQuery(query);
        executeUser(user -> Result.success(new BookListData(
                books.searchPublishedBooks(normalized),
                favorites.listBookIdsForUser(user.id), Collections.emptyList())), callback);
    }

    public void listSearchHistory(
            ResultCallback<List<SearchHistory>, LibraryError> callback) {
        executeUser(user -> Result.success(searchHistory.listForUser(user.id)), callback);
    }

    public void saveSearchHistory(String query,
                                  ResultCallback<Boolean, LibraryError> callback) {
        String normalized = normalizeQuery(query);
        executeUser(user -> {
            if (normalized.isEmpty()) return Result.success(false);
            searchHistory.save(user.id, normalized, System.currentTimeMillis());
            return Result.success(true);
        }, callback);
    }

    public void deleteSearchHistory(String query,
                                    ResultCallback<Boolean, LibraryError> callback) {
        String normalized = normalizeQuery(query);
        executeUser(user -> {
            if (!normalized.isEmpty()) searchHistory.delete(user.id, normalized);
            return Result.success(true);
        }, callback);
    }

    public void clearSearchHistory(ResultCallback<Boolean, LibraryError> callback) {
        executeUser(user -> {
            searchHistory.clear(user.id);
            return Result.success(true);
        }, callback);
    }

    public void listFavorites(ResultCallback<BookListData, LibraryError> callback) {
        executeUser(user -> {
            List<Book> favoriteBooks = favorites.listForUser(user.id);
            Set<Long> ids = new LinkedHashSet<>();
            for (Book book : favoriteBooks) ids.add(book.id);
            return Result.success(new BookListData(
                    favoriteBooks, ids, Collections.emptyList()));
        }, callback);
    }

    public void getBookDetails(long bookId,
                              ResultCallback<BookDetailsData, LibraryError> callback) {
        executeUser(user -> {
            // Chỉ cho phép xem chi tiết sách đã xuất bản.
            Book book = books.findPublishedById(bookId);
            if (book == null) {
                return Result.failure(LibraryError.BOOK_NOT_FOUND);
            }

            // Lấy thông tin thư viện riêng của người dùng hiện tại.
            LibraryBook entry = library.findEntry(user.id, bookId);

            // Trả về thông tin sách và các trạng thái cá nhân hóa.
            return Result.success(new BookDetailsData(
                    book,
                    bookCategories.listCategories(bookId),
                    favorites.exists(user.id, bookId),
                    entry != null,
                    entry == null ? null : entry.readingStatus,
                    entry == null ? null : entry.progress,
                    ReaderEligibility.check(book)));
        }, callback);
    }


    public void toggleFavorite(long bookId,
                               ResultCallback<Boolean, LibraryError> callback) {
        executeUser(user -> {
            // Chỉ cho phép thao tác với sách đã xuất bản.
            if (books.findPublishedById(bookId) == null) {
                return Result.failure(LibraryError.BOOK_NOT_FOUND);
            }

            // Nếu đã yêu thích, xóa liên kết của người dùng với sách.
            if (favorites.exists(user.id, bookId)) {
                favorites.remove(user.id, bookId);
                return Result.success(false);
            }

            try {
                // Thêm liên kết yêu thích cho tài khoản hiện tại.
                favorites.add(user.id, bookId, System.currentTimeMillis());
            } catch (SQLiteConstraintException duplicate) {
                // Chấp nhận nếu liên kết đã tồn tại; báo lỗi nếu nguyên nhân khác.
                if (!favorites.exists(user.id, bookId)) throw duplicate;
            }

            // Trả về trạng thái đã yêu thích.
            return Result.success(true);
        }, callback);
    }


    public void toggleLibrary(long bookId,
                              ResultCallback<Boolean, LibraryError> callback) {
        executeUser(user -> {
            // Chỉ thao tác với sách đã xuất bản.
            if (books.findPublishedById(bookId) == null) {
                return Result.failure(LibraryError.BOOK_NOT_FOUND);
            }

            // Nếu sách đã có trong thư viện, gỡ khỏi tài khoản hiện tại.
            if (library.exists(user.id, bookId)) {
                library.remove(user.id, bookId);
                return Result.success(false);
            }

            try {
                // Thêm sách với trạng thái mặc định là Muốn đọc.
                library.add(user.id, bookId, STATUS_WANT_TO_READ,
                        System.currentTimeMillis());
            } catch (SQLiteConstraintException duplicate) {
                // Chấp nhận nếu liên kết đã tồn tại; báo lỗi nếu nguyên nhân khác.
                if (!library.exists(user.id, bookId)) throw duplicate;
            }

            return Result.success(true);
        }, callback);
    }


    public void listLibrary(ResultCallback<LibraryData, LibraryError> callback) {
        executeUser(user -> {
            List<LibraryBook> entries = library.listEntriesForUser(user.id);
            return Result.success(new LibraryData(entries, continueReading(entries)));
        }, callback);
    }

    public void setReadingStatus(long bookId, String status,
                                 ResultCallback<String, LibraryError> callback) {
        executeUser(user -> {
            if (!isValidStatus(status)) return Result.failure(LibraryError.INVALID_STATUS);
            if (library.findEntry(user.id, bookId) == null) {
                return Result.failure(LibraryError.BOOK_NOT_IN_LIBRARY);
            }
            return library.setStatus(user.id, bookId, status, System.currentTimeMillis())
                    ? Result.success(status)
                    : Result.failure(LibraryError.BOOK_NOT_IN_LIBRARY);
        }, callback);
    }

    public void getReaderSession(long bookId,
                                 ResultCallback<ReaderSessionData, LibraryError> callback) {
        executeUser(user -> {
            LibraryBook entry = library.findEntry(user.id, bookId);
            if (entry == null) return Result.failure(LibraryError.BOOK_NOT_IN_LIBRARY);
            ReaderEligibility.DenialReason denial = ReaderEligibility.check(entry.book);
            if (denial != null) return Result.failure(LibraryError.READER_NOT_AVAILABLE);
            return Result.success(new ReaderSessionData(entry.book, entry.progress));
        }, callback);
    }

    public void saveReadingProgress(long bookId, String locator, double percent,
                                    ResultCallback<ReadingProgress, LibraryError> callback) {
        executeUser(user -> {
            if (!isValidLocator(locator)
                    || !Double.isFinite(percent) || percent < 0 || percent > 100) {
                return Result.failure(LibraryError.INVALID_PROGRESS);
            }
            LibraryBook entry = library.findEntry(user.id, bookId);
            if (entry == null) return Result.failure(LibraryError.BOOK_NOT_IN_LIBRARY);
            if (!ReaderEligibility.isEligible(entry.book)) {
                return Result.failure(LibraryError.READER_NOT_AVAILABLE);
            }
            long now = System.currentTimeMillis();
            ReadingProgress value = new ReadingProgress(
                    user.id, bookId, locator, percent, now);
            progress.upsertAndSetLibraryStatus(value,
                    percent >= 99.5 ? STATUS_FINISHED : STATUS_READING);
            return Result.success(value);
        }, callback);
    }

    private static boolean isValidLocator(String locator) {
        if (locator == null) return false;
        if (locator.matches("char:[0-9]+")) return true;
        if (!locator.matches("epub:[0-9]+:[0-9]+(?:\\.[0-9]+)?")) return false;
        try {
            double ratio = Double.parseDouble(locator.substring(locator.lastIndexOf(':') + 1));
            return Double.isFinite(ratio) && ratio >= 0d && ratio <= 1d;
        } catch (NumberFormatException invalid) {
            return false;
        }
    }

    private <T> void executeUser(UserOperation<T> operation,
                                 ResultCallback<T, LibraryError> callback) {
        authorizationGuard.requireRole(AuthRepository.ROLE_USER, authorization -> {
            if (!authorization.isSuccess()) {
                callback.onResult(Result.failure(LibraryError.UNAUTHORIZED));
                return;
            }
            executors.diskIo().execute(() -> {
                Result<T, LibraryError> result;
                try {
                    result = operation.run(authorization.value);
                } catch (RuntimeException databaseFailure) {
                    result = Result.failure(LibraryError.DATABASE_ERROR);
                }
                Result<T, LibraryError> delivered = result;
                executors.mainThread().execute(() -> callback.onResult(delivered));
            });
        });
    }

    private static String normalizeQuery(String query) {
        return query == null ? "" : query.trim().replaceAll("\\s+", " ");
    }

    private static List<LibraryBook> continueReading(List<LibraryBook> entries) {
        List<LibraryBook> result = new ArrayList<>();
        for (LibraryBook entry : entries) {
            if (entry.progress != null && entry.progress.progressPercent > 0
                    && entry.progress.progressPercent < 100
                    && !STATUS_FINISHED.equals(entry.readingStatus)
                    && ReaderEligibility.isEligible(entry.book)) {
                result.add(entry);
            }
        }
        return result;
    }

    private static boolean isValidStatus(String status) {
        return STATUS_WANT_TO_READ.equals(status) || STATUS_READING.equals(status)
                || STATUS_FINISHED.equals(status);
    }

    private interface UserOperation<T> {
        Result<T, LibraryError> run(User user);
    }

    public enum LibraryError {
        UNAUTHORIZED,
        BOOK_NOT_FOUND,
        BOOK_NOT_IN_LIBRARY,
        READER_NOT_AVAILABLE,
        INVALID_STATUS,
        INVALID_PROGRESS,
        DATABASE_ERROR
    }

    public static final class HomeData {
        public final User user;
        public final List<Category> categories;
        public final List<Book> recentBooks;
        public final List<Book> exploreBooks;
        public final Set<Long> favoriteIds;
        public final List<LibraryBook> continueReading;

        HomeData(User user, List<Category> categories, List<Book> recentBooks,
                 List<Book> exploreBooks, Set<Long> favoriteIds,
                 List<LibraryBook> continueReading) {
            this.user = user;
            this.categories = immutableList(categories);
            this.recentBooks = immutableList(recentBooks);
            this.exploreBooks = immutableList(exploreBooks);
            this.favoriteIds = immutableSet(favoriteIds);
            this.continueReading = immutableList(continueReading);
        }
    }

    public static final class BookListData {
        public final List<Book> books;
        public final Set<Long> favoriteIds;
        public final List<Category> categories;

        BookListData(List<Book> books, Set<Long> favoriteIds, List<Category> categories) {
            this.books = immutableList(books);
            this.favoriteIds = immutableSet(favoriteIds);
            this.categories = immutableList(categories);
        }
    }

    public static final class BookDetailsData {
        public final Book book;
        public final List<Category> categories;
        public final boolean favorite;
        public final boolean inLibrary;
        public final String readingStatus;
        public final ReadingProgress progress;
        public final ReaderEligibility.DenialReason readerDenialReason;

        BookDetailsData(Book book, List<Category> categories, boolean favorite,
                        boolean inLibrary, String readingStatus, ReadingProgress progress,
                        ReaderEligibility.DenialReason readerDenialReason) {
            this.book = book;
            this.categories = immutableList(categories);
            this.favorite = favorite;
            this.inLibrary = inLibrary;
            this.readingStatus = readingStatus;
            this.progress = progress;
            this.readerDenialReason = readerDenialReason;
        }
    }

    public static final class LibraryData {
        public final List<LibraryBook> entries;
        public final List<LibraryBook> continueReading;

        LibraryData(List<LibraryBook> entries, List<LibraryBook> continueReading) {
            this.entries = immutableList(entries);
            this.continueReading = immutableList(continueReading);
        }
    }

    public static final class ReaderSessionData {
        public final Book book;
        public final ReadingProgress progress;

        ReaderSessionData(Book book, ReadingProgress progress) {
            this.book = book;
            this.progress = progress;
        }
    }

    private static <T> List<T> immutableList(List<T> values) {
        return Collections.unmodifiableList(new ArrayList<>(values));
    }

    private static Set<Long> immutableSet(Set<Long> values) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(values));
    }
}
