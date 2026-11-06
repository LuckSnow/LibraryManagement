package com.example.librarymanagement.data.local.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.model.User;

public final class UserDao {
    private final DatabaseHelper databaseHelper;

    public UserDao(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public long insertUser(User user) {
        return insertUser(databaseHelper.getWritableDatabase(), user);
    }

    public long seedDefaultAdmin(User user) {
        if (!"ADMIN".equals(user.role)) {
            throw new IllegalArgumentException("Seed account must have the ADMIN role");
        }
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            User accountAtSeedEmail = findByEmail(db, user.email);
            if (accountAtSeedEmail != null) {
                db.setTransactionSuccessful();
                return "ADMIN".equals(accountAtSeedEmail.role) ? accountAtSeedEmail.id : -1L;
            }
            User existingAdmin = findFirstByRole(db, "ADMIN");
            if (existingAdmin != null) {
                ContentValues values = new ContentValues();
                values.put("email", user.email);
                values.put("full_name", user.fullName);
                values.put("password_hash", user.passwordHash);
                values.put("password_salt", user.passwordSalt);
                values.put("password_iterations", user.passwordIterations);
                values.put("must_change_password", 0);
                int updated = db.update("users", values, "id = ?",
                        new String[]{String.valueOf(existingAdmin.id)});
                if (updated != 1) {
                    throw new IllegalStateException("Unable to migrate the existing Admin account");
                }
                db.setTransactionSuccessful();
                return existingAdmin.id;
            }
            long id = insertUser(db, user);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public boolean hasAdmin() {
        return countByRole(databaseHelper.getReadableDatabase(), "ADMIN") > 0;
    }

    public User findAdmin() {
        return findFirstByRole(databaseHelper.getReadableDatabase(), "ADMIN");
    }

    private static long insertUser(SQLiteDatabase db, User user) {
        ContentValues values = new ContentValues();
        values.put("email", user.email);
        values.put("full_name", user.fullName);
        values.put("password_hash", user.passwordHash);
        values.put("password_salt", user.passwordSalt);
        values.put("password_iterations", user.passwordIterations);
        values.put("role", user.role);
        values.put("must_change_password", user.mustChangePassword ? 1 : 0);
        values.put("created_at", user.createdAt);
        return db.insertOrThrow("users", null, values);
    }

    public User findByEmail(String email) {
        return findOne("email = ?", new String[]{email});
    }

    public User findById(long id) {
        return findOne("id = ?", new String[]{String.valueOf(id)});
    }

    public boolean updatePassword(long userId, String hash, String salt, int iterations,
                                  boolean mustChangePassword) {
        ContentValues values = new ContentValues();
        values.put("password_hash", hash);
        values.put("password_salt", salt);
        values.put("password_iterations", iterations);
        values.put("must_change_password", mustChangePassword ? 1 : 0);
        return databaseHelper.getWritableDatabase().update(
                "users", values, "id = ?", new String[]{String.valueOf(userId)}) == 1;
    }

    public boolean updateProfile(long userId, String fullName, String avatarUri) {
        ContentValues values = new ContentValues();
        values.put("full_name", fullName);
        if (avatarUri == null || avatarUri.trim().isEmpty()) values.putNull("avatar_uri");
        else values.put("avatar_uri", avatarUri);
        return databaseHelper.getWritableDatabase().update(
                "users", values, "id = ?", new String[]{String.valueOf(userId)}) == 1;
    }

    private User findOne(String selection, String[] args) {
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.query("users", null, selection, args,
                null, null, null, "1")) {
            return cursor.moveToFirst() ? DaoMappers.user(cursor) : null;
        }
    }

    private static int countByRole(SQLiteDatabase db, String role) {
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM users WHERE role = ?", new String[]{role})) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    private static User findFirstByRole(SQLiteDatabase db, String role) {
        try (Cursor cursor = db.query("users", null, "role = ?", new String[]{role},
                null, null, "id ASC", "1")) {
            return cursor.moveToFirst() ? DaoMappers.user(cursor) : null;
        }
    }

    private static User findByEmail(SQLiteDatabase db, String email) {
        try (Cursor cursor = db.query("users", null, "email = ?", new String[]{email},
                null, null, null, "1")) {
            return cursor.moveToFirst() ? DaoMappers.user(cursor) : null;
        }
    }
}
