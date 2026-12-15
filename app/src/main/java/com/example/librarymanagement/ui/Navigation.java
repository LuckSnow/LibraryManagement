package com.example.librarymanagement.ui;

import android.app.Activity;
import android.content.Intent;

import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.ui.admin.AdminHomeActivity;
import com.example.librarymanagement.ui.auth.ChangePasswordActivity;
import com.example.librarymanagement.ui.auth.LoginActivity;
import com.example.librarymanagement.ui.auth.RegisterActivity;
import com.example.librarymanagement.ui.auth.WelcomeActivity;
import com.example.librarymanagement.ui.user.UserHomeActivity;

public final class Navigation {
    private Navigation() {
    }

    public static void openLogin(Activity activity) {
        openCleared(activity, LoginActivity.class);
    }

    public static void openWelcome(Activity activity) {
        openCleared(activity, WelcomeActivity.class);
    }

    public static void openRegister(Activity activity) {
        openCleared(activity, RegisterActivity.class);
    }

    public static void openChangePassword(Activity activity) {
        openCleared(activity, ChangePasswordActivity.class);
    }

    public static void routeAuthenticated(Activity activity, User user) {
    // Ưu tiên đổi mật khẩu nếu tài khoản được yêu cầu.
        if (user.mustChangePassword) {
        openChangePassword(activity);

    // Chuyển tài khoản Admin đến màn hình quản trị.
        } else if (AuthRepository.ROLE_ADMIN.equals(user.role)) {
        openCleared(activity, AdminHomeActivity.class);

    // Chuyển tài khoản User đến màn hình người dùng.
        } else if (AuthRepository.ROLE_USER.equals(user.role)) {
        openCleared(activity, UserHomeActivity.class);

    // Trở về đăng nhập nếu vai trò không hợp lệ.
        } else {
        openLogin(activity);
        }
    }

    private static void openCleared(Activity activity, Class<? extends Activity> destination) {
        Intent intent = new Intent(activity, destination);

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);// Xóa lịch sử màn hình để nút quay lại không mở phiên trước
        activity.startActivity(intent);
        activity.finish();
    }
}
