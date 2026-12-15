package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.Book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BookDao {
    private final DatabaseHelper databaseHelper;

    public BookDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public long insertDraft(Book book) {
        ContentValues values = valuesFor(book);
        values.put("is_published", 0);
        return databaseHelper.getWritableDatabase().insertOrThrow("books", null, values);
    }

    public long insertGutendexDraft(Book book) {
        ContentValues values = valuesFor(book);
        values.put("is_published", 0);
        return databaseHelper.getWritableDatabase().insertOrThrow("books", null, values);
    }

    public long saveWithCategories(Book book, List<Long> categoryIds) {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        // Bắt đầu transaction lưu sách và liên kết thể loại.
        db.beginTransaction();
        try {
            long bookId;
            if (book.id == 0L) {
                // Thêm sách mới khi chưa có mã sách.
                ContentValues values = valuesFor(book);
                values.put("is_published", book.published ? 1 : 0);
                bookId = db.insertOrThrow("books", null, values);
            } else {
                // Cập nhật sách hiện có theo mã sách.
                int updated = db.update(
                        "books", valuesFor(book), "id = ?",
                        new String[]{String.valueOf(book.id)});

                if (updated != 1) return -1L;
                bookId = book.id;
            }

            // Cập nhật các thể loại được chọn cho sách.
            replaceCategories(db, bookId, categoryIds);

            // Chỉ xác nhận khi tất cả thao tác đã thành công.
            db.setTransactionSuccessful();
            return bookId;
        } finally {
            // Hoàn tất transaction; tự rollback nếu chưa đánh dấu thành công.
            db.endTransaction();
        }
    }


    public boolean updateBook(Book book) {
        ContentValues values = valuesFor(book);
        return databaseHelper.getWritableDatabase().update(
                "books", values, "id = ?", new String[]{String.valueOf(book.id)}) == 1;
    }

    public boolean updateLegacyGutendexEpubSource(long bookId, long gutendexId,
                                                   String url, String mimeType,
                                                   long updatedAt) {
        ContentValues values = new ContentValues();
        values.put("has_ebook", 1);
        values.put("read_format", "EPUB");
        values.put("read_url", url);
        values.put("read_mime_type", mimeType);
        values.put("rights_status", "APPROVED");
        values.put("is_readable", 1);
        values.put("updated_at", updatedAt);
        return databaseHelper.getWritableDatabase().update(
                "books", values,
                "id = ? AND gutendex_id = ? AND UPPER(read_format) IN (?, ?)",
                new String[]{String.valueOf(bookId), String.valueOf(gutendexId),
                        "TXT", "HTML"}) == 1;
    }

    public boolean deleteBook(long id) {
        return databaseHelper.getWritableDatabase().delete(
                "books", "id = ?", new String[]{String.valueOf(id)}) == 1;
    }

    public Book findById(long id) {
        return findOne("id = ?", new String[]{String.valueOf(id)});
    }

    public Book findPublishedById(long id) {
        return findOne("id = ? AND is_published = 1", new String[]{String.valueOf(id)});
    }

    public Book findByGutendexId(long gutendexId) {
        return findOne("gutendex_id = ?", new String[]{String.valueOf(gutendexId)});
    }

    public Book findByOpenLibraryWorkId(String workId) {
        return findOne("open_library_work_id = ?", new String[]{workId});
    }

    public List<Book> listAdminBooks() {
        return query(null, null, "updated_at DESC");
    }

    public List<Book> listPublishedBooks() {
        //chỉ lấy sách đã xuất bản , sắp xếp theo lần cập nhật gần nhất
        return query("is_published = 1", null, "updated_at DESC");
    }

    public List<Book> listRecentlyUpdated(int limit) {
        return rawQuery("SELECT * FROM books WHERE is_published = 1 " +
                "ORDER BY updated_at DESC LIMIT ?",
                new String[]{String.valueOf(Math.max(1, limit))});
    }

    public List<Book> listExplore(int limit) {
        return rawQuery("SELECT * FROM books WHERE is_published = 1 " +
                "ORDER BY download_count DESC, title COLLATE NOCASE LIMIT ?",
                new String[]{String.valueOf(Math.max(1, limit))});
    }

    public boolean hasDuplicateManualBook(String title, String author, long excludedId) {
        String sql = "SELECT 1 FROM books WHERE gutendex_id IS NULL " +
                "AND open_library_work_id IS NULL " +
                "AND title = ? COLLATE NOCASE AND author = ? COLLATE NOCASE AND id <> ? LIMIT 1";
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                sql, new String[]{title, author, String.valueOf(excludedId)})) {
            return cursor.moveToFirst();
        }
    }

    public int countAll() {
        return count("SELECT COUNT(*) FROM books", null);
    }

    public int countPublished() {
        return count("SELECT COUNT(*) FROM books WHERE is_published = 1", null);
    }

    public int countDrafts() {
        return count("SELECT COUNT(*) FROM books WHERE is_published = 0", null);
    }

    public int countUserReferences(long bookId) {
        return count("SELECT (SELECT COUNT(*) FROM favorites WHERE book_id = ?) + " +
                        "(SELECT COUNT(*) FROM user_library WHERE book_id = ?)",
                new String[]{String.valueOf(bookId), String.valueOf(bookId)});
    }

    public List<Book> searchPublishedBooks(String query) {
        return searchPublishedBooks(query, null);
    }

    public List<Book> searchPublishedBooks(String query, Long categoryId) {
        // sử lý kí tự đặc biệt để tìm cho đúng nội dung 
        String escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        String pattern = "%" + escaped + "%";
        if (categoryId == null) {// tìm theo tên sách hoặc tác giả trg bộ sách đã xuất bản
            return rawQuery( 
                    "SELECT * FROM books WHERE is_published = 1 " +
                            "AND (title COLLATE NOCASE LIKE ? ESCAPE '\\' " +
                            "OR author COLLATE NOCASE LIKE ? ESCAPE '\\') " +
                            "ORDER BY updated_at DESC",
                    new String[]{pattern, pattern});
        }// kết hợp tìm từ khóa và điều kiện thể loại
        return rawQuery(
                "SELECT DISTINCT b.* FROM books b " +
                        "JOIN book_categories bc ON bc.book_id = b.id " +
                        "WHERE b.is_published = 1 AND bc.category_id = ? " +
                        "AND (b.title COLLATE NOCASE LIKE ? ESCAPE '\\' " +
                        "OR b.author COLLATE NOCASE LIKE ? ESCAPE '\\') " +
                        "ORDER BY b.updated_at DESC",
                new String[]{String.valueOf(categoryId), pattern, pattern});
    }

    public boolean setPublished(long id, boolean published, long updatedAt) {
        ContentValues values = new ContentValues();
        values.put("is_published", published ? 1 : 0);
        values.put("updated_at", updatedAt);
        return databaseHelper.getWritableDatabase().update(
                "books", values, "id = ?", new String[]{String.valueOf(id)}) == 1;
    }

    private Book findOne(String selection, String[] args) {
        List<Book> books = query(selection, args, null);
        return books.isEmpty() ? null : books.get(0);
    }

    private List<Book> query(String selection, String[] args, String orderBy) {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        List<Book> result = new ArrayList<>();
        try (Cursor cursor = db.query("books", null, selection, args,
                null, null, orderBy)) {
            while (cursor.moveToNext()) {
                result.add(DaoMappers.book(cursor));
            }
        }
        return result;
    }

    private List<Book> rawQuery(String sql, String[] args) {
        List<Book> result = new ArrayList<>();
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                result.add(DaoMappers.book(cursor));
            }
        }
        return result;
    }

    private int count(String sql, String[] args) {
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(sql, args)) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    private static void replaceCategories(SQLiteDatabase db, long bookId,
                                          List<Long> categoryIds) {
        db.delete("book_categories", "book_id = ?", new String[]{String.valueOf(bookId)});
        for (Long categoryId : categoryIds == null ? Collections.<Long>emptyList() : categoryIds) {
            ContentValues values = new ContentValues();
            values.put("book_id", bookId);
            values.put("category_id", categoryId);
            db.insertOrThrow("book_categories", null, values);
        }
    }

    private static ContentValues valuesFor(Book book) {
        ContentValues values = new ContentValues();
        if (book.gutendexId == null) values.putNull("gutendex_id");
        else values.put("gutendex_id", book.gutendexId);
        values.put("open_library_work_id", book.openLibraryWorkId);
        if (book.firstPublishYear == null) values.putNull("first_publish_year");
        else values.put("first_publish_year", book.firstPublishYear);
        values.put("has_ebook", book.hasEbook ? 1 : 0);
        values.put("has_physical", book.hasPhysical ? 1 : 0);
        values.put("title", book.title);
        values.put("author", book.author);
        values.put("description", book.description);
        values.put("cover_url", book.coverUrl);
        values.put("language_code", book.languageCode);
        values.put("download_count", book.downloadCount);
        values.put("read_format", book.readFormat);
        values.put("read_url", book.readUrl);
        values.put("read_mime_type", book.readMimeType);
        values.put("rights_status", book.rightsStatus);
        values.put("is_readable", book.readable ? 1 : 0);
        values.put("is_published", book.published ? 1 : 0);
        values.put("created_at", book.createdAt);
        values.put("updated_at", book.updatedAt);
        return values;
    }
}
