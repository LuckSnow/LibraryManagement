package com.example.librarymanagement.domain;

import android.content.Context;
import android.content.SharedPreferences;

public final class ReaderPreferences {
    private static final String FILE_NAME = "reader_preferences";
    private static final String KEY_FONT_SIZE = "font_size_sp";
    private static final String KEY_DARK_MODE = "dark_mode";
    public static final float DEFAULT_FONT_SIZE = 18f;
    public static final float MIN_FONT_SIZE = 14f;
    public static final float MAX_FONT_SIZE = 28f;

    private final SharedPreferences preferences;

    public ReaderPreferences(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(
                FILE_NAME, Context.MODE_PRIVATE);
    }

    public float fontSize() {
        return Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE,
                preferences.getFloat(KEY_FONT_SIZE, DEFAULT_FONT_SIZE)));
    }

    public void setFontSize(float value) {
        preferences.edit().putFloat(KEY_FONT_SIZE,
                Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE, value))).apply();
    }

    public boolean darkMode() {
        return preferences.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean enabled) {
        preferences.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }
}
