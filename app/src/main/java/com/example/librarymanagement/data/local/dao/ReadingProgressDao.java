package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.ReadingProgress;

import java.util.ArrayList;
import java.util.List;

public final class ReadingProgressDao {
    private final DatabaseHelper databaseHelper;

    public ReadingProgressDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public void upsert(ReadingProgress progress) {
        upsertInTransaction(progress, null);
    }

    public void upsertAndSetLibraryStatus(ReadingProgress progress, String status) {
        upsertInTransaction(progress, status);
    }

    private void upsertInTransaction(ReadingProgress progress, String libraryStatus) {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        String[] ids = ids(progress.userId, progress.bookId);
        db.beginTransaction();
        try {
            String eligibilitySql = "SELECT 1 FROM user_library l " +
                    "JOIN books b ON b.id = l.book_id " +
                    "WHERE l.user_id = ? AND l.book_id = ? AND b.is_published = 1";
            boolean eligible;
            try (Cursor cursor = db.rawQuery(eligibilitySql, ids)) {
                eligible = cursor.moveToFirst();
            }
            if (!eligible) {
                throw new SQLiteConstraintException(
                        "Reading progress requires library membership and a published book");
            }
            ContentValues values = new ContentValues();
            values.put("user_id", progress.userId);
            values.put("book_id", progress.bookId);
            values.put("locator", progress.locator);
            values.put("progress_percent", progress.progressPercent);
            values.put("updated_at", progress.updatedAt);
            int updated = db.update("reading_progress", values,
                    "user_id = ? AND book_id = ?", ids);
            if (updated == 0) {
                db.insertOrThrow("reading_progress", null, values);
            }
            if (libraryStatus != null) {
                ContentValues libraryValues = new ContentValues();
                libraryValues.put("reading_status", libraryStatus);
                libraryValues.put("updated_at", progress.updatedAt);
                int libraryUpdated = db.update("user_library", libraryValues,
                        "user_id = ? AND book_id = ?", ids);
                if (libraryUpdated != 1) {
                    throw new SQLiteConstraintException(
                            "Reading progress requires library membership");
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public ReadingProgress get(long userId, long bookId) {
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "reading_progress", null, "user_id = ? AND book_id = ?",
                ids(userId, bookId), null, null, null, "1")) {
            return cursor.moveToFirst() ? map(cursor) : null;
        }
    }

    public List<Book> listContinueReading(long userId) {
        List<Book> result = new ArrayList<>();
        String sql = "SELECT b.* FROM books b " +
                "JOIN user_library l ON l.book_id = b.id " +
                "JOIN reading_progress p ON p.user_id = l.user_id AND p.book_id = l.book_id " +
                "WHERE l.user_id = ? AND b.is_published = 1 " +
                "AND p.progress_percent > 0 AND p.progress_percent < 100 " +
                "AND l.reading_status <> 'FINISHED' " +
                "ORDER BY p.updated_at DESC";
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            while (cursor.moveToNext()) result.add(DaoMappers.book(cursor));
        }
        return result;
    }

    private static ReadingProgress map(Cursor cursor) {
        return new ReadingProgress(
                cursor.getLong(cursor.getColumnIndexOrThrow("user_id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("book_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("locator")),
                cursor.getDouble(cursor.getColumnIndexOrThrow("progress_percent")),
                cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")));
    }

    private static String[] ids(long userId, long bookId) {
        return new String[]{String.valueOf(userId), String.valueOf(bookId)};
    }
}
