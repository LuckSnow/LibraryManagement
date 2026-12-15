package com.example.librarymanagement.data.repository;

import android.database.sqlite.SQLiteConstraintException;

import com.example.librarymanagement.data.local.dao.UserDao;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.domain.PasswordHasher;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;

public final class AuthRepository {
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 128;
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$", Pattern.CASE_INSENSITIVE);

    private final UserDao userDao;
    private final PasswordHasher passwordHasher;
    private final AppExecutors executors;

    public AuthRepository(UserDao userDao, PasswordHasher passwordHasher,
                          AppExecutors executors) {
        this.userDao = userDao;
        this.passwordHasher = passwordHasher;
        this.executors = executors;
    }

    public void registerUser(String fullName, String email, char[] password,
                             ResultCallback<User, AuthError> callback) {
        char[] passwordCopy = copyPassword(password);
        execute(() -> {
            try {
                String normalizedName = normalizeName(fullName);
                String normalizedEmail = normalizeEmail(email);
                AuthError validation = validateAccount(normalizedName, normalizedEmail, passwordCopy);
                if (validation != null) return Result.failure(validation);
                if (userDao.findByEmail(normalizedEmail) != null) {
                    return Result.failure(AuthError.EMAIL_EXISTS);// kiểm tra xem email đã có trùng chưa
                }
                PasswordHasher.PasswordData passwordData = passwordHasher.hash(passwordCopy);
                User user = new User(0, normalizedEmail, normalizedName,
                        passwordData.hash, passwordData.salt, passwordData.iterations,
                        ROLE_USER, false, System.currentTimeMillis());
                long id = userDao.insertUser(user);
                return Result.success(userDao.findById(id));
            } catch (SQLiteConstraintException duplicate) {
                return Result.failure(AuthError.EMAIL_EXISTS);
            } catch (GeneralSecurityException cryptoFailure) {
                return Result.failure(AuthError.CRYPTO_UNAVAILABLE);
            } finally {
                Arrays.fill(passwordCopy, '\0');
            }
        }, callback);
    }

