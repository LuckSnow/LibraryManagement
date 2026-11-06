package com.example.librarymanagement.ui.reader;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.view.WindowCompat;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.ReadingProgress;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.LibraryRepository;
import com.example.librarymanagement.data.repository.ReaderContentRepository;
import com.example.librarymanagement.data.repository.ReaderContentRepository.Chapter;
import com.example.librarymanagement.data.repository.ReaderContentRepository.EpubDocument;
import com.example.librarymanagement.data.repository.ReaderContentRepository.ResourcePayload;
import com.example.librarymanagement.data.repository.ReaderContentRepository.TocItem;
import com.example.librarymanagement.databinding.ActivityReaderBinding;
import com.example.librarymanagement.domain.ReaderPreferences;
import com.example.librarymanagement.ui.UiUtils;
import com.example.librarymanagement.ui.user.UserProtectedActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReaderActivity extends UserProtectedActivity {
    private static final String EXTRA_BOOK_ID = "book_id";
    private static final String CONTENT_HOST = "booknest.local";
    private static final long SAVE_DELAY_MS = 750L;
    private static final Pattern VIEWPORT_META = Pattern.compile(
            "(?is)<meta\\b[^>]*\\bname\\s*=\\s*[\"']viewport[\"'][^>]*?/?>");
    private static final String RESPONSIVE_VIEWPORT =
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />";

    private ActivityReaderBinding binding;
    private ReaderPreferences preferences;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable delayedSave = this::saveProgress;
    private long bookId;
    private Book book;
    private EpubDocument document;
    private int currentChapter;
    private double currentChapterRatio;
    private double restoreRatio;
    private double currentPercent;
    private String pendingFragment;
    private boolean restoreFromFragment;
    private boolean contentReady;

    public static Intent createIntent(Context context, long bookId) {
        Intent intent = new Intent(context, ReaderActivity.class);
        intent.putExtra(EXTRA_BOOK_ID, bookId);
        return intent;
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReaderBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsWithBottomInset(
                this, binding.getRoot(), binding.navigationBarInset);
        preferences = new ReaderPreferences(this);
        bookId = getIntent().getLongExtra(EXTRA_BOOK_ID, 0L);

        WebSettings settings = binding.readerWebView.getSettings();
        settings.setJavaScriptEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setDomStorageEnabled(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        binding.readerWebView.setWebViewClient(new EpubWebViewClient());
        binding.readerWebView.setOnScrollChangeListener(
                (View.OnScrollChangeListener) (view, x, y, oldX, oldY) -> onReaderScrolled());

        binding.backButton.setOnClickListener(view -> finish());
        binding.retryButton.setOnClickListener(view -> loadSession());
        binding.decreaseFontButton.setOnClickListener(view -> changeFontSize(-2f));
        binding.increaseFontButton.setOnClickListener(view -> changeFontSize(2f));
        binding.themeButton.setOnClickListener(view -> toggleTheme());
        binding.previousChapterButton.setOnClickListener(view -> changeChapter(-1));
        binding.nextChapterButton.setOnClickListener(view -> changeChapter(1));
        binding.tocButton.setOnClickListener(view -> showTableOfContents());
        applyReaderPreferences(false);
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
            document = result.value;
            EpubLocator locator = parseLocator(savedProgress == null
                    ? null : savedProgress.locator, document.chapterCount());
            currentChapter = locator.chapter;
            restoreRatio = locator.ratio;
            renderCurrentChapter();
        });
    }

    private void renderCurrentChapter() {
        if (document == null) return;
        contentReady = false;
        showLoading(true);
        try {
            Chapter chapter = document.chapter(currentChapter);
            String baseUrl = "https://" + CONTENT_HOST + "/" + chapter.href;
            restoreFromFragment = pendingFragment != null && !pendingFragment.trim().isEmpty();
            if (restoreFromFragment) {
                baseUrl += "#" + Uri.encode(pendingFragment);
            }
            pendingFragment = null;
            binding.readerWebView.loadDataWithBaseURL(baseUrl,
                    applyReadingStyle(chapter.xhtml), "application/xhtml+xml", "UTF-8", null);
            updateChapterButtons();
        } catch (IOException failure) {
            showError(R.string.reader_invalid_epub_error);
        }
    }

    private String applyReadingStyle(String xhtml) {
        boolean dark = preferences.darkMode();
        String background = colorToCss(getColor(dark
                ? R.color.reader_dark_background : R.color.reader_light_background));
        String foreground = colorToCss(getColor(dark
                ? R.color.reader_dark_text : R.color.reader_light_text));
        String link = colorToCss(getColor(R.color.primary_strong));
        float fontSize = preferences.fontSize();
        String darkOverrides = dark
                ? "p,div,section,article,aside,header,footer,li,blockquote,h1,h2,h3,h4,h5,h6,"
                + "td,th,dt,dd,figcaption{color:" + foreground
                + "!important;background-color:transparent!important;}"
                : "";
        String style = String.format(Locale.US,
                "<style id=\"booknest-reader\">"
                        + "html{width:100%%!important;max-width:100%%!important;"
                        + "overflow-x:hidden!important;-webkit-text-size-adjust:100%%;}"
                        + "html,body{background:%s!important;color:%s!important;}"
                        + "*,*::before,*::after{box-sizing:border-box;}"
                        + "body{width:auto!important;min-width:0!important;max-width:100%%!important;"
                        + "overflow-x:hidden!important;overflow-wrap:anywhere;word-wrap:break-word;"
                        + "font-size:%.2fpx!important;line-height:1.65!important;"
                        + "padding:12px 16px 28px!important;margin:0!important;}"
                        + "section,article,aside,header,footer,div,p,blockquote,figure{"
                        + "max-width:100%%!important;}"
                        + "p,li,blockquote,dd,dt,figcaption,td,th{overflow-wrap:anywhere;"
                        + "word-break:normal;font-size:1em!important;line-height:1.65!important;}"
                        + "img,svg,video,canvas{max-width:100%%!important;height:auto!important;"
                        + "object-fit:contain;}"
                        + "@media (max-width:480px){"
                        + "p.nind>.letra{float:none!important;clear:both!important;"
                        + "display:block!important;width:fit-content!important;"
                        + "max-width:100%%!important;margin:.25em auto .75em!important;"
                        + "font-size:inherit!important;line-height:1!important;}"
                        + "p.nind>.letra>img{float:none!important;display:block!important;"
                        + "width:auto!important;max-width:100%%!important;height:auto!important;"
                        + "margin:0 auto!important;}}"
                        + "figure{max-width:100%%!important;margin-left:auto!important;"
                        + "margin-right:auto!important;}"
                        + "iframe,object,embed{max-width:100%%!important;}"
                        + "table,pre{display:block;max-width:100%%!important;"
                        + "overflow-x:auto!important;-webkit-overflow-scrolling:touch;}"
                        + "math{max-width:100%%!important;}"
                        + "pre{white-space:pre;}a{color:%s!important;}%s</style>",
                background, foreground, fontSize, link, darkOverrides);
        String prepared = ensureResponsiveViewport(xhtml);
        String lower = prepared.toLowerCase(Locale.ROOT);
        int headEnd = lower.indexOf("</head>");
        if (headEnd >= 0) {
            return prepared.substring(0, headEnd) + style + prepared.substring(headEnd);
        }
        int bodyStart = lower.indexOf("<body");
        int bodyOpenEnd = bodyStart < 0 ? -1 : lower.indexOf('>', bodyStart);
        return bodyOpenEnd >= 0
                ? prepared.substring(0, bodyOpenEnd + 1) + style
                + prepared.substring(bodyOpenEnd + 1)
                : prepared;
    }

    private static String ensureResponsiveViewport(String xhtml) {
        Matcher viewport = VIEWPORT_META.matcher(xhtml);
        if (viewport.find()) {
            return viewport.replaceFirst(Matcher.quoteReplacement(RESPONSIVE_VIEWPORT));
        }
        String lower = xhtml.toLowerCase(Locale.ROOT);
        int headStart = lower.indexOf("<head");
        int headOpenEnd = headStart < 0 ? -1 : lower.indexOf('>', headStart);
        if (headOpenEnd < 0) return xhtml;
        return xhtml.substring(0, headOpenEnd + 1) + RESPONSIVE_VIEWPORT
                + xhtml.substring(headOpenEnd + 1);
    }

    private void changeChapter(int delta) {
        if (!contentReady || document == null) return;
        int target = currentChapter + delta;
        if (target < 0 || target >= document.chapterCount()) return;
        saveProgress();
        currentChapter = target;
        restoreRatio = 0d;
        renderCurrentChapter();
    }

    private void showTableOfContents() {
        if (document == null) return;
        List<TocItem> items = document.toc();
        if (items.isEmpty()) {
            Toast.makeText(this, R.string.reader_toc_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence[] labels = new CharSequence[items.size()];
        for (int i = 0; i < items.size(); i++) {
            TocItem item = items.get(i);
            StringBuilder label = new StringBuilder();
            for (int depth = 0; depth < Math.min(item.depth, 3); depth++) label.append("   ");
            labels[i] = label.append(item.title.isEmpty()
                    ? getString(R.string.reader_chapter_number, item.chapterIndex + 1)
                    : item.title);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reader_toc)
                .setItems(labels, (dialog, index) -> {
                    saveProgress();
                    currentChapter = items.get(index).chapterIndex;
                    pendingFragment = items.get(index).fragmentId;
                    restoreRatio = 0d;
                    renderCurrentChapter();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void onReaderScrolled() {
        if (!contentReady) return;
        calculateProgress();
        handler.removeCallbacks(delayedSave);
        handler.postDelayed(delayedSave, SAVE_DELAY_MS);
    }

    private void calculateProgress() {
        if (document == null || document.chapterCount() == 0) return;
        int scrollRange = Math.max(0, Math.round(
                binding.readerWebView.getContentHeight() * binding.readerWebView.getScale())
                - binding.readerWebView.getHeight());
        currentChapterRatio = scrollRange == 0 ? 0d
                : Math.max(0d, Math.min(1d,
                (double) binding.readerWebView.getScrollY() / scrollRange));
        currentPercent = Math.min(100d,
                (currentChapter + currentChapterRatio) * 100d / document.chapterCount());
        binding.progressText.setText(getString(
                R.string.reading_progress_short, (int) Math.round(currentPercent)));
    }

    private void restorePosition() {
        int scrollRange = Math.max(0, Math.round(
                binding.readerWebView.getContentHeight() * binding.readerWebView.getScale())
                - binding.readerWebView.getHeight());
        binding.readerWebView.scrollTo(0, (int) Math.round(scrollRange * restoreRatio));
        currentChapterRatio = restoreRatio;
        restoreRatio = 0d;
        calculateProgress();
    }

    private void saveProgress() {
        if (!contentReady || book == null || document == null) return;
        calculateProgress();
        String locator = String.format(Locale.US, "epub:%d:%.6f",
                currentChapter, currentChapterRatio);
        application().libraryRepository().saveReadingProgress(
                bookId, locator, currentPercent, result -> {
                    if (!result.isSuccess() && !isFinishing()) {
                        Toast.makeText(this, R.string.progress_save_error,
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void changeFontSize(float delta) {
        if (contentReady) calculateProgress();
        float value = Math.max(ReaderPreferences.MIN_FONT_SIZE,
                Math.min(ReaderPreferences.MAX_FONT_SIZE, preferences.fontSize() + delta));
        preferences.setFontSize(value);
        restoreRatio = currentChapterRatio;
        applyReaderPreferences(document != null);
    }

    private void toggleTheme() {
        if (contentReady) calculateProgress();
        preferences.setDarkMode(!preferences.darkMode());
        restoreRatio = currentChapterRatio;
        applyReaderPreferences(document != null);
    }

    private void applyReaderPreferences(boolean reloadChapter) {
        binding.fontSizeText.setText(getString(
                R.string.font_size_value, (int) preferences.fontSize()));
        boolean dark = preferences.darkMode();
        int background = getColor(dark
                ? R.color.reader_dark_background : R.color.reader_light_background);
        int surface = getColor(dark ? R.color.reader_dark_surface : R.color.surface_card);
        int text = getColor(dark ? R.color.reader_dark_text : R.color.reader_light_text);
        binding.getRoot().setBackgroundColor(background);
        binding.readerWebView.setBackgroundColor(background);
        binding.readerToolbar.setBackgroundColor(surface);
        binding.readerBottomContainer.setBackgroundColor(surface);
        binding.errorState.setBackgroundColor(surface);
        binding.controlsDivider.setBackgroundColor(Color.argb(
                48, Color.red(text), Color.green(text), Color.blue(text)));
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
        if (reloadChapter) renderCurrentChapter();
    }

    private void updateChapterButtons() {
        boolean hasDocument = document != null;
        binding.previousChapterButton.setEnabled(hasDocument && currentChapter > 0);
        binding.nextChapterButton.setEnabled(hasDocument
                && currentChapter + 1 < document.chapterCount());
        binding.tocButton.setEnabled(hasDocument);
    }

    private void showLoading(boolean loading) {
        binding.loading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.readerWebView.setVisibility(loading ? View.INVISIBLE : View.VISIBLE);
        binding.chapterControls.setVisibility(loading ? View.GONE : View.VISIBLE);
        binding.controlsDivider.setVisibility(loading ? View.GONE : View.VISIBLE);
        binding.readerControls.setVisibility(loading ? View.GONE : View.VISIBLE);
        if (loading) binding.errorState.setVisibility(View.GONE);
    }

    private void showError(int message) {
        showLoading(false);
        binding.readerWebView.setVisibility(View.GONE);
        binding.chapterControls.setVisibility(View.GONE);
        binding.controlsDivider.setVisibility(View.GONE);
        binding.readerControls.setVisibility(View.GONE);
        binding.errorMessage.setText(message);
        binding.errorState.setVisibility(View.VISIBLE);
    }

    private int contentErrorMessage(ReaderContentRepository.ContentError error) {
        if (error == null) return R.string.reader_load_error;
        switch (error) {
            case WIFI_REQUIRED: return R.string.reader_wifi_required;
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
            case INVALID_CONTENT_TYPE: return R.string.reader_unsupported_content;
            case INVALID_EPUB: return R.string.reader_invalid_epub_error;
            case CACHE_ERROR: return R.string.reader_cache_error;
            case INVALID_URL: return R.string.reader_invalid_source;
            case NETWORK:
            default: return R.string.reader_load_error;
        }
    }

    private static EpubLocator parseLocator(String locator, int chapterCount) {
        if (locator == null || !locator.startsWith("epub:")) return new EpubLocator(0, 0d);
        String[] parts = locator.split(":", 3);
        if (parts.length != 3) return new EpubLocator(0, 0d);
        try {
            int chapter = Math.max(0, Math.min(chapterCount - 1, Integer.parseInt(parts[1])));
            double ratio = Math.max(0d, Math.min(1d, Double.parseDouble(parts[2])));
            return new EpubLocator(chapter, ratio);
        } catch (NumberFormatException invalid) {
            return new EpubLocator(0, 0d);
        }
    }

    private static String colorToCss(int color) {
        return String.format(Locale.US, "#%02X%02X%02X",
                Color.red(color), Color.green(color), Color.blue(color));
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
        binding.readerWebView.stopLoading();
        binding.readerWebView.setWebViewClient(null);
        binding.readerWebView.destroy();
        super.onDestroy();
    }

    private final class EpubWebViewClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view,
                                                          WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (!CONTENT_HOST.equalsIgnoreCase(uri.getHost()) || document == null) {
                return blockedResponse();
            }
            ResourcePayload resource = document.resource(uri.getPath());
            if (resource == null) return blockedResponse();
            String encoding = resource.encoding == null ? "UTF-8" : resource.encoding;
            return new WebResourceResponse(resource.mimeType, encoding,
                    new ByteArrayInputStream(resource.data));
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            return !CONTENT_HOST.equalsIgnoreCase(uri.getHost())
                    || uri.getFragment() == null;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            if (document == null || isFinishing() || isDestroyed()) return;
            contentReady = true;
            showLoading(false);
            updateChapterButtons();
            view.post(() -> {
                if (restoreFromFragment) {
                    restoreFromFragment = false;
                    calculateProgress();
                } else {
                    restorePosition();
                }
            });
        }

        private WebResourceResponse blockedResponse() {
            return new WebResourceResponse("text/plain", "UTF-8",
                    new ByteArrayInputStream(new byte[0]));
        }
    }

    private static final class EpubLocator {
        final int chapter;
        final double ratio;

        EpubLocator(int chapter, double ratio) {
            this.chapter = chapter;
            this.ratio = ratio;
        }
    }
}
