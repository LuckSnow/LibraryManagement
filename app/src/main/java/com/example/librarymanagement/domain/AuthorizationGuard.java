package com.example.librarymanagement.domain;

import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

public final class AuthorizationGuard {
    private final SessionManager sessionManager;
    private final AuthRepository authRepository;

    public AuthorizationGuard(SessionManager sessionManager, AuthRepository authRepository) {
        this.sessionManager = sessionManager;
        this.authRepository = authRepository;
    }

    public void validateSession(ResultCallback<User, AccessError> callback) {
        long userId = sessionManager.getUserId();
        if (!sessionManager.hasSession()) {
            callback.onResult(Result.failure(AccessError.NO_SESSION));
            return;
        }
        authRepository.findUserById(userId, result -> {
            if (!result.isSuccess()) {
                sessionManager.clear();
                callback.onResult(Result.failure(AccessError.USER_NOT_FOUND));
            } else if (result.value.mustChangePassword) {
                callback.onResult(Result.failure(AccessError.PASSWORD_CHANGE_REQUIRED));
            } else {
                callback.onResult(Result.success(result.value));
            }
        });
    }

    public void requireRole(String requiredRole, ResultCallback<User, AccessError> callback) {
        validateSession(result -> {
            if (!result.isSuccess()) {
                callback.onResult(result);
            } else if (!requiredRole.equals(result.value.role)) {
                callback.onResult(Result.failure(AccessError.WRONG_ROLE));
            } else {
                callback.onResult(result);
            }
        });
    }

    public enum AccessError {
        NO_SESSION,
        USER_NOT_FOUND,
        PASSWORD_CHANGE_REQUIRED,
        WRONG_ROLE
    }
}
