package com.example.librarymanagement;

import android.app.Application;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.dao.UserDao;
import com.example.librarymanagement.data.local.dao.BookDao;
import com.example.librarymanagement.data.local.dao.BookCategoryDao;
import com.example.librarymanagement.data.local.dao.CategoryDao;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.data.repository.BookRepository;
import com.example.librarymanagement.data.remote.OpenLibraryApi;
import com.example.librarymanagement.data.repository.OpenLibraryRepository;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.domain.PasswordHasher;
import com.example.librarymanagement.domain.SessionManager;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.ResultCallback;

import java.util.Arrays;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class BookNestApplication extends Application {
    public static final String DEMO_ADMIN_EMAIL = "admin@booknest.local";
    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private AuthorizationGuard authorizationGuard;
    private BookRepository bookRepository;
    private OpenLibraryRepository openLibraryRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        DatabaseHelper databaseHelper = new DatabaseHelper(this);
        AppExecutors executors = AppExecutors.getInstance();
        authRepository = new AuthRepository(
                new UserDao(databaseHelper), new PasswordHasher(), executors);
        sessionManager = new SessionManager(this);
        authorizationGuard = new AuthorizationGuard(sessionManager, authRepository);
        bookRepository = new BookRepository(
                new BookDao(databaseHelper),
                new CategoryDao(databaseHelper),
                new BookCategoryDao(databaseHelper),
                authorizationGuard,
                executors);
        OpenLibraryApi openLibraryApi = new Retrofit.Builder()
                .baseUrl(OpenLibraryRepository.BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OpenLibraryApi.class);
        openLibraryRepository = new OpenLibraryRepository(
                openLibraryApi, new BookDao(databaseHelper), authorizationGuard, executors);
    }

    public AuthRepository authRepository() {
        return authRepository;
    }

    public SessionManager sessionManager() {
        return sessionManager;
    }

    public AuthorizationGuard authorizationGuard() {
        return authorizationGuard;
    }

    public BookRepository bookRepository() {
        return bookRepository;
    }

    public OpenLibraryRepository openLibraryRepository() {
        return openLibraryRepository;
    }

    public void ensureDemoAdmin(ResultCallback<User, AuthRepository.AuthError> callback) {
        char[] configuredPassword = BuildConfig.DEMO_ADMIN_PASSWORD.toCharArray();
        authRepository.seedDefaultAdmin(
                getString(R.string.demo_admin_name), DEMO_ADMIN_EMAIL, configuredPassword, result -> {
                    Arrays.fill(configuredPassword, '\0');
                    callback.onResult(result);
                });
    }
}
