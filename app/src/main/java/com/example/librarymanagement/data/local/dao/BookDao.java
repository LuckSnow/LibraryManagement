package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.Book;

import java.util.ArrayList;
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

    public boolean updateBook(Book book) {
        ContentValues values = valuesFor(book);
        return databaseHelper.getWritableDatabase().update(
                "books", values, "id = ?", new String[]{String.valueOf(book.id)}) == 1;
    }

    public boolean deleteBook(long id) {
        return databaseHelper.getWritableDatabase().delete(
                "books", "id = ?", new String[]{String.valueOf(id)}) == 1;
    }

    public Book findById(long id) {
        return findOne("id = ?", new String[]{String.valueOf(id)});
    }

    public Book findByGutendexId(long gutendexId) {
        return findOne("gutendex_id = ?", new String[]{String.valueOf(gutendexId)});
    }

    public List<Book> listAdminBooks() {
        return query(null, null, "updated_at DESC");
    }

    public List<Book> listPublishedBooks() {
        return query("is_published = 1", null, "updated_at DESC");
    }

    public List<Book> searchPublishedBooks(String query) {
        String escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        String pattern = "%" + escaped + "%";
        return rawQuery(
                "SELECT * FROM books WHERE is_published = 1 " +
                        "AND (title LIKE ? ESCAPE '\\' OR author LIKE ? ESCAPE '\\') " +
                        "ORDER BY updated_at DESC",
                new String[]{pattern, pattern});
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

    private static ContentValues valuesFor(Book book) {
        ContentValues values = new ContentValues();
        if (book.gutendexId == null) values.putNull("gutendex_id");
        else values.put("gutendex_id", book.gutendexId);
        values.put("title", book.title);
        values.put("author", book.author);
        values.put("description", book.description);
        values.put("cover_url", book.coverUrl);
        values.put("language_code", book.languageCode);
        values.put("download_count", book.downloadCount);
        values.put("read_format", book.readFormat);
        values.put("read_url", book.readUrl);
        values.put("rights_status", book.rightsStatus);
        values.put("is_readable", book.readable ? 1 : 0);
        values.put("is_published", book.published ? 1 : 0);
        values.put("created_at", book.createdAt);
        values.put("updated_at", book.updatedAt);
        return values;
    }
}
