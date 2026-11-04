package com.example.librarymanagement.ui.reader;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.URLSpan;
import android.view.View;
import android.widget.Toast;

import androidx.core.widget.NestedScrollView;
import androidx.core.view.WindowCompat;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.ReadingProgress;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.LibraryRepository;
import com.example.librarymanagement.data.repository.ReaderContentRepository;
import com.example.librarymanagement.databinding.ActivityReaderBinding;
import com.example.librarymanagement.domain.ReaderEligibility;
import com.example.librarymanagement.domain.ReaderPreferences;
import com.example.librarymanagement.ui.UiUtils;
import com.example.librarymanagement.ui.user.UserProtectedActivity;

public final class ReaderActivity extends UserProtectedActivity {
    private static final String EXTRA_BOOK_ID = "book_id";
    private static final long SAVE_DELAY_MS = 750L;

    private ActivityReaderBinding binding;
    private ReaderPreferences preferences;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable delayedSave = this::saveProgress;
    private long bookId;
    private Book book;
    private int currentOffset;
    private double currentPercent;
    private boolean contentReady;

    public static Intent createIntent(Context context, long bookId) {
        Intent intent = new Intent(context, ReaderActivity.class);
        intent.putExtra(EXTRA_BOOK_ID, bookId);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReaderBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsWithBottomInset(
                this, binding.getRoot(), binding.navigationBarInset);
        preferences = new ReaderPreferences(this);
        bookId = getIntent().getLongExtra(EXTRA_BOOK_ID, 0L);
        binding.backButton.setOnClickListener(view -> finish());
        binding.retryButton.setOnClickListener(view -> loadSession());
        binding.decreaseFontButton.setOnClickListener(view -> changeFontSize(-2f));
        binding.increaseFontButton.setOnClickListener(view -> changeFontSize(2f));
        binding.themeButton.setOnClickListener(view -> toggleTheme());
        binding.readerScroll.setOnScrollChangeListener(
                (NestedScrollView.OnScrollChangeListener)
                        (scrollView, scrollX, scrollY, oldScrollX, oldScrollY) ->
                                onReaderScrolled());
        applyReaderPreferences();
    }

    @Override
    protected void onUserAuthorized(User user) {
        loadSession();
    }

