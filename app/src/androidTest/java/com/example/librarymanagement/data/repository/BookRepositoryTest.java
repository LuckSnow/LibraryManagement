package com.example.librarymanagement.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.dao.BookCategoryDao;
import com.example.librarymanagement.data.local.dao.BookDao;
import com.example.librarymanagement.data.local.dao.CategoryDao;
import com.example.librarymanagement.data.local.dao.UserDao;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.BookRepository.BookInput;
import com.example.librarymanagement.data.repository.BookRepository.CatalogError;
import com.example.librarymanagement.data.repository.BookRepository.DashboardStats;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.domain.PasswordHasher;
import com.example.librarymanagement.domain.SessionManager;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

@RunWith(AndroidJUnit4.class)
public class BookRepositoryTest {
    private static final String TEST_DATABASE = "booknest-catalog-test.db";
    private Context context;
    private DatabaseHelper helper;
    private UserDao userDao;
    private AuthRepository authRepository;
    private BookRepository bookRepository;
    private SessionManager sessionManager;
    private User admin;

    @Before
    public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        helper = new DatabaseHelper(context, TEST_DATABASE);
        userDao = new UserDao(helper);
        AppExecutors executors = AppExecutors.getInstance();
        authRepository = new AuthRepository(userDao, new PasswordHasher(), executors);
        sessionManager = new SessionManager(context);
        sessionManager.clear();
        AuthorizationGuard guard = new AuthorizationGuard(sessionManager, authRepository);
        bookRepository = new BookRepository(
                new BookDao(helper), new CategoryDao(helper), new BookCategoryDao(helper),
                guard, executors);
        admin = BookRepositoryTest.<User>awaitAuth(callback -> authRepository.seedDefaultAdmin(
                "Quản trị", "catalog-admin@example.com",
                "CatalogAdmin123".toCharArray(), callback)).value;
        assertNotNull(admin);
        sessionManager.saveUserId(admin.id);
    }

    @After
    public void tearDown() {
        sessionManager.clear();
        helper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void adminCrudPublishAndConstraintsPersist() throws Exception {
        Result<Category, CatalogError> categoryResult = awaitCatalog(callback ->
                bookRepository.saveCategory(0L, "Tiểu thuyết", "Văn học", callback));
        assertTrue(categoryResult.isSuccess());
        Category category = categoryResult.value;
        Result<Category, CatalogError> duplicateCategory = awaitCatalog(callback ->
                bookRepository.saveCategory(0L, "TIỂU THUYẾT", "", callback));
        assertEquals(CatalogError.DUPLICATE_CATEGORY, duplicateCategory.error);

        BookInput input = new BookInput(0L, "Sách thử nghiệm", "Tác giả A",
                "Mô tả", "https://example.com/cover.jpg", "vi", false,
                Collections.singletonList(category.id));
        Result<Book, CatalogError> saved = awaitCatalog(callback ->
                bookRepository.saveManualBook(input, callback));
        assertTrue(saved.isSuccess());
        assertFalse(saved.value.published);

        Result<Book, CatalogError> duplicate = awaitCatalog(callback ->
                bookRepository.saveManualBook(input, callback));
        assertEquals(CatalogError.DUPLICATE_BOOK, duplicate.error);

        Result<DashboardStats, CatalogError> dashboard = awaitCatalog(
                bookRepository::getDashboard);
        assertEquals(1, dashboard.value.totalBooks);
        assertEquals(0, dashboard.value.publishedBooks);
        assertEquals(1, dashboard.value.draftBooks);
        assertEquals(1, dashboard.value.totalCategories);

        Result<Book, CatalogError> published = awaitCatalog(callback ->
                bookRepository.setPublished(saved.value.id, true, callback));
        assertTrue(published.isSuccess());
        assertTrue(published.value.published);
        assertEquals(1, new BookDao(helper).listPublishedBooks().size());

        Result<Void, CatalogError> categoryInUse = awaitCatalog(callback ->
                bookRepository.deleteCategory(category.id, callback));
        assertEquals(CatalogError.CATEGORY_IN_USE, categoryInUse.error);

        helper.close();
        helper = new DatabaseHelper(context, TEST_DATABASE);
        Book persisted = new BookDao(helper).findById(saved.value.id);
        assertNotNull(persisted);
        assertTrue(persisted.published);
        assertEquals(1, new BookCategoryDao(helper).listCategoryIds(persisted.id).size());
    }

    @Test
    public void userCannotMutateCatalogThroughRepository() throws Exception {
        User user = BookRepositoryTest.<User>awaitAuth(callback -> authRepository.registerUser(
                "Người đọc", "reader-catalog@example.com",
                "Reader123".toCharArray(), callback)).value;
        sessionManager.saveUserId(user.id);

        Result<Category, CatalogError> result = awaitCatalog(callback ->
                bookRepository.saveCategory(0L, "Bị chặn", "", callback));
        assertEquals(CatalogError.UNAUTHORIZED, result.error);
        assertEquals(0, new CategoryDao(helper).countAll());
    }

    @Test
    public void referencedBookCannotBeDeletedButCanBeUnpublished() throws Exception {
        Result<Book, CatalogError> saved = awaitCatalog(callback ->
                bookRepository.saveManualBook(new BookInput(
                        0L, "Sách có tham chiếu", "Tác giả B", "", "", "vi", true,
                        Collections.emptyList()), callback));
        User reader = BookRepositoryTest.<User>awaitAuth(callback -> authRepository.registerUser(
                "Người đọc", "reference-reader@example.com",
                "Reader123".toCharArray(), callback)).value;

        ContentValues favorite = new ContentValues();
        favorite.put("user_id", reader.id);
        favorite.put("book_id", saved.value.id);
        favorite.put("created_at", 1L);
        helper.getWritableDatabase().insertOrThrow("favorites", null, favorite);

        Result<Void, CatalogError> delete = awaitCatalog(callback ->
                bookRepository.deleteBook(saved.value.id, callback));
        assertEquals(CatalogError.BOOK_IN_USE, delete.error);

        Result<Book, CatalogError> hidden = awaitCatalog(callback ->
                bookRepository.setPublished(saved.value.id, false, callback));
        assertTrue(hidden.isSuccess());
        assertFalse(hidden.value.published);
        assertNotNull(new BookDao(helper).findById(saved.value.id));
    }

    private static <T> Result<T, CatalogError> awaitCatalog(
            Consumer<ResultCallback<T, CatalogError>> operation) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Result<T, CatalogError>> reference = new AtomicReference<>();
        operation.accept(result -> {
            reference.set(result);
            latch.countDown();
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        return reference.get();
    }

    private static <T> Result<T, AuthRepository.AuthError> awaitAuth(
            Consumer<ResultCallback<T, AuthRepository.AuthError>> operation) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Result<T, AuthRepository.AuthError>> reference = new AtomicReference<>();
        operation.accept(result -> {
            reference.set(result);
            latch.countDown();
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        return reference.get();
    }
}
