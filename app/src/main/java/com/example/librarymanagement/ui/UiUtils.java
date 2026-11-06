package com.example.librarymanagement.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.core.widget.NestedScrollView;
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

    public static void applySystemBarsAndIme(Activity activity, NestedScrollView root) {
        WindowCompat.enableEdgeToEdge(activity.getWindow());
        applySystemBarAppearance(activity, root);
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            view.setPadding(
                    initialLeft + systemBars.left,
                    initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + bottomInset);
            if (windowInsets.isVisible(WindowInsetsCompat.Type.ime())) {
                View focused = activity.getCurrentFocus();
                if (focused != null) root.post(() -> scrollDescendantIntoView(root, focused));
            }
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public static void applySystemBarsAndIme(Activity activity, View root) {
        WindowCompat.enableEdgeToEdge(activity.getWindow());
        applySystemBarAppearance(activity, root);
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(initialLeft + systemBars.left, initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + Math.max(systemBars.bottom, ime.bottom));
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public static void keepVisibleOnFocus(NestedScrollView root, View... fields) {
        for (View field : fields) {
            field.setOnFocusChangeListener((view, hasFocus) -> {
                if (hasFocus) root.postDelayed(
                        () -> scrollDescendantIntoView(root, view), 180L);
            });
        }
    }

    private static void scrollDescendantIntoView(NestedScrollView root, View descendant) {
        if (!descendant.isAttachedToWindow()) return;
        Rect target = new Rect();
        descendant.getDrawingRect(target);
        int extraSpace = Math.round(24f * root.getResources().getDisplayMetrics().density);
        target.bottom += extraSpace;
        descendant.requestRectangleOnScreen(target, true);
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
        Configuration configuration = context.getResources().getConfiguration();
        int availableWidthDp = Math.max(0, configuration.screenWidthDp - 12);
        int minimumCardWidthDp = configuration.fontScale >= 1.25f ? 164 : 152;
        return Math.max(1, availableWidthDp / minimumCardWidthDp);
    }
}
