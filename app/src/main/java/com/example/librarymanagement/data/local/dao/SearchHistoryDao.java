package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.SearchHistory;

import java.util.ArrayList;
import java.util.List;

public final class SearchHistoryDao {
    private static final int MAX_HISTORY_PER_USER = 20;
    private final DatabaseHelper databaseHelper;

    public SearchHistoryDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public List<SearchHistory> listForUser(long userId) {
        List<SearchHistory> result = new ArrayList<>();
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "search_history", null, "user_id = ?",
                new String[]{String.valueOf(userId)}, null, null,
                "searched_at DESC", String.valueOf(MAX_HISTORY_PER_USER))) {
            while (cursor.moveToNext()) {
                result.add(new SearchHistory(
                        cursor.getLong(cursor.getColumnIndexOrThrow("user_id")),
                        cursor.getString(cursor.getColumnIndexOrThrow("keyword")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("searched_at"))));
            }
        }
        return result;
    }

    public void save(long userId, String keyword, long searchedAt) {
        SQLiteDatabase database = databaseHelper.getWritableDatabase();
        database.beginTransaction();
        try {
            database.delete("search_history", "user_id = ? AND keyword = ? COLLATE NOCASE",
                    new String[]{String.valueOf(userId), keyword});
            ContentValues values = new ContentValues();
            values.put("user_id", userId);
            values.put("keyword", keyword);
            values.put("searched_at", searchedAt);
            database.insertOrThrow("search_history", null, values);
            database.execSQL(
                    "DELETE FROM search_history WHERE user_id = ? AND keyword NOT IN " +
                            "(SELECT keyword FROM search_history WHERE user_id = ? " +
                            "ORDER BY searched_at DESC LIMIT ?)",
                    new Object[]{userId, userId, MAX_HISTORY_PER_USER});
            database.setTransactionSuccessful();
        } finally {
            database.endTransaction();
        }
    }

    public void delete(long userId, String keyword) {
        databaseHelper.getWritableDatabase().delete(
                "search_history", "user_id = ? AND keyword = ? COLLATE NOCASE",
                new String[]{String.valueOf(userId), keyword});
    }

    public void clear(long userId) {
        databaseHelper.getWritableDatabase().delete(
                "search_history", "user_id = ?", new String[]{String.valueOf(userId)});
    }
}
