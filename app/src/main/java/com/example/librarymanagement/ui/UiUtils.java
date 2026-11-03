package com.example.librarymanagement.ui;

import android.app.Activity;
import android.view.View;
import android.widget.EditText;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public final class UiUtils {
    private UiUtils() {
    }

    public static void applySystemBars(Activity activity, View root) {
        WindowCompat.enableEdgeToEdge(activity.getWindow());
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(
                    Math.max(view.getPaddingLeft(), insets.left),
                    Math.max(view.getPaddingTop(), insets.top),
                    Math.max(view.getPaddingRight(), insets.right),
                    Math.max(view.getPaddingBottom(), insets.bottom));
            return windowInsets;
        });
    }

    public static String text(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }

    public static char[] password(EditText editText) {
        return text(editText).toCharArray();
    }
}
