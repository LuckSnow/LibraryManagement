package com.example.librarymanagement.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.librarymanagement.debug.DemoCatalogSeeder;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@RunWith(AndroidJUnit4.class)
public class DatabaseSmokeTest {
    private static final String TEST_DATABASE = "booknest-smoke-test.db";
    private Context context;
    private DatabaseHelper helper;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        helper = new DatabaseHelper(context, TEST_DATABASE);
    }

    @After
    public void tearDown() {
        if (helper != null) helper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void createsExpectedSchemaAndEnablesForeignKeys() {
        SQLiteDatabase db = helper.getWritableDatabase();
        Set<String> objects = new HashSet<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type IN ('table','index')", null)) {
            while (cursor.moveToNext()) objects.add(cursor.getString(0));
        }
        assertTrue(objects.containsAll(Arrays.asList(
                "users", "categories", "books", "book_categories", "favorites",
                "user_library", "reading_progress", "idx_books_published",
                "idx_books_title", "idx_books_author", "idx_book_categories_category",
                "idx_favorites_book", "idx_library_book")));
        try (Cursor cursor = db.rawQuery("PRAGMA foreign_keys", null)) {
            assertTrue(cursor.moveToFirst());
            assertEquals(1, cursor.getInt(0));
        }
    }

    @Test
    public void rejectsUniqueCheckAndForeignKeyViolations() {
        SQLiteDatabase db = helper.getWritableDatabase();
        insertUser(db, "reader@example.com");
        assertConstraint(() -> insertUser(db, "READER@example.com"));

        ContentValues invalidBook = bookValues(10L, "Invalid status");
        invalidBook.put("rights_status", "UNKNOWN");
        assertConstraint(() -> db.insertOrThrow("books", null, invalidBook));

        db.insertOrThrow("books", null, bookValues(11L, "First import"));
        assertConstraint(() -> db.insertOrThrow(
                "books", null, bookValues(11L, "Duplicate import")));

        ContentValues category = new ContentValues();
        category.put("name", "Novel");
        db.insertOrThrow("categories", null, category);
        ContentValues duplicateCategory = new ContentValues();
        duplicateCategory.put("name", "NOVEL");
        assertConstraint(() -> db.insertOrThrow("categories", null, duplicateCategory));

        ContentValues favorite = new ContentValues();
        favorite.put("user_id", 9999);
        favorite.put("book_id", 9999);
        favorite.put("created_at", 1);
        assertConstraint(() -> db.insertOrThrow("favorites", null, favorite));
    }

    @Test
    public void cascadesProgressWithLibraryMembershipButKeepsCatalogBook() {
        SQLiteDatabase db = helper.getWritableDatabase();
        long userId = insertUser(db, "reader@example.com");
        long bookId = db.insertOrThrow("books", null, bookValues(20L, "Persistent book"));

        ContentValues library = new ContentValues();
        library.put("user_id", userId);
        library.put("book_id", bookId);
        library.put("reading_status", "READING");
        library.put("added_at", 1);
        library.put("updated_at", 1);
        db.insertOrThrow("user_library", null, library);

        ContentValues progress = new ContentValues();
        progress.put("user_id", userId);
        progress.put("book_id", bookId);
        progress.put("locator", "42");
        progress.put("progress_percent", 25.0);
        progress.put("updated_at", 2);
        db.insertOrThrow("reading_progress", null, progress);

        db.delete("user_library", "user_id = ? AND book_id = ?",
                new String[]{String.valueOf(userId), String.valueOf(bookId)});
        assertEquals(0, count(db, "reading_progress"));
        assertEquals(1, count(db, "books"));
    }

    @Test
    public void persistsDataAcrossHelperRestart() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.insertOrThrow("books", null, bookValues(30L, "Restart-safe book"));
        helper.close();

        helper = new DatabaseHelper(context, TEST_DATABASE);
        assertEquals(1, count(helper.getReadableDatabase(), "books"));
    }

    @Test
    public void debugSeederIsIdempotentAndKeepsExistingUserData() throws Exception {
        long userId = insertUser(helper.getWritableDatabase(), "preserved@example.com");
        DemoCatalogSeeder seeder = new DemoCatalogSeeder(helper);

        DemoCatalogSeeder.SeedResult first;
        try (InputStream input = context.getAssets().open(DemoCatalogSeeder.ASSET_NAME)) {
            first = seeder.seed(input);
        }
        assertTrue(first.inserted > 0);

        DemoCatalogSeeder.SeedResult second;
        try (InputStream input = context.getAssets().open(DemoCatalogSeeder.ASSET_NAME)) {
            second = seeder.seed(input);
        }
        assertEquals(0, second.inserted);
        assertEquals(first.total(), second.existing);
        assertEquals(first.total(), count(helper.getReadableDatabase(), "books"));
        try (Cursor cursor = helper.getReadableDatabase().query("users", new String[]{"id"},
                "id = ?", new String[]{String.valueOf(userId)}, null, null, null)) {
            assertTrue(cursor.moveToFirst());
        }
    }

    @Test
    public void debugSeederRollsBackAllWritesWhenCatalogIsInvalid() throws Exception {
        String catalog = "{\"version\":1,\"books\":["
                + "{\"title\":\"First demo\",\"author\":\"Author\",\"description\":\"\","
                + "\"language\":\"en\",\"category\":\"Test\",\"downloadCount\":0,"
                + "\"published\":true,\"hasEbook\":false,\"hasPhysical\":false,"
                + "\"readable\":false},"
                + "{\"title\":\"Invalid demo\",\"author\":\"Author\",\"description\":\"\","
                + "\"language\":\"en\",\"category\":\"Test\",\"downloadCount\":0,"
                + "\"published\":true,\"hasEbook\":true,\"hasPhysical\":false,"
                + "\"readable\":true,\"readFormat\":\"TXT\","
                + "\"readUrl\":\"https://example.com/invalid.txt\",\"rightsStatus\":\"APPROVED\"}]}";

        try {
            new DemoCatalogSeeder(helper).seed(new ByteArrayInputStream(
                    catalog.getBytes(StandardCharsets.UTF_8)));
            fail("Expected invalid readable demo record to abort the transaction");
        } catch (Exception expected) {
            // The catalog is invalid; the seed transaction must leave no partial rows.
        }
        assertEquals(0, count(helper.getReadableDatabase(), "books"));
        assertEquals(0, count(helper.getReadableDatabase(), "categories"));
    }

    private static long insertUser(SQLiteDatabase db, String email) {
        ContentValues values = new ContentValues();
        values.put("email", email);
        values.put("full_name", "Test User");
        values.put("password_hash", "hash");
        values.put("password_salt", "salt");
        values.put("password_iterations", 100000);
        values.put("role", "USER");
        values.put("must_change_password", 0);
        values.put("created_at", 1);
        return db.insertOrThrow("users", null, values);
    }

    private static ContentValues bookValues(long gutendexId, String title) {
        ContentValues values = new ContentValues();
        values.put("gutendex_id", gutendexId);
        values.put("title", title);
        values.put("author", "Author");
        values.put("rights_status", "UNVERIFIED");
        values.put("is_readable", 0);
        values.put("is_published", 0);
        values.put("created_at", 1);
        values.put("updated_at", 1);
        return values;
    }

    private static int count(SQLiteDatabase db, String table) {
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + table, null)) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    private static void assertConstraint(Runnable operation) {
        try {
            operation.run();
            fail("Expected SQLiteConstraintException");
        } catch (SQLiteConstraintException expected) {
            // Expected integrity rejection.
        }
    }
}
