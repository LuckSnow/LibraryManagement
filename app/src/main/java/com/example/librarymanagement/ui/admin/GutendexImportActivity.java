package com.example.librarymanagement.ui.admin;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.remote.dto.GutendexBookDto;
import com.example.librarymanagement.data.repository.GutendexRepository;
import com.example.librarymanagement.data.repository.GutendexRepository.EbookSource;
import com.example.librarymanagement.databinding.ActivityGutendexImportBinding;
import com.example.librarymanagement.databinding.DialogGutendexPreviewBinding;
import com.example.librarymanagement.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class GutendexImportActivity extends AdminProtectedActivity
        implements GutendexBookAdapter.Listener {
    private static final String STATE_QUERY = "query";
    private static final long SEARCH_DEBOUNCE_MS = 400L;
    private static final int RECOMMENDATION_BATCH_SIZE = 5;
    private static final int LOAD_MORE_THRESHOLD = 3;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private final List<GutendexBookDto> recommendationPool = new ArrayList<>();
    private final Set<Long> recommendationImportedIds = new HashSet<>();

    private ActivityGutendexImportBinding binding;
    private GutendexBookAdapter adapter;
    private LinearLayoutManager layoutManager;
    private Runnable pendingSearch;
    private String currentQuery = "";
    private int nextPage = -1;
    private int visibleRecommendationCount;
    private boolean hasNextPage;
    private boolean requestInFlight;
    private boolean previewLoading;
    private boolean screenInitialized;
    private long requestGeneration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGutendexImportBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());

        adapter = new GutendexBookAdapter(this);
        layoutManager = new LinearLayoutManager(this);
        binding.resultList.setLayoutManager(layoutManager);
        binding.resultList.setAdapter(adapter);
        binding.resultList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                if (dy <= 0 || requestInFlight || adapter.isEmpty()) return;
                int lastVisible = layoutManager.findLastVisibleItemPosition();
                if (lastVisible < adapter.getItemCount() - LOAD_MORE_THRESHOLD) return;
                if (isSearchMode()) loadMoreSearchResults();
                else revealNextRecommendationBatch();
            }
        });

        binding.backButton.setOnClickListener(view -> finish());
        binding.retryButton.setOnClickListener(view -> retryCurrentMode());
        binding.swipeRefresh.setColorSchemeResources(R.color.primary);
        binding.swipeRefresh.setOnRefreshListener(() -> {
            if (isSearchMode()) binding.swipeRefresh.setRefreshing(false);
            else refreshRecommendations();
        });

        if (savedInstanceState != null) {
            currentQuery = normalizeQuery(savedInstanceState.getString(STATE_QUERY, ""));
            binding.queryInput.setText(currentQuery);
        }
        binding.queryInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable text) {
                if (!screenInitialized) return;
                scheduleForQuery(normalizeQuery(text.toString()));
            }
        });
        showInitialState();
    }

    @Override
    protected void onAdminAuthorized(User admin) {
        if (screenInitialized) return;
        screenInitialized = true;
        if (currentQuery.isEmpty()) loadCachedRecommendations();
        else startSearchImmediately(currentQuery);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_QUERY, currentQuery);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (pendingSearch != null) searchHandler.removeCallbacks(pendingSearch);
        super.onDestroy();
    }

    private void scheduleForQuery(String query) {
        if (query.equals(currentQuery)) return;
        if (pendingSearch != null) searchHandler.removeCallbacks(pendingSearch);
        requestGeneration++;
        requestInFlight = false;
        binding.swipeRefresh.setRefreshing(false);
        adapter.hideFooter();
        currentQuery = query;
        if (query.isEmpty()) {
            binding.swipeRefresh.setEnabled(true);
            showRecommendationsOrLoadCache();
            return;
        }
        requestInFlight = true;
        binding.swipeRefresh.setEnabled(false);
        binding.catalogTitle.setText(R.string.gutendex_search_results_title);
        adapter.replace(null, null);
        showInitialLoading(true);
        long generation = requestGeneration;
        pendingSearch = () -> startSearch(query, generation);
        searchHandler.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
    }

    private void startSearchImmediately(String query) {
        requestGeneration++;
        startSearch(query, requestGeneration);
    }

    private void startSearch(String query, long generation) {
        if (generation != requestGeneration || !query.equals(currentQuery)) return;
        requestInFlight = true;
        nextPage = -1;
        hasNextPage = false;
        binding.catalogTitle.setText(R.string.gutendex_search_results_title);
        adapter.replace(null, null);
        showInitialLoading(true);
        application().gutendexRepository().search(query, 1, result -> {
            if (isFinishing() || isDestroyed() || generation != requestGeneration) return;
            requestInFlight = false;
            showInitialLoading(false);
            if (!result.isSuccess()) {
                showError(result.error);
                return;
            }
            GutendexRepository.SearchPage page = result.value;
            adapter.replace(page.books, page.importedIds);
            nextPage = page.nextPageNumber;
            hasNextPage = hasNext(page);
            showCatalogState();
        });
    }

    private void loadMoreSearchResults() {
        if (!isSearchMode() || requestInFlight || !hasNextPage || nextPage <= 0) return;
        int requestedPage = nextPage;
        long generation = requestGeneration;
        requestInFlight = true;
        adapter.showLoadingFooter();
        application().gutendexRepository().search(currentQuery, requestedPage, result -> {
            if (isFinishing() || isDestroyed() || generation != requestGeneration) return;
            requestInFlight = false;
            adapter.hideFooter();
            if (!result.isSuccess()) {
                adapter.showErrorFooter(GutendexErrorMessages.forError(result.error));
                return;
            }
            GutendexRepository.SearchPage page = result.value;
            adapter.append(page.books, page.importedIds);
            nextPage = page.nextPageNumber;
            hasNextPage = hasNext(page);
        });
    }

    private void loadCachedRecommendations() {
        requestGeneration++;
        long generation = requestGeneration;
        requestInFlight = true;
        binding.catalogTitle.setText(R.string.gutendex_catalog_title);
        showInitialLoading(true);
        application().gutendexRepository().loadRecommendations(result -> {
            if (isFinishing() || isDestroyed() || generation != requestGeneration) return;
            requestInFlight = false;
            showInitialLoading(false);
            if (!result.isSuccess() || result.value.books.isEmpty()) {
                refreshRecommendations();
                return;
            }
            applyRecommendations(result.value, false);
        });
    }

    private void refreshRecommendations() {
        if (isSearchMode() || requestInFlight) {
            binding.swipeRefresh.setRefreshing(false);
            return;
        }
        requestGeneration++;
        long generation = requestGeneration;
        requestInFlight = true;
        boolean hasCachedData = !recommendationPool.isEmpty();
        if (hasCachedData) binding.swipeRefresh.setRefreshing(true);
        else showInitialLoading(true);
        application().gutendexRepository().refreshRecommendations(result -> {
            if (isFinishing() || isDestroyed() || generation != requestGeneration) return;
            requestInFlight = false;
            binding.swipeRefresh.setRefreshing(false);
            showInitialLoading(false);
            if (!result.isSuccess()) {
                if (hasCachedData) {
                    showRecommendations();
                    Snackbar.make(binding.getRoot(),
                                    GutendexErrorMessages.forError(result.error),
                                    Snackbar.LENGTH_LONG)
                            .setAction(R.string.retry, view -> refreshRecommendations())
                            .show();
                } else {
                    showError(result.error);
                }
                return;
            }
            applyRecommendations(result.value, true);
        });
    }

    private void applyRecommendations(GutendexRepository.RecommendationSet data,
                                      boolean scrollToTop) {
        recommendationPool.clear();
        recommendationPool.addAll(data.books);
        recommendationImportedIds.clear();
        recommendationImportedIds.addAll(data.importedIds);
        visibleRecommendationCount = 0;
        adapter.replace(null, recommendationImportedIds);
        revealNextRecommendationBatch();
        if (scrollToTop && !adapter.isEmpty()) binding.resultList.scrollToPosition(0);
    }

    private void showRecommendationsOrLoadCache() {
        if (recommendationPool.isEmpty()) {
            loadCachedRecommendations();
            return;
        }
        showRecommendations();
    }

    private void showRecommendations() {
        binding.catalogTitle.setText(R.string.gutendex_catalog_title);
        nextPage = -1;
        hasNextPage = false;
        if (visibleRecommendationCount <= 0) {
            adapter.replace(null, recommendationImportedIds);
            revealNextRecommendationBatch();
        } else {
            int end = Math.min(visibleRecommendationCount, recommendationPool.size());
            adapter.replace(recommendationPool.subList(0, end), recommendationImportedIds);
            showCatalogState();
        }
    }

    private void revealNextRecommendationBatch() {
        if (isSearchMode() || visibleRecommendationCount >= recommendationPool.size()) return;
        int start = visibleRecommendationCount;
        int end = Math.min(start + RECOMMENDATION_BATCH_SIZE, recommendationPool.size());
        adapter.append(recommendationPool.subList(start, end), recommendationImportedIds);
        visibleRecommendationCount = end;
        showCatalogState();
    }

    private void retryCurrentMode() {
        if (isSearchMode()) startSearchImmediately(currentQuery);
        else refreshRecommendations();
    }

    @Override
    public void onRetryLoadMore() {
        loadMoreSearchResults();
    }

    @Override
    public void onImport(GutendexBookDto book) {
        onPreview(book);
    }

    @Override
    public void onPreview(GutendexBookDto book) {
        if (previewLoading) return;
        previewLoading = true;
        binding.progress.setVisibility(View.VISIBLE);
        application().gutendexRepository().getPreview(book, result -> {
            if (isFinishing() || isDestroyed()) return;
            previewLoading = false;
            binding.progress.setVisibility(View.GONE);
            if (!result.isSuccess()) {
                Toast.makeText(this, GutendexErrorMessages.forError(result.error),
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (result.value.alreadyImported) {
                recommendationImportedIds.add(result.value.book.id);
                adapter.markImported(result.value.book.id);
            }
            showPreview(result.value);
        });
    }

    private void showPreview(GutendexRepository.PreviewData data) {
        GutendexBookDto book = data.book;
        EbookSource source = data.ebookSource;
        DialogGutendexPreviewBinding preview = DialogGutendexPreviewBinding.inflate(
                getLayoutInflater());
        preview.bookTitle.setText(book.title);
        preview.bookAuthor.setText(GutendexRepository.joinAuthors(book.authors));
        preview.bookId.setText(getString(R.string.gutendex_id_value, book.id));
        preview.bookYear.setText(getString(R.string.download_count_value, book.downloadCount));
        preview.bookLanguages.setText(valueOrUnavailable(
                GutendexRepository.joinValues(book.languages, ", ")));
        preview.bookDescription.setText(valueOrUnavailable(
                GutendexRepository.joinValues(book.summaries, "\n\n")));
        preview.bookSubjects.setText(valueOrUnavailable(
                GutendexRepository.joinValues(book.subjects, "\n")));
        if (source != null && data.publicDomainInUsa) {
            preview.ebookStatus.setText(getString(
                    R.string.gutendex_readable_format, source.format, source.mimeType));
        } else if (source != null) {
            preview.ebookStatus.setText(getString(
                    R.string.gutendex_format_rights_unavailable,
                    source.format, source.mimeType));
        } else if (GutendexRepository.hasEpub(book)) {
            preview.ebookStatus.setText(R.string.gutendex_epub_unsupported);
        } else {
            preview.ebookStatus.setText(R.string.gutendex_no_supported_ebook);
        }
        preview.rightsConfirmation.setVisibility(data.importable ? View.VISIBLE : View.GONE);
        preview.rightsConfirmation.setEnabled(data.importable);
        preview.rightsConfirmation.setChecked(false);
        preview.importNotice.setText(importStateMessage(data));
        preview.bookCover.setContentDescription(getString(
                R.string.book_cover_description, book.title));
        Glide.with(preview.bookCover)
                .load(GutendexRepository.coverUrl(book))
                .placeholder(R.drawable.ic_book_placeholder)
                .error(R.drawable.ic_book_placeholder)
                .centerCrop()
                .into(preview.bookCover);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.gutendex_preview_title)
                .setView(preview.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.import_book, null)
                .create();
        dialog.setOnShowListener(ignored -> {
            View importButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            importButton.setEnabled(false);
            preview.rightsConfirmation.setOnCheckedChangeListener((button, checked) ->
                    importButton.setEnabled(data.importable && checked));
            importButton.setOnClickListener(view -> importBook(data, dialog));
        });
        dialog.show();
    }

    private void importBook(GutendexRepository.PreviewData data, AlertDialog dialog) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        application().gutendexRepository().importDraft(data, true, result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess()) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                Toast.makeText(this, GutendexErrorMessages.forError(result.error),
                        Toast.LENGTH_LONG).show();
                return;
            }
            recommendationImportedIds.add(data.book.id);
            adapter.markImported(data.book.id);
            dialog.dismiss();
            Toast.makeText(this, R.string.gutendex_import_success, Toast.LENGTH_LONG).show();
        });
    }

    private CharSequence valueOrUnavailable(String value) {
        return value == null || value.trim().isEmpty()
                ? getString(R.string.not_available) : value;
    }

    private int importStateMessage(GutendexRepository.PreviewData data) {
        if (data.blockReason == null) return R.string.gutendex_ready_to_confirm;
        switch (data.blockReason) {
            case ALREADY_IMPORTED: return R.string.gutendex_already_imported;
            case MISSING_EBOOK: return R.string.gutendex_missing_ebook;
            case UNSUPPORTED_FORMAT: return R.string.gutendex_unsupported_format_reason;
            case RIGHTS_UNAVAILABLE:
            default: return R.string.gutendex_copyright_blocked;
        }
    }

    private void showInitialState() {
        adapter.replace(null, null);
        binding.swipeRefresh.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        binding.errorState.setVisibility(View.GONE);
    }

    private void showCatalogState() {
        boolean empty = adapter.isEmpty();
        binding.swipeRefresh.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.errorState.setVisibility(View.GONE);
        binding.swipeRefresh.setEnabled(!isSearchMode());
    }

    private void showError(GutendexRepository.GutendexError error) {
        binding.swipeRefresh.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        binding.errorMessage.setText(GutendexErrorMessages.forError(error));
        binding.errorState.setVisibility(View.VISIBLE);
        binding.retryButton.setVisibility(error == GutendexRepository.GutendexError.INVALID_QUERY
                ? View.GONE : View.VISIBLE);
    }

    private void showInitialLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            binding.swipeRefresh.setVisibility(View.GONE);
            binding.emptyState.setVisibility(View.GONE);
            binding.errorState.setVisibility(View.GONE);
        }
    }

    private boolean isSearchMode() {
        return !currentQuery.isEmpty();
    }

    private static boolean hasNext(GutendexRepository.SearchPage page) {
        return page.nextPageNumber > 0 && page.nextPageUrl != null
                && !page.nextPageUrl.trim().isEmpty();
    }

    private static String normalizeQuery(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }
}
