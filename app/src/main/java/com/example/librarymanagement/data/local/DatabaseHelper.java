package com.example.librarymanagement.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;

public final class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "booknest.db";
    public static final int DATABASE_VERSION = 6;

    private static final String[] CURRENT_SCHEMA = {
            "CREATE TABLE users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "email TEXT NOT NULL UNIQUE COLLATE NOCASE," +
                    "full_name TEXT NOT NULL," +
                    "password_hash TEXT NOT NULL," +
                    "password_salt TEXT NOT NULL," +
                    "password_iterations INTEGER NOT NULL," +
                    "role TEXT NOT NULL CHECK(role IN ('ADMIN','USER'))," +
                    "must_change_password INTEGER NOT NULL DEFAULT 0 " +
                    "CHECK(must_change_password IN (0,1))," +
                    "avatar_uri TEXT," +
                    "created_at INTEGER NOT NULL)",
            "CREATE TABLE categories (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL UNIQUE COLLATE NOCASE," +
                    "description TEXT)",
            "CREATE TABLE books (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "gutendex_id INTEGER UNIQUE," +
                    "open_library_work_id TEXT," +
                    "first_publish_year INTEGER," +
                    "has_ebook INTEGER NOT NULL DEFAULT 0 CHECK(has_ebook IN (0,1))," +
                    "has_physical INTEGER NOT NULL DEFAULT 0 CHECK(has_physical IN (0,1))," +
                    "title TEXT NOT NULL," +
                    "author TEXT NOT NULL DEFAULT 'Unknown'," +
                    "description TEXT," +
                    "cover_url TEXT," +
                    "language_code TEXT," +
                    "download_count INTEGER NOT NULL DEFAULT 0," +
                    "read_format TEXT," +
                    "read_url TEXT," +
                    "read_mime_type TEXT," +
                    "rights_status TEXT NOT NULL DEFAULT 'UNVERIFIED' " +
                    "CHECK(rights_status IN ('UNVERIFIED','APPROVED','REJECTED'))," +
                    "is_readable INTEGER NOT NULL DEFAULT 0 CHECK(is_readable IN (0,1))," +
                    "is_published INTEGER NOT NULL DEFAULT 0 CHECK(is_published IN (0,1))," +
                    "created_at INTEGER NOT NULL," +
                    "updated_at INTEGER NOT NULL)",
            "CREATE TABLE book_categories (" +
                    "book_id INTEGER NOT NULL," +
                    "category_id INTEGER NOT NULL," +
                    "PRIMARY KEY(book_id, category_id)," +
                    "FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE," +
                    "FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE RESTRICT)",
            "CREATE TABLE favorites (" +
                    "user_id INTEGER NOT NULL," +
                    "book_id INTEGER NOT NULL," +
                    "created_at INTEGER NOT NULL," +
                    "PRIMARY KEY(user_id, book_id)," +
                    "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE," +
                    "FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE)",
            "CREATE TABLE user_library (" +
                    "user_id INTEGER NOT NULL," +
                    "book_id INTEGER NOT NULL," +
                    "reading_status TEXT NOT NULL DEFAULT 'WANT_TO_READ' " +
                    "CHECK(reading_status IN ('WANT_TO_READ','READING','FINISHED'))," +
                    "added_at INTEGER NOT NULL," +
                    "updated_at INTEGER NOT NULL," +
                    "PRIMARY KEY(user_id, book_id)," +
                    "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE," +
                    "FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE)",
            "CREATE TABLE reading_progress (" +
                    "user_id INTEGER NOT NULL," +
                    "book_id INTEGER NOT NULL," +
                    "locator TEXT NOT NULL DEFAULT '0'," +
                    "progress_percent REAL NOT NULL DEFAULT 0 " +
                    "CHECK(progress_percent >= 0 AND progress_percent <= 100)," +
                    "updated_at INTEGER NOT NULL," +
                    "PRIMARY KEY(user_id, book_id)," +
                    "FOREIGN KEY(user_id, book_id) " +
                    "REFERENCES user_library(user_id, book_id) ON DELETE CASCADE)",
            "CREATE TABLE search_history (" +
                    "user_id INTEGER NOT NULL," +
                    "keyword TEXT NOT NULL COLLATE NOCASE," +
                    "searched_at INTEGER NOT NULL," +
                    "PRIMARY KEY(user_id, keyword)," +
                    "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)",
            "CREATE INDEX idx_books_published ON books(is_published, updated_at)",
            "CREATE INDEX idx_books_title ON books(title)",
            "CREATE INDEX idx_books_author ON books(author)",
            "CREATE UNIQUE INDEX idx_books_open_library_work_id " +
                    "ON books(open_library_work_id)",
            "CREATE INDEX idx_book_categories_category ON book_categories(category_id)",
            "CREATE INDEX idx_favorites_book ON favorites(book_id)",
            "CREATE INDEX idx_library_book ON user_library(book_id)",
            "CREATE INDEX idx_search_history_user_time " +
                    "ON search_history(user_id, searched_at DESC)"
    };

    public DatabaseHelper(Context context) {
        this(context, DATABASE_NAME);
    }

    public DatabaseHelper(Context context, String databaseName) {
        super(context.getApplicationContext(), databaseName, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        for (String statement : CURRENT_SCHEMA) {
            db.execSQL(statement);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        int migratedVersion = oldVersion;
        if (migratedVersion < 2) {
            db.execSQL("ALTER TABLE books ADD COLUMN open_library_work_id TEXT");
            db.execSQL("ALTER TABLE books ADD COLUMN first_publish_year INTEGER");
            db.execSQL("CREATE UNIQUE INDEX idx_books_open_library_work_id " +
                    "ON books(open_library_work_id)");
            migratedVersion = 2;
        }
        if (migratedVersion < 3) {
            db.execSQL("ALTER TABLE books ADD COLUMN has_ebook INTEGER NOT NULL " +
                    "DEFAULT 0 CHECK(has_ebook IN (0,1))");
            db.execSQL("ALTER TABLE books ADD COLUMN has_physical INTEGER NOT NULL " +
                    "DEFAULT 0 CHECK(has_physical IN (0,1))");
            migratedVersion = 3;
        }
        if (migratedVersion < 4) {
            db.execSQL("ALTER TABLE books ADD COLUMN read_mime_type TEXT");
            migratedVersion = 4;
        }
        if (migratedVersion < 5) {
            db.execSQL("CREATE TABLE search_history (" +
                    "user_id INTEGER NOT NULL," +
                    "keyword TEXT NOT NULL COLLATE NOCASE," +
                    "searched_at INTEGER NOT NULL," +
                    "PRIMARY KEY(user_id, keyword)," +
                    "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX idx_search_history_user_time " +
                    "ON search_history(user_id, searched_at DESC)");
            migratedVersion = 5;
        }
        if (migratedVersion < 6) {
            db.execSQL("ALTER TABLE users ADD COLUMN avatar_uri TEXT");
            migratedVersion = 6;
        }
        if (migratedVersion != newVersion) {
            throw new SQLiteException(
                    "Missing non-destructive migration from " + migratedVersion +
                            " to " + newVersion);
        }
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new SQLiteException("Database downgrade is not supported");
    }
}
