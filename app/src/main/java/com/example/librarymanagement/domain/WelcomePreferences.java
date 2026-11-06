package com.example.librarymanagement.domain;

import android.content.Context;
import android.content.SharedPreferences;

public final class WelcomePreferences {
    private static final String PREFERENCES_NAME = "booknest_preferences";
    private static final String KEY_WELCOME_SEEN = "welcome_seen";

    private final SharedPreferences preferences;

    public WelcomePreferences(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(
                PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    public boolean hasSeenWelcome() {
        return preferences.getBoolean(KEY_WELCOME_SEEN, false);
    }

    public void markWelcomeSeen() {
        preferences.edit().putBoolean(KEY_WELCOME_SEEN, true).apply();
    }
}
