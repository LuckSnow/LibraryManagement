package com.example.librarymanagement.domain;

import android.content.Context;
import android.content.SharedPreferences;

public final class SessionManager {
    private static final String PREFERENCES_NAME = "booknest_session";
    private static final String KEY_USER_ID = "user_id";
    private static final long NO_USER = -1L;

    private final SharedPreferences preferences;

    public SessionManager(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(
                PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    public void saveUserId(long userId) {
        preferences.edit().putLong(KEY_USER_ID, userId).apply();
    }

    public long getUserId() {
        return preferences.getLong(KEY_USER_ID, NO_USER);
    }

    public boolean hasSession() {
        return getUserId() != NO_USER;
    }

    public void clear() {
        preferences.edit().remove(KEY_USER_ID).apply();
    }
}
