package com.example.librarymanagement.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.BuildConfig;
import com.example.librarymanagement.data.local.dao.UserDao;
import com.example.librarymanagement.data.local.model.User;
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

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

@RunWith(AndroidJUnit4.class)
public class AuthRepositoryTest {
    private static final String TEST_DATABASE = "booknest-auth-test.db";
    private Context context;
    private DatabaseHelper databaseHelper;
    private UserDao userDao;
    private AuthRepository repository;
    private SessionManager sessionManager;
    private AuthorizationGuard authorizationGuard;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        databaseHelper = new DatabaseHelper(context, TEST_DATABASE);
        userDao = new UserDao(databaseHelper);
        repository = new AuthRepository(userDao, new PasswordHasher(), AppExecutors.getInstance());
        sessionManager = new SessionManager(context);
        sessionManager.clear();
        authorizationGuard = new AuthorizationGuard(sessionManager, repository);
    }

    @After
    public void tearDown() {
        sessionManager.clear();
        databaseHelper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void publicRegistrationCreatesOnlyUserAndRejectsDuplicate() throws Exception {
        Result<User, AuthRepository.AuthError> created = register(
                "Người đọc", "reader@example.com", "Reader123");
        assertTrue(created.isSuccess());
        assertEquals(AuthRepository.ROLE_USER, created.value.role);
        assertFalse(created.value.mustChangePassword);
        assertNotEquals("Reader123", created.value.passwordHash);
        assertNotEquals("Reader123", created.value.passwordSalt);

        Result<User, AuthRepository.AuthError> duplicate = register(
                "Người khác", "READER@example.com", "Reader456");
        assertEquals(AuthRepository.AuthError.EMAIL_EXISTS, duplicate.error);
    }

    @Test
    public void loginAcceptsCorrectPasswordAndRejectsWrongPassword() throws Exception {
        User registered = register("Người đọc", "reader@example.com", "Reader123").value;
        assertNotNull(registered);

        Result<User, AuthRepository.AuthError> valid = await(callback ->
                repository.login("reader@example.com", "Reader123".toCharArray(), callback));
        Result<User, AuthRepository.AuthError> invalid = await(callback ->
                repository.login("reader@example.com", "Wrong123".toCharArray(), callback));
        assertTrue(valid.isSuccess());
        assertEquals(registered.id, valid.value.id);
        assertEquals(AuthRepository.AuthError.INVALID_CREDENTIALS, invalid.error);
    }

    @Test
    public void registrationRejectsEmptyInvalidEmailAndWeakPassword() throws Exception {
        assertEquals(AuthRepository.AuthError.EMPTY_FIELDS,
                register("", "reader@example.com", "Reader123").error);
        assertEquals(AuthRepository.AuthError.INVALID_EMAIL,
                register("Người đọc", "khong-hop-le", "Reader123").error);
        assertEquals(AuthRepository.AuthError.WEAK_PASSWORD,
                register("Người đọc", "reader@example.com", "short").error);
    }

    @Test
    public void seedsOneDefaultAdminIdempotentlyAndRoutesWithoutPasswordChange() throws Exception {
        assertFalse(BuildConfig.DEMO_ADMIN_PASSWORD.isEmpty());
        Result<User, AuthRepository.AuthError> first = await(callback ->
                repository.seedDefaultAdmin("Quản trị viên",
                        BookNestApplication.DEMO_ADMIN_EMAIL,
                        BuildConfig.DEMO_ADMIN_PASSWORD.toCharArray(), callback));
        assertTrue(first.isSuccess());
        assertEquals(AuthRepository.ROLE_ADMIN, first.value.role);
        assertFalse(first.value.mustChangePassword);
        assertNotEquals(BuildConfig.DEMO_ADMIN_PASSWORD, first.value.passwordHash);
        assertNotEquals(BuildConfig.DEMO_ADMIN_PASSWORD, first.value.passwordSalt);

        Result<User, AuthRepository.AuthError> second = await(callback ->
                repository.seedDefaultAdmin("Quản trị viên",
                        BookNestApplication.DEMO_ADMIN_EMAIL,
                        BuildConfig.DEMO_ADMIN_PASSWORD.toCharArray(), callback));
        assertTrue(second.isSuccess());
        assertEquals(first.value.id, second.value.id);
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM users WHERE role = ?", new String[]{AuthRepository.ROLE_ADMIN})) {
            assertTrue(cursor.moveToFirst());
            assertEquals(1, cursor.getInt(0));
        }

        sessionManager.saveUserId(first.value.id);
        Result<User, AuthorizationGuard.AccessError> authorized = awaitAccess(callback ->
                authorizationGuard.requireRole(AuthRepository.ROLE_ADMIN, callback));
        assertTrue(authorized.isSuccess());

        Result<User, AuthRepository.AuthError> login = await(callback ->
                repository.login(BookNestApplication.DEMO_ADMIN_EMAIL,
                        BuildConfig.DEMO_ADMIN_PASSWORD.toCharArray(), callback));
        assertTrue(login.isSuccess());
    }

    @Test
    public void seedMigratesLegacyAdminInPlaceWithoutDeletingUserOrBook() throws Exception {
        Result<User, AuthRepository.AuthError> legacy = await(callback ->
                repository.seedDefaultAdmin("Quản trị cũ", "legacy-admin@example.com",
                        "LegacySeed123".toCharArray(), callback));
        assertTrue(legacy.isSuccess());
        User reader = register("Người đọc", "preserved@example.com", "Reader123").value;
        assertNotNull(reader);

        ContentValues book = new ContentValues();
        book.put("title", "Persistent book");
        book.put("author", "Author");
        book.put("created_at", 1L);
        book.put("updated_at", 1L);
        databaseHelper.getWritableDatabase().insertOrThrow("books", null, book);

        Result<User, AuthRepository.AuthError> migrated = await(callback ->
                repository.seedDefaultAdmin("Quản trị viên",
                        BookNestApplication.DEMO_ADMIN_EMAIL,
                        BuildConfig.DEMO_ADMIN_PASSWORD.toCharArray(), callback));
        assertTrue(migrated.isSuccess());
        assertEquals(legacy.value.id, migrated.value.id);
        assertEquals(BookNestApplication.DEMO_ADMIN_EMAIL, migrated.value.email);
        assertNotNull(userDao.findById(reader.id));
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM books", null)) {
            assertTrue(cursor.moveToFirst());
            assertEquals(1, cursor.getInt(0));
        }
    }

    @Test
    public void roleGuardBlocksUserFromAdminAndLogoutKeepsDatabase() throws Exception {
        User user = register("Người đọc", "reader@example.com", "Reader123").value;
        sessionManager.saveUserId(user.id);
        assertEquals(1, context.getSharedPreferences("booknest_session", Context.MODE_PRIVATE)
                .getAll().size());
        assertTrue(context.getSharedPreferences("booknest_session", Context.MODE_PRIVATE)
                .contains("user_id"));

        Result<User, AuthorizationGuard.AccessError> blocked = awaitAccess(callback ->
                authorizationGuard.requireRole(AuthRepository.ROLE_ADMIN, callback));
        assertEquals(AuthorizationGuard.AccessError.WRONG_ROLE, blocked.error);

        sessionManager.clear();
        assertFalse(sessionManager.hasSession());
        databaseHelper.close();
        databaseHelper = new DatabaseHelper(context, TEST_DATABASE);
        userDao = new UserDao(databaseHelper);
        assertNotNull(userDao.findById(user.id));
    }

    private Result<User, AuthRepository.AuthError> register(
            String name, String email, String password) throws Exception {
        return await(callback -> repository.registerUser(
                name, email, password.toCharArray(), callback));
    }

    private static <T> Result<T, AuthRepository.AuthError> await(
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

    private static <T> Result<T, AuthorizationGuard.AccessError> awaitAccess(
            Consumer<ResultCallback<T, AuthorizationGuard.AccessError>> operation) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Result<T, AuthorizationGuard.AccessError>> reference = new AtomicReference<>();
        operation.accept(result -> {
            reference.set(result);
            latch.countDown();
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        return reference.get();
    }
}
