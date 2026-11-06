package com.example.librarymanagement.ui.user;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.SearchHistory;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivitySearchBinding;
import com.example.librarymanagement.ui.UiUtils;

public final class SearchActivity extends UserProtectedActivity
        implements BookGridAdapter.Listener, SearchHistoryAdapter.Listener {
    public static final String EXTRA_QUERY = "query";
    private static final long SEARCH_DEBOUNCE_MS = 400L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ActivitySearchBinding binding;
    private BookGridAdapter bookAdapter;
    private SearchHistoryAdapter historyAdapter;
    private Runnable pendingSearch;
    private int searchGeneration;

    @Override
    protected void onUserAuthorized(User user) {
        // Repository calls still enforce the USER role for every operation.
    }

    public static Intent createIntent(Context context, String query) {
        Intent intent = new Intent(context, SearchActivity.class);
        intent.putExtra(EXTRA_QUERY, query == null ? "" : query);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsAndIme(this, binding.getRoot());

        bookAdapter = new BookGridAdapter(this);
        historyAdapter = new SearchHistoryAdapter(this);
        binding.resultGrid.setLayoutManager(new GridLayoutManager(
                this, UiUtils.bookGridSpanCount(this)));
        binding.resultGrid.setAdapter(bookAdapter);
        binding.historyList.setLayoutManager(new LinearLayoutManager(this));
        binding.historyList.setAdapter(historyAdapter);

        binding.backButton.setOnClickListener(view -> finish());
        binding.searchLayout.setEndIconVisible(false);
        binding.searchLayout.setEndIconOnClickListener(view -> binding.searchInput.setText(""));
        binding.clearHistoryButton.setOnClickListener(view -> clearHistory());
        binding.searchInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch(normalize(view.getText() == null ? "" : view.getText().toString()), true);
                hideKeyboard();
                return true;
            }
            return false;
        });
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence value, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) {
                onQueryChanged(value == null ? "" : value.toString());
            }
            @Override public void afterTextChanged(Editable value) { }
        });

        if (savedInstanceState == null) {
            String initialQuery = getIntent().getStringExtra(EXTRA_QUERY);
            binding.searchInput.setText(initialQuery == null ? "" : initialQuery);
            binding.searchInput.setSelection(binding.searchInput.length());
        } else {
            binding.getRoot().post(() -> onQueryChanged(normalizeCurrentQuery()));
        }
        binding.searchInput.requestFocus();
        binding.searchInput.postDelayed(() -> {
            if (binding == null || isFinishing() || isDestroyed()) return;
            InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            keyboard.showSoftInput(binding.searchInput, InputMethodManager.SHOW_IMPLICIT);
        }, 180L);
    }

    private void onQueryChanged(String rawQuery) {
        String query = normalize(rawQuery);
        binding.searchLayout.setEndIconVisible(!rawQuery.isEmpty());
        cancelPendingSearch();
        searchGeneration++;
        if (query.isEmpty()) {
            showHistory();
            return;
        }
        pendingSearch = () -> performSearch(query, false);
        handler.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
    }

    private void performSearch(String query, boolean saveHistory) {
        if (query.isEmpty()) {
            showHistory();
            return;
        }
        cancelPendingSearch();
        int generation = ++searchGeneration;
        showSearchLoading();
        if (saveHistory) {
            application().libraryRepository().saveSearchHistory(query, ignored -> { });
        }
        application().libraryRepository().searchPublished(query, result -> {
            if (isFinishing() || isDestroyed() || generation != searchGeneration) return;
            binding.progress.setVisibility(View.GONE);
            if (!result.isSuccess()) {
                binding.resultGrid.setVisibility(View.GONE);
                showMessage(R.string.catalog_load_error);
                return;
            }
            bookAdapter.submit(result.value.books, result.value.favoriteIds);
            boolean empty = result.value.books.isEmpty();
            binding.resultGrid.setVisibility(empty ? View.GONE : View.VISIBLE);
            if (empty) showMessage(R.string.no_search_results);
            else binding.emptyMessage.setVisibility(View.GONE);
        });
    }

    private void showHistory() {
        binding.resultGrid.setVisibility(View.GONE);
        binding.progress.setVisibility(View.GONE);
        binding.emptyMessage.setVisibility(View.GONE);
        binding.historyHeader.setVisibility(View.VISIBLE);
        binding.historyList.setVisibility(View.VISIBLE);
        application().libraryRepository().listSearchHistory(result -> {
            if (isFinishing() || isDestroyed() || !normalizeCurrentQuery().isEmpty()) return;
            if (!result.isSuccess()) {
                binding.historyHeader.setVisibility(View.GONE);
                binding.historyList.setVisibility(View.GONE);
                showMessage(R.string.search_history_load_error);
                return;
            }
            historyAdapter.submit(result.value);
            binding.clearHistoryButton.setVisibility(result.value.isEmpty() ? View.GONE : View.VISIBLE);
            if (result.value.isEmpty()) showMessage(R.string.search_history_empty);
        });
    }

    private void showSearchLoading() {
        binding.historyHeader.setVisibility(View.GONE);
        binding.historyList.setVisibility(View.GONE);
        binding.resultGrid.setVisibility(View.GONE);
        binding.emptyMessage.setVisibility(View.GONE);
        binding.progress.setVisibility(View.VISIBLE);
    }

    private void showMessage(int stringId) {
        binding.emptyMessage.setText(stringId);
        binding.emptyMessage.setVisibility(View.VISIBLE);
    }

    private void clearHistory() {
        application().libraryRepository().clearSearchHistory(result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_database, Toast.LENGTH_LONG).show();
            } else if (normalizeCurrentQuery().isEmpty()) {
                showHistory();
            }
        });
    }

    @Override
    public void onSearch(SearchHistory item) {
        binding.searchInput.setText(item.keyword);
        binding.searchInput.setSelection(binding.searchInput.length());
        performSearch(item.keyword, true);
    }

    @Override
    public void onDelete(SearchHistory item) {
        application().libraryRepository().deleteSearchHistory(item.keyword, result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_database, Toast.LENGTH_LONG).show();
            } else if (normalizeCurrentQuery().isEmpty()) {
                showHistory();
            }
        });
    }

    @Override
    public void onOpenBook(Book book) {
        String query = normalizeCurrentQuery();
        if (!query.isEmpty()) application().libraryRepository().saveSearchHistory(query, ignored -> { });
        Intent intent = new Intent(this, BookDetailActivity.class);
        intent.putExtra(BookDetailActivity.EXTRA_BOOK_ID, book.id);
        startActivity(intent);
    }

    @Override
    public void onToggleFavorite(Book book) {
        application().libraryRepository().toggleFavorite(book.id, result -> {
            if (isFinishing() || isDestroyed()) return;
            if (result.isSuccess()) bookAdapter.setFavorite(book.id, result.value);
            else Toast.makeText(this, R.string.error_database, Toast.LENGTH_LONG).show();
        });
    }

    private void cancelPendingSearch() {
        if (pendingSearch != null) handler.removeCallbacks(pendingSearch);
        pendingSearch = null;
    }

    private String normalizeCurrentQuery() {
        return normalize(binding.searchInput.getText() == null
                ? "" : binding.searchInput.getText().toString());
    }

    private static String normalize(String query) {
        return query == null ? "" : query.trim().replaceAll("\\s+", " ");
    }

    private void hideKeyboard() {
        InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        keyboard.hideSoftInputFromWindow(binding.searchInput.getWindowToken(), 0);
    }

    @Override
    protected void onDestroy() {
        cancelPendingSearch();
        binding = null;
        super.onDestroy();
    }
}
