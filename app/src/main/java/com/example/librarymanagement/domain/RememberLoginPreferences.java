package com.example.librarymanagement.domain;

import android.content.Context;
import android.content.SharedPreferences;

public final class RememberLoginPreferences {
    private static final String PREFERENCES_NAME = "booknest_login_preferences";
    private static final String KEY_REMEMBER_ME = "remember_me";
    private static final String KEY_EMAIL = "remembered_email";

    private final SharedPreferences preferences;

    public RememberLoginPreferences(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(
                PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    public boolean isRemembered() {
        return preferences.getBoolean(KEY_REMEMBER_ME, false);
    }

    public String getRememberedEmail() {
        return isRemembered() ? preferences.getString(KEY_EMAIL, "") : "";
    }

    public void save(String email) {
        preferences.edit()
                .putBoolean(KEY_REMEMBER_ME, true)
                .putString(KEY_EMAIL, email == null ? "" : email.trim())
                .apply();
    }

    public void clear() {
        preferences.edit()
                .remove(KEY_REMEMBER_ME)
                .remove(KEY_EMAIL)
                .apply();
    }
}
