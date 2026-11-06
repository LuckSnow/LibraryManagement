package com.example.librarymanagement.ui.auth;

import androidx.annotation.StringRes;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.repository.AuthRepository.AuthError;

final class AuthErrorMessages {
    private AuthErrorMessages() {
    }

    @StringRes
    static int forError(AuthError error) {
        switch (error) {
            case EMPTY_FIELDS: return R.string.error_empty_fields;
            case INVALID_NAME: return R.string.error_invalid_name;
            case INVALID_EMAIL: return R.string.error_invalid_email;
            case WEAK_PASSWORD: return R.string.error_weak_password;
            case EMAIL_EXISTS: return R.string.error_email_exists;
            case INVALID_CREDENTIALS: return R.string.error_invalid_credentials;
            case CURRENT_PASSWORD_INCORRECT: return R.string.error_current_password;
            case PASSWORD_UNCHANGED: return R.string.error_password_unchanged;
            case DEMO_ADMIN_CONFIGURATION_MISSING:
                return R.string.error_demo_admin_configuration;
            case CRYPTO_UNAVAILABLE: return R.string.error_security;
            case USER_NOT_FOUND: return R.string.error_session_expired;
            case RESET_ACCOUNT_NOT_FOUND: return R.string.error_reset_account_not_found;
            case RESET_NOT_ALLOWED: return R.string.error_reset_not_allowed;
            case DATABASE_ERROR:
            default: return R.string.error_database;
        }
    }
}
