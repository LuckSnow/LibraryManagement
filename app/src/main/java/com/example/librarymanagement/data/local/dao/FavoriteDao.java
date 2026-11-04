package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.Book;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class FavoriteDao {
    private final DatabaseHelper databaseHelper;

    public FavoriteDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public void add(long userId, long bookId, long createdAt) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("book_id", bookId);
        values.put("created_at", createdAt);
        databaseHelper.getWritableDatabase().insertOrThrow("favorites", null, values);
    }

    public boolean remove(long userId, long bookId) {
        return databaseHelper.getWritableDatabase().delete(
                "favorites", "user_id = ? AND book_id = ?",
                ids(userId, bookId)) == 1;
    }

    public boolean exists(long userId, long bookId) {
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "favorites", new String[]{"1"}, "user_id = ? AND book_id = ?",
                ids(userId, bookId), null, null, null, "1")) {
            return cursor.moveToFirst();
        }
    }

    public List<Book> listForUser(long userId) {
        List<Book> result = new ArrayList<>();
        String sql = "SELECT b.* FROM books b JOIN favorites f ON f.book_id = b.id " +
                "WHERE f.user_id = ? AND b.is_published = 1 ORDER BY f.created_at DESC";
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            while (cursor.moveToNext()) result.add(DaoMappers.book(cursor));
        }
        return result;
    }

    public Set<Long> listBookIdsForUser(long userId) {
        Set<Long> result = new LinkedHashSet<>();
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "favorites", new String[]{"book_id"}, "user_id = ?",
                new String[]{String.valueOf(userId)}, null, null, null)) {
            while (cursor.moveToNext()) result.add(cursor.getLong(0));
        }
        return result;
    }

    private static String[] ids(long userId, long bookId) {
        return new String[]{String.valueOf(userId), String.valueOf(bookId)};
    }
}