    public void seedDefaultAdmin(String fullName, String email, char[] configuredPassword,
                                 ResultCallback<User, AuthError> callback) {
        char[] passwordCopy = copyPassword(configuredPassword);
        execute(() -> {
            try {
                String normalizedName = normalizeName(fullName);
                String normalizedEmail = normalizeEmail(email);
                if (normalizedName.isEmpty() || normalizedEmail.isEmpty()
                        || passwordCopy.length == 0) {
                    return Result.failure(AuthError.DEMO_ADMIN_CONFIGURATION_MISSING);
                }
                if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
                    return Result.failure(AuthError.INVALID_EMAIL);
                }
                User existingAccount = userDao.findByEmail(normalizedEmail);
                if (existingAccount != null && ROLE_ADMIN.equals(existingAccount.role)) {
                    return Result.success(existingAccount);
                }
                if (existingAccount != null) {
                    return Result.failure(AuthError.EMAIL_EXISTS);
                }
                PasswordHasher.PasswordData passwordData = passwordHasher.hash(passwordCopy);
                User admin = new User(0, normalizedEmail, normalizedName,
                        passwordData.hash, passwordData.salt, passwordData.iterations,
                        ROLE_ADMIN, false, System.currentTimeMillis());
                long id = userDao.seedDefaultAdmin(admin);
                if (id < 0) return Result.failure(AuthError.EMAIL_EXISTS);
                return Result.success(userDao.findById(id));
            } catch (SQLiteConstraintException duplicate) {
                return Result.failure(AuthError.EMAIL_EXISTS);
            } catch (GeneralSecurityException cryptoFailure) {
                return Result.failure(AuthError.CRYPTO_UNAVAILABLE);
            } finally {
                Arrays.fill(passwordCopy, '\0');
            }
        }, callback);
    }

    public void login(String email, char[] password,
                      ResultCallback<User, AuthError> callback) {
        char[] passwordCopy = copyPassword(password);
        execute(() -> {
            try {
                String normalizedEmail = normalizeEmail(email);
                if (normalizedEmail.isEmpty() || passwordCopy.length == 0) {
                    return Result.failure(AuthError.EMPTY_FIELDS);
                }
                User user = userDao.findByEmail(normalizedEmail);
                if (user == null || !passwordHasher.verify(passwordCopy, user)) {
                    return Result.failure(AuthError.INVALID_CREDENTIALS);
                }
                return Result.success(user);
            } catch (GeneralSecurityException cryptoFailure) {
                return Result.failure(AuthError.CRYPTO_UNAVAILABLE);
            } finally {
                Arrays.fill(passwordCopy, '\0');
            }
        }, callback);
    }

    public void changePassword(long userId, char[] currentPassword, char[] newPassword,
                               ResultCallback<User, AuthError> callback) {
        char[] currentCopy = copyPassword(currentPassword);
        char[] newCopy = copyPassword(newPassword);
        execute(() -> {
            try {
                User user = userDao.findById(userId);
                if (user == null) return Result.failure(AuthError.USER_NOT_FOUND);
                if (!passwordHasher.verify(currentCopy, user)) {
                    return Result.failure(AuthError.CURRENT_PASSWORD_INCORRECT);
                }
                AuthError passwordError = validatePassword(newCopy);
                if (passwordError != null) return Result.failure(passwordError);
                if (Arrays.equals(currentCopy, newCopy)) {
                    return Result.failure(AuthError.PASSWORD_UNCHANGED);
                }
                PasswordHasher.PasswordData data = passwordHasher.hash(newCopy);
                boolean updated = userDao.updatePassword(
                        userId, data.hash, data.salt, data.iterations, false);
                return updated
                        ? Result.success(userDao.findById(userId))
                        : Result.failure(AuthError.USER_NOT_FOUND);
            } catch (GeneralSecurityException cryptoFailure) {
                return Result.failure(AuthError.CRYPTO_UNAVAILABLE);
            } finally {
                Arrays.fill(currentCopy, '\0');
                Arrays.fill(newCopy, '\0');
            }
        }, callback);
    }

    public void resetUserPassword(String email, char[] newPassword,
                                  ResultCallback<User, AuthError> callback) {
        char[] newCopy = copyPassword(newPassword);
        execute(() -> {
            try {
                String normalizedEmail = normalizeEmail(email);
                if (normalizedEmail.isEmpty() || newCopy.length == 0) {
                    return Result.failure(AuthError.EMPTY_FIELDS);
                }
                if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
                    return Result.failure(AuthError.INVALID_EMAIL);
                }
                User user = userDao.findByEmail(normalizedEmail);
                if (user == null) return Result.failure(AuthError.RESET_ACCOUNT_NOT_FOUND);
                if (!ROLE_USER.equals(user.role)) {
                    return Result.failure(AuthError.RESET_NOT_ALLOWED);
                }
                AuthError passwordError = validatePassword(newCopy);
                if (passwordError != null) return Result.failure(passwordError);
                PasswordHasher.PasswordData data = passwordHasher.hash(newCopy);
                boolean updated = userDao.updatePassword(
                        user.id, data.hash, data.salt, data.iterations, false);
                return updated
                        ? Result.success(userDao.findById(user.id))
                        : Result.failure(AuthError.RESET_ACCOUNT_NOT_FOUND);
            } catch (GeneralSecurityException cryptoFailure) {
                return Result.failure(AuthError.CRYPTO_UNAVAILABLE);
            } finally {
                Arrays.fill(newCopy, '\0');
            }
        }, callback);
    }

    public void findUserById(long userId, ResultCallback<User, AuthError> callback) {
        execute(() -> {
            User user = userDao.findById(userId);
            return user == null
                    ? Result.failure(AuthError.USER_NOT_FOUND)
                    : Result.success(user);
        }, callback);
    }

    public void updateUserProfile(long userId, String fullName, String avatarUri,
                                  ResultCallback<User, AuthError> callback) {
        execute(() -> {
            User user = userDao.findById(userId);
            if (user == null) return Result.failure(AuthError.USER_NOT_FOUND);
            if (!ROLE_USER.equals(user.role)) return Result.failure(AuthError.RESET_NOT_ALLOWED);
            String normalizedName = normalizeName(fullName);
            if (normalizedName.length() < 2 || normalizedName.length() > 100) {
                return Result.failure(AuthError.INVALID_NAME);
            }
            return userDao.updateProfile(userId, normalizedName, avatarUri)
                    ? Result.success(userDao.findById(userId))
                    : Result.failure(AuthError.DATABASE_ERROR);
        }, callback);
    }

    private <T> void execute(Callable<Result<T, AuthError>> operation,
                             ResultCallback<T, AuthError> callback) {
        executors.diskIo().execute(() -> {
            Result<T, AuthError> result;
            try {
                result = operation.call();
            } catch (Exception databaseFailure) {
                result = Result.failure(AuthError.DATABASE_ERROR);
            }
            Result<T, AuthError> delivered = result;
            executors.mainThread().execute(() -> callback.onResult(delivered));
        });
    }

    private static AuthError validateAccount(String name, String email, char[] password) {
        if (name.isEmpty() || email.isEmpty() || password.length == 0) {
            return AuthError.EMPTY_FIELDS;
        }
        if (name.length() < 2 || name.length() > 100) return AuthError.INVALID_NAME;
        if (!EMAIL_PATTERN.matcher(email).matches()) return AuthError.INVALID_EMAIL;
        return validatePassword(password);
    }

    private static AuthError validatePassword(char[] password) {
        if (password.length < MIN_PASSWORD_LENGTH || password.length > MAX_PASSWORD_LENGTH) {
            return AuthError.WEAK_PASSWORD;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char character : password) {
            hasLetter |= Character.isLetter(character);
            hasDigit |= Character.isDigit(character);
        }
        return hasLetter && hasDigit ? null : AuthError.WEAK_PASSWORD;
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeName(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", " ");
    }

    private static char[] copyPassword(char[] password) {
        return password == null ? new char[0] : Arrays.copyOf(password, password.length);
    }

    public enum AuthError {
        EMPTY_FIELDS,
        INVALID_NAME,
        INVALID_EMAIL,
        WEAK_PASSWORD,
        EMAIL_EXISTS,
        INVALID_CREDENTIALS,
        CURRENT_PASSWORD_INCORRECT,
        PASSWORD_UNCHANGED,
        DEMO_ADMIN_CONFIGURATION_MISSING,
        USER_NOT_FOUND,
        RESET_ACCOUNT_NOT_FOUND,
        RESET_NOT_ALLOWED,
        CRYPTO_UNAVAILABLE,
        DATABASE_ERROR
    }
}
