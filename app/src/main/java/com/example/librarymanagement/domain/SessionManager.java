package com.example.librarymanagement.domain;

import android.content.Context;
import android.content.SharedPreferences;

public final class SessionManager {
    private static final String PREFERENCES_NAME = "booknest_session";
    private static final String KEY_USER_ID = "user_id";
    private static final long NO_USER = -1L;

    private final SharedPreferences preferences;
    private volatile long transientUserId = NO_USER;

    public SessionManager(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(
                PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    public void saveUserId(long userId) {
        saveUserId(userId, true);
    }

    public void saveUserId(long userId, boolean rememberSession) { 
        // luư mã người dùng 
        transientUserId = userId;
        SharedPreferences.Editor editor = preferences.edit();
        if (rememberSession) editor.putLong(KEY_USER_ID, userId);
        else editor.remove(KEY_USER_ID);
        editor.apply();
    }

    public long getUserId() {// Lấy mã người dùng từ phiên hoặc cache đã lưu
        if (transientUserId != NO_USER) return transientUserId;
        return preferences.getLong(KEY_USER_ID, NO_USER);
    }

    public boolean hasSession() {// kiểm tra phiên đăng nhập
        return getUserId() != NO_USER;
    }

    public void prepareForAppLaunch() {
        if (!preferences.contains(KEY_USER_ID)) transientUserId = NO_USER;
    }

    public void clear() {// Xóa phiên đăng nhập, SQL ko bị tác động
        transientUserId = NO_USER;
        preferences.edit().remove(KEY_USER_ID).apply();// chỉ xóa cặp key-value trg preferences
    }
}