    private void loadSession() {
        showLoading(true);
        contentReady = false;
        application().libraryRepository().getReaderSession(bookId, result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess()) {
                showError(result.error == LibraryRepository.LibraryError.BOOK_NOT_IN_LIBRARY
                        ? R.string.reader_requires_library : R.string.ebook_not_available);
                return;
            }
            book = result.value.book;
            binding.bookTitle.setText(book.title);
            loadContent(result.value.progress);
        });
    }

    private void loadContent(ReadingProgress savedProgress) {
        application().readerContentRepository().load(book, result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess()) {
                showError(contentErrorMessage(result.error));
                return;
            }
            CharSequence display = ReaderEligibility.FORMAT_HTML.equalsIgnoreCase(
                    result.value.format) ? safeHtml(result.value.content) : result.value.content;
            binding.readerText.setText(display);
            showLoading(false);
            contentReady = true;
            int savedOffset = parseLocator(savedProgress == null ? null : savedProgress.locator);
            binding.readerText.post(() -> restoreOffset(savedOffset));
        });
    }

    private static CharSequence safeHtml(String source) {
        SpannableStringBuilder text = new SpannableStringBuilder(Html.fromHtml(
                source, Html.FROM_HTML_MODE_COMPACT, null, null));
        removeSpans(text, ForegroundColorSpan.class);
        removeSpans(text, BackgroundColorSpan.class);
        removeSpans(text, AbsoluteSizeSpan.class);
        removeSpans(text, RelativeSizeSpan.class);
        removeSpans(text, URLSpan.class);
        return text;
    }

    private static <T> void removeSpans(Spannable text, Class<T> type) {
        for (T span : text.getSpans(0, text.length(), type)) text.removeSpan(span);
    }

    private void onReaderScrolled() {
        if (!contentReady) return;
        calculateProgress();
        handler.removeCallbacks(delayedSave);
        handler.postDelayed(delayedSave, SAVE_DELAY_MS);
    }

    private void calculateProgress() {
        Layout layout = binding.readerText.getLayout();
        int textLength = binding.readerText.length();
        if (layout == null || textLength == 0) return;
        int maximumScroll = Math.max(0,
                binding.readerText.getHeight() - binding.readerScroll.getHeight());
        if (maximumScroll == 0) {
            currentOffset = Math.max(0, Math.min(textLength, currentOffset));
            currentPercent = currentOffset * 100d / textLength;
        } else if (binding.readerScroll.getScrollY() >= maximumScroll - 2) {
            currentOffset = textLength;
            currentPercent = 100d;
        } else {
            int line = layout.getLineForVertical(binding.readerScroll.getScrollY());
            currentOffset = Math.max(0, Math.min(textLength, layout.getLineStart(line)));
            currentPercent = textLength <= 1 ? 0d
                    : Math.min(100d, currentOffset * 100d / textLength);
        }
        binding.progressText.setText(getString(
                R.string.reading_progress_short, (int) Math.round(currentPercent)));
    }

    private void restoreOffset(int offset) {
        Layout layout = binding.readerText.getLayout();
        int length = binding.readerText.length();
        if (layout == null || length == 0) return;
        currentOffset = Math.max(0, Math.min(length, offset));
        int line = layout.getLineForOffset(Math.min(currentOffset, Math.max(0, length - 1)));
        binding.readerScroll.scrollTo(0, layout.getLineTop(line));
        calculateProgress();
    }

    private void saveProgress() {
        if (!contentReady || book == null) return;
        calculateProgress();
        application().libraryRepository().saveReadingProgress(
                bookId, "char:" + currentOffset, currentPercent, result -> {
                    if (!result.isSuccess() && !isFinishing()) {
                        Toast.makeText(this, R.string.progress_save_error,
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void changeFontSize(float delta) {
        calculateProgress();
        float value = Math.max(ReaderPreferences.MIN_FONT_SIZE,
                Math.min(ReaderPreferences.MAX_FONT_SIZE,
                        preferences.fontSize() + delta));
        preferences.setFontSize(value);
        binding.readerText.setTextSize(value);
        binding.fontSizeText.setText(getString(R.string.font_size_value, (int) value));
        int offset = currentOffset;
        binding.readerText.post(() -> restoreOffset(offset));
    }

    private void toggleTheme() {
        preferences.setDarkMode(!preferences.darkMode());
        applyReaderPreferences();
    }

    private void applyReaderPreferences() {
        float fontSize = preferences.fontSize();
        binding.readerText.setTextSize(fontSize);
        binding.fontSizeText.setText(getString(R.string.font_size_value, (int) fontSize));
        boolean dark = preferences.darkMode();
        int background = getColor(dark
                ? R.color.reader_dark_background : R.color.reader_light_background);
        int surface = getColor(dark ? R.color.reader_dark_surface : R.color.surface_card);
        int text = getColor(dark ? R.color.reader_dark_text : R.color.reader_light_text);
        binding.getRoot().setBackgroundColor(background);
        binding.readerScroll.setBackgroundColor(background);
        binding.readerToolbar.setBackgroundColor(surface);
        binding.readerBottomContainer.setBackgroundColor(surface);
        binding.readerText.setTextColor(text);
        binding.bookTitle.setTextColor(text);
        binding.errorMessage.setTextColor(text);
        binding.backButton.setColorFilter(text);
        binding.errorIcon.setColorFilter(text);
        binding.fontSizeText.setTextColor(dark
                ? getColor(R.color.reader_dark_text) : getColor(R.color.text_secondary_light));
        binding.themeButton.setText(dark ? R.string.reader_theme_light : R.string.reader_theme_dark);
        WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .setAppearanceLightStatusBars(!dark);
        WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .setAppearanceLightNavigationBars(!dark);
    }

    private void showLoading(boolean loading) {
        binding.loading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.readerScroll.setVisibility(loading ? View.GONE : View.VISIBLE);
        binding.readerControls.setVisibility(loading ? View.GONE : View.VISIBLE);
        if (loading) binding.errorState.setVisibility(View.GONE);
    }

    private void showError(int message) {
        showLoading(false);
        binding.readerScroll.setVisibility(View.GONE);
        binding.readerControls.setVisibility(View.GONE);
        binding.errorMessage.setText(message);
        binding.errorState.setVisibility(View.VISIBLE);
    }

    private int contentErrorMessage(ReaderContentRepository.ContentError error) {
        if (error == null) return R.string.reader_load_error;
        switch (error) {
            case DNS: return R.string.reader_dns_error;
            case CONNECTION: return R.string.reader_connection_error;
            case CONNECT_TIMEOUT: return R.string.reader_connect_timeout;
            case READ_TIMEOUT: return R.string.reader_read_timeout;
            case SSL: return R.string.reader_ssl_error;
            case HTTP_FORBIDDEN: return R.string.reader_forbidden_error;
            case HTTP_RATE_LIMIT: return R.string.reader_rate_limit_error;
            case HTTP_SERVER_ERROR: return R.string.reader_server_error;
            case HTTP_ERROR: return R.string.reader_http_error;
            case INVALID_REDIRECT: return R.string.reader_invalid_redirect_error;
            case UNSAFE_REDIRECT: return R.string.reader_unsafe_redirect_error;
            case TOO_MANY_REDIRECTS: return R.string.reader_too_many_redirects_error;
            case REDIRECT_LOOP: return R.string.reader_redirect_loop_error;
            case TOO_LARGE: return R.string.reader_content_too_large;
            case INVALID_CONTENT_TYPE:
            case UNSUPPORTED_ENCODING: return R.string.reader_unsupported_content;
            case INVALID_URL: return R.string.reader_invalid_source;
            case NETWORK:
            case INVALID_RESPONSE:
            default: return R.string.reader_load_error;
        }
    }

    private static int parseLocator(String locator) {
        if (locator == null || !locator.startsWith("char:")) return 0;
        try {
            return Math.max(0, Integer.parseInt(locator.substring(5)));
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(delayedSave);
        saveProgress();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(delayedSave);
        super.onDestroy();
    }
}
