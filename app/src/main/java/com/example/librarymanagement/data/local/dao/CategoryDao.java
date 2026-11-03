package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.Category;

import java.util.ArrayList;
import java.util.List;

public final class CategoryDao {
    private final DatabaseHelper databaseHelper;

    public CategoryDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public long insert(Category category) {
        ContentValues values = valuesFor(category);
        return databaseHelper.getWritableDatabase().insertOrThrow("categories", null, values);
    }

    public boolean update(Category category) {
        return databaseHelper.getWritableDatabase().update(
                "categories", valuesFor(category), "id = ?",
                new String[]{String.valueOf(category.id)}) == 1;
    }

    public boolean delete(long id) {
        return databaseHelper.getWritableDatabase().delete(
                "categories", "id = ?", new String[]{String.valueOf(id)}) == 1;
    }

    public Category findById(long id) {
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "categories", null, "id = ?", new String[]{String.valueOf(id)},
                null, null, null, "1")) {
            return cursor.moveToFirst() ? fromCursor(cursor) : null;
        }
    }

    public Category findByName(String name) {
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "categories", null, "name = ?", new String[]{name},
                null, null, null, "1")) {
            return cursor.moveToFirst() ? fromCursor(cursor) : null;
        }
    }

    public int countAll() {
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM categories", null)) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    public boolean isReferenced(long id) {
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM book_categories WHERE category_id = ? LIMIT 1",
                new String[]{String.valueOf(id)})) {
            return cursor.moveToFirst();
        }
    }

    public List<Category> listAll() {
        List<Category> result = new ArrayList<>();
        try (Cursor cursor = databaseHelper.getReadableDatabase().query(
                "categories", null, null, null, null, null, "name COLLATE NOCASE")) {
            while (cursor.moveToNext()) {
                result.add(fromCursor(cursor));
            }
        }
        return result;
    }

    private static ContentValues valuesFor(Category category) {
        ContentValues values = new ContentValues();
        values.put("name", category.name);
        values.put("description", category.description);
        return values;
    }

    private static Category fromCursor(Cursor cursor) {
        return new Category(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("name")),
                cursor.getString(cursor.getColumnIndexOrThrow("description")));
    }
}
