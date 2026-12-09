package com.example.librarymanagement.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.librarymanagement.domain.ReaderEligibility;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Development-only command test that seeds the target debug application's SQLite database.
 *
 * <p>It is skipped unless the {@value #SEED_ARGUMENT} instrumentation argument is true.
 */
@RunWith(AndroidJUnit4.class)
public final class DemoCatalogSeederTest {
    private static final String TAG = "DemoCatalogSeeder";
    private static final String SEED_ARGUMENT = "seedDemoCatalog";
    private static final String ASSET_NAME = "demo_catalog.json";

    private DatabaseHelper helper;

    @Before
    public void setUp() {
        Context targetContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        helper = new DatabaseHelper(targetContext);
    }

    @After
    public void tearDown() {
        if (helper != null) helper.close();
    }

    @Test
    public void seedsTargetDebugDatabaseOnlyWhenExplicitlyEnabled() throws Exception {
        boolean enabled = Boolean.parseBoolean(InstrumentationRegistry.getArguments()
                .getString(SEED_ARGUMENT, "false"));
        Assume.assumeTrue("Pass seedDemoCatalog=true to run this development seeder.", enabled);

        JSONObject catalog = loadCatalog();
        JSONArray books = catalog.getJSONArray("books");
        assertTrue("The demo catalog must contain records.", books.length() > 0);

        SQLiteDatabase db = helper.getWritableDatabase();
        int inserted = 0;
        int existing = 0;
        int readableCount = 0;
        db.beginTransaction();
        try {
            for (int index = 0; index < books.length(); index++) {
                JSONObject source = books.getJSONObject(index);
                String title = source.getString("title");
                String author = source.getString("author");
                long categoryId = findOrInsertCategory(db, source.getString("category"));
                boolean readable = source.getBoolean("readable");
                if (readable) {
                    validateReadableSource(source);
                    readableCount++;
                }
                if (manualBookExists(db, title, author)) {
                    existing++;
                    continue;
                }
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

        assertEquals(books.length(), inserted + existing);
        Log.i(TAG, "Seed completed: inserted=" + inserted + ", existing=" + existing
                + ", configuredReadable=" + readableCount);
    }

    private JSONObject loadCatalog() throws Exception {
        Context testContext = InstrumentationRegistry.getInstrumentation().getContext();
        try (InputStream input = testContext.getAssets().open(ASSET_NAME);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    private static void validateReadableSource(JSONObject source) throws Exception {
        String format = source.getString("readFormat");
        String url = source.getString("readUrl");
        assertTrue("Readable demo books must use EPUB.", ReaderEligibility.isSupportedFormat(format));
        assertTrue("Readable demo books must use a safe HTTPS URL.",
                ReaderEligibility.isSafeHttpsUrl(url));
        assertEquals("APPROVED", source.getString("rightsStatus"));
    }

    private static ContentValues bookValues(JSONObject source, boolean readable) throws Exception {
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
            if (cursor.moveToFirst()) return cursor.getLong(0);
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

}
