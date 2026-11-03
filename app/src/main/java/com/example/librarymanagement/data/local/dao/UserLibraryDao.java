package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.Book;

import java.util.ArrayList;
import java.util.List;

public final class UserLibraryDao {
    private final DatabaseHelper databaseHelper;

    public UserLibraryDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public void add(long userId, long bookId, String status, long timestamp) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("book_id", bookId);
        values.put("reading_status", status);
        values.put("added_at", timestamp);
        values.put("updated_at", timestamp);
        databaseHelper.getWritableDatabase().insertOrThrow("user_library", null, values);
    }

    public boolean remove(long userId, long bookId) {
        return databaseHelper.getWritableDatabase().delete(
                "user_library", "user_id = ? AND book_id = ?", ids(userId, bookId)) == 1;
    }

    public boolean setStatus(long userId, long bookId, String status, long updatedAt) {
        ContentValues values = new ContentValues();
        values.put("reading_status", status);
        values.put("updated_at", updatedAt);
        return databaseHelper.getWritableDatabase().update(
                "user_library", values, "user_id = ? AND book_id = ?",
                ids(userId, bookId)) == 1;
    }

    public boolean exists(long userId, long bookId) {
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "user_library", new String[]{"1"}, "user_id = ? AND book_id = ?",
                ids(userId, bookId), null, null, null, "1")) {
            return cursor.moveToFirst();
        }
    }

    public List<Book> listForUser(long userId) {
        List<Book> result = new ArrayList<>();
        String sql = "SELECT b.* FROM books b JOIN user_library l ON l.book_id = b.id " +
                "WHERE l.user_id = ? AND b.is_published = 1 ORDER BY l.updated_at DESC";
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            while (cursor.moveToNext()) result.add(DaoMappers.book(cursor));
        }
        return result;
    }

    private static String[] ids(long userId, long bookId) {
        return new String[]{String.valueOf(userId), String.valueOf(bookId)};
    }
}
