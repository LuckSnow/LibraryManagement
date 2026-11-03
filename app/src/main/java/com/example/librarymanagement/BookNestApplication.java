package com.example.librarymanagement;

import android.app.Application;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.dao.UserDao;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.domain.PasswordHasher;
import com.example.librarymanagement.domain.SessionManager;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.ResultCallback;

import java.util.Arrays;

public final class BookNestApplication extends Application {
    public static final String DEMO_ADMIN_EMAIL = "admin@booknest.local";
    private static final String DEMO_ADMIN_NAME = "Quản trị viên BookNest";
    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private AuthorizationGuard authorizationGuard;

    @Override
    public void onCreate() {
        super.onCreate();
        DatabaseHelper databaseHelper = new DatabaseHelper(this);
        AppExecutors executors = AppExecutors.getInstance();
        authRepository = new AuthRepository(
                new UserDao(databaseHelper), new PasswordHasher(), executors);
        sessionManager = new SessionManager(this);
        authorizationGuard = new AuthorizationGuard(sessionManager, authRepository);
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

    public void ensureDemoAdmin(ResultCallback<com.example.librarymanagement.data.local.model.User,
            AuthRepository.AuthError> callback) {
        char[] configuredPassword = BuildConfig.DEMO_ADMIN_PASSWORD.toCharArray();
        authRepository.seedDefaultAdmin(
                DEMO_ADMIN_NAME, DEMO_ADMIN_EMAIL, configuredPassword, result -> {
                    Arrays.fill(configuredPassword, '\0');
                    callback.onResult(result);
                });
    }
}
