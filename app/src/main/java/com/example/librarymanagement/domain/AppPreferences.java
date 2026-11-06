package com.example.librarymanagement.domain;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class AppPreferences {
    public static final String APPEARANCE_SYSTEM = "SYSTEM";
    public static final String APPEARANCE_LIGHT = "LIGHT";
    public static final String APPEARANCE_DARK = "DARK";
    private static final String FILE_NAME = "booknest_preferences";
    private static final String KEY_WIFI_ONLY = "wifi_only_epub";
    private static final String KEY_APPEARANCE = "appearance";

    private final SharedPreferences preferences;

    public AppPreferences(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(
                FILE_NAME, Context.MODE_PRIVATE);
    }

    public boolean wifiOnly() {
        return preferences.getBoolean(KEY_WIFI_ONLY, false);
    }

    public void setWifiOnly(boolean enabled) {
        preferences.edit().putBoolean(KEY_WIFI_ONLY, enabled).apply();
    }

    public String appearance() {
        return preferences.getString(KEY_APPEARANCE, APPEARANCE_SYSTEM);
    }

    public void setAppearance(String value) {
        preferences.edit().putString(KEY_APPEARANCE, value).apply();
        applyAppearance(value);
    }

    public void applySavedAppearance() {
        applyAppearance(appearance());
    }

    private static void applyAppearance(String value) {
        int mode = APPEARANCE_LIGHT.equals(value)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : APPEARANCE_DARK.equals(value)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
