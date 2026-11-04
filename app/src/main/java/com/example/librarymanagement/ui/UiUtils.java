package com.example.librarymanagement.ui;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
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

    public static void applySystemBarsWithBottomInset(Activity activity, View root,
                                                       View bottomInsetView) {
        WindowCompat.enableEdgeToEdge(activity.getWindow());
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(initialLeft + systemBars.left, initialTop + systemBars.top,
                    initialRight + systemBars.right, 0);
            ViewGroup.LayoutParams params = bottomInsetView.getLayoutParams();
            if (params.height != systemBars.bottom) {
                params.height = systemBars.bottom;
                bottomInsetView.setLayoutParams(params);
            }
            return new WindowInsetsCompat.Builder(windowInsets)
                    .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.NONE)
                    .build();
        });
        ViewCompat.requestApplyInsets(root);
    }

    public static String text(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }

    public static char[] password(EditText editText) {
        return text(editText).toCharArray();
    }

    public static int bookGridSpanCount(Context context) {
        int availableWidthDp = Math.max(0,
                context.getResources().getConfiguration().screenWidthDp - 20);
        return availableWidthDp >= 296 ? 2 : 1;
    }
}
