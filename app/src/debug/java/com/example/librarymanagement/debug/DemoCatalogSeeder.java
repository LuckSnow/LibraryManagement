package com.example.librarymanagement.debug;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.domain.ReaderEligibility;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Debug-only, transaction-safe importer for the generated demo catalog.
 *
 * <p>It inserts only missing manual catalog records and never deletes or updates existing rows.
 */
public final class DemoCatalogSeeder {
    public static final String ASSET_NAME = "demo_catalog.json";
    private static final int CATALOG_VERSION = 1;

    private final DatabaseHelper databaseHelper;

    public DemoCatalogSeeder(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public SeedResult seed(InputStream input) throws IOException, JSONException {
        JSONObject catalog = readCatalog(input);
        if (catalog.getInt("version") != CATALOG_VERSION) {
            throw new JSONException("Unsupported demo catalog version");
        }
        JSONArray books = catalog.getJSONArray("books");
        if (books.length() == 0) {
            throw new JSONException("The demo catalog must contain records");
        }

        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        int inserted = 0;
        int existing = 0;
        int readableCount = 0;
        db.beginTransaction();
        try {
            for (int index = 0; index < books.length(); index++) {
                JSONObject source = books.getJSONObject(index);
                String title = source.getString("title");
                String author = source.getString("author");
                boolean readable = source.getBoolean("readable");
                if (readable) {
                    validateReadableSource(source);
                    readableCount++;
                }
                if (manualBookExists(db, title, author)) {
                    existing++;
                    continue;
                }
                long categoryId = findOrInsertCategory(db, source.getString("category"));
                long bookId = db.insertOrThrow("books", null, bookValues(source, readable));
                ContentValues relation = new ContentValues();
                relation.put("book_id", bookId);
                relation.put("category_id", categoryId);
                db.insertOrThrow("book_categories", null, relation);
                inserted++;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return new SeedResult(inserted, existing, readableCount);
    }

    private static JSONObject readCatalog(InputStream input) throws IOException, JSONException {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    private static void validateReadableSource(JSONObject source) throws JSONException {
        String format = source.getString("readFormat");
        String url = source.getString("readUrl");
        if (!ReaderEligibility.isSupportedFormat(format)) {
            throw new JSONException("Readable demo books must use EPUB");
        }
        if (!ReaderEligibility.isSafeHttpsUrl(url)) {
            throw new JSONException("Readable demo books must use a safe HTTPS URL");
        }
        if (!"APPROVED".equals(source.getString("rightsStatus"))) {
            throw new JSONException("Readable demo books must have approved rights");
        }
    }

    private static ContentValues bookValues(JSONObject source, boolean readable) throws JSONException {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put("has_ebook", source.getBoolean("hasEbook") ? 1 : 0);
        values.put("has_physical", source.getBoolean("hasPhysical") ? 1 : 0);
        values.put("title", source.getString("title"));
        values.put("author", source.getString("author"));
        values.put("description", source.getString("description"));
        values.put("language_code", source.getString("language"));
        values.put("download_count", source.getInt("downloadCount"));
        values.put("rights_status", readable ? "APPROVED" : "UNVERIFIED");
        values.put("is_readable", readable ? 1 : 0);
        values.put("is_published", source.getBoolean("published") ? 1 : 0);
        if (readable) {
            values.put("read_format", source.getString("readFormat"));
            values.put("read_url", source.getString("readUrl"));
            values.put("read_mime_type", "application/epub+zip");
        }
        values.put("created_at", now);
        values.put("updated_at", now);
        return values;
    }

    private static long findOrInsertCategory(SQLiteDatabase db, String name) {
        try (Cursor cursor = db.query("categories", new String[]{"id"}, "name = ?",
                new String[]{name}, null, null, null, "1")) {
            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
        }
        ContentValues values = new ContentValues();
        values.put("name", name);
        return db.insertOrThrow("categories", null, values);
    }

    private static boolean manualBookExists(SQLiteDatabase db, String title, String author) {
        String selection = "gutendex_id IS NULL AND open_library_work_id IS NULL "
                + "AND title = ? COLLATE NOCASE AND author = ? COLLATE NOCASE";
        try (Cursor cursor = db.query("books", new String[]{"id"}, selection,
                new String[]{title, author}, null, null, null, "1")) {
            return cursor.moveToFirst();
        }
    }

    public static final class SeedResult {
        public final int inserted;
        public final int existing;
        public final int configuredReadable;

        SeedResult(int inserted, int existing, int configuredReadable) {
            this.inserted = inserted;
            this.existing = existing;
            this.configuredReadable = configuredReadable;
        }

        public int total() {
            return inserted + existing;
        }
    }
}
