package com.example.librarymanagement.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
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
        applySystemBarAppearance(activity, root);
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(
                    initialLeft + insets.left,
                    initialTop + insets.top,
                    initialRight + insets.right,
                    initialBottom + insets.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public static void applySystemBarsWithBottomInset(Activity activity, View root,
                                                       View bottomInsetView) {
        WindowCompat.enableEdgeToEdge(activity.getWindow());
        applySystemBarAppearance(activity, root);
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

    private static void applySystemBarAppearance(Activity activity, View root) {
        boolean darkMode = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowCompat.getInsetsController(activity.getWindow(), root)
                .setAppearanceLightStatusBars(!darkMode);
        WindowCompat.getInsetsController(activity.getWindow(), root)
                .setAppearanceLightNavigationBars(!darkMode);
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
