package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.librarymanagement.data.local.DatabaseHelper;

import java.util.List;
import java.util.ArrayList;

public final class BookCategoryDao {
    private final DatabaseHelper databaseHelper;

    public BookCategoryDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public void replaceCategories(long bookId, List<Long> categoryIds) {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("book_categories", "book_id = ?", new String[]{String.valueOf(bookId)});
            for (Long categoryId : categoryIds) {
                ContentValues values = new ContentValues();
                values.put("book_id", bookId);
                values.put("category_id", categoryId);
                db.insertOrThrow("book_categories", null, values);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Long> listCategoryIds(long bookId) {
        List<Long> result = new ArrayList<>();
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "book_categories", new String[]{"category_id"}, "book_id = ?",
                new String[]{String.valueOf(bookId)}, null, null, "category_id")) {
            while (cursor.moveToNext()) result.add(cursor.getLong(0));
        }
        return result;
    }
}
