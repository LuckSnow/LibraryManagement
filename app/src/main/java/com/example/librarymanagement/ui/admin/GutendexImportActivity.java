package com.example.librarymanagement.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;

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

public final class GutendexImportActivity extends AdminProtectedActivity
        implements GutendexBookAdapter.Listener {
    private static final String STATE_QUERY = "query";
    private static final String STATE_PAGE = "page";

    private ActivityGutendexImportBinding binding;
    private GutendexBookAdapter adapter;
    private String currentQuery = "";
    private int currentPage = 1;
    private boolean hasPrevious;
    private boolean hasNext;
    private boolean restoredSearchPending;
    private boolean loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGutendexImportBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        adapter = new GutendexBookAdapter(this);
        binding.resultList.setLayoutManager(new LinearLayoutManager(this));
        binding.resultList.setAdapter(adapter);
        binding.backButton.setOnClickListener(view -> finish());
        binding.searchButton.setOnClickListener(view -> startNewSearch());
        binding.retryButton.setOnClickListener(view -> search(currentQuery, currentPage));
        binding.previousButton.setOnClickListener(view -> {
            if (hasPrevious && currentPage > 1) search(currentQuery, currentPage - 1);
        });
        binding.nextButton.setOnClickListener(view -> {
            if (hasNext) search(currentQuery, currentPage + 1);
        });
        binding.queryInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                startNewSearch();
                return true;
            }
            return false;
        });
        if (savedInstanceState != null) {
            currentQuery = savedInstanceState.getString(STATE_QUERY, "");
            currentPage = savedInstanceState.getInt(STATE_PAGE, 1);
            binding.queryInput.setText(currentQuery);
            restoredSearchPending = !currentQuery.isEmpty();
        }
        showInitialState();
    }

    @Override
    protected void onAdminAuthorized(User admin) {
        if (restoredSearchPending) {
            restoredSearchPending = false;
            search(currentQuery, currentPage);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_QUERY, currentQuery);
        outState.putInt(STATE_PAGE, currentPage);
        super.onSaveInstanceState(outState);
    }

    private void startNewSearch() {
        search(UiUtils.text(binding.queryInput).trim(), 1);
    }

    private void search(String query, int page) {
        if (loading) return;
        currentQuery = query;
        currentPage = Math.max(1, page);
        setLoading(true);
        application().gutendexRepository().search(currentQuery, currentPage, result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                showError(result.error);
                return;
            }
            GutendexRepository.SearchPage searchPage = result.value;
            currentPage = searchPage.page;
            hasPrevious = searchPage.hasPrevious;
            hasNext = searchPage.hasNext;
            adapter.submit(searchPage.books);
            binding.pageLabel.setText(getString(
                    R.string.gutendex_page, currentPage, searchPage.totalCount));
            binding.pageControls.setVisibility(View.VISIBLE);
            binding.previousButton.setEnabled(hasPrevious);
            binding.nextButton.setEnabled(hasNext);
            boolean empty = searchPage.books.isEmpty();
            binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.resultList.setVisibility(empty ? View.GONE : View.VISIBLE);
            binding.errorState.setVisibility(View.GONE);
        });
    }

    @Override
    public void onPreview(GutendexBookDto book) {
        if (loading) return;
        setLoading(true);
        application().gutendexRepository().getPreview(book, result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                Toast.makeText(this, GutendexErrorMessages.forError(result.error),
                        Toast.LENGTH_LONG).show();
                return;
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
            dialog.dismiss();
            Toast.makeText(this, R.string.gutendex_import_success,
                    Toast.LENGTH_LONG).show();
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
        adapter.submit(null);
        binding.resultList.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        binding.errorState.setVisibility(View.GONE);
        binding.pageControls.setVisibility(View.GONE);
    }

    private void showError(GutendexRepository.GutendexError error) {
        adapter.submit(null);
        binding.resultList.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        binding.pageControls.setVisibility(View.GONE);
        binding.errorMessage.setText(GutendexErrorMessages.forError(error));
        binding.errorState.setVisibility(View.VISIBLE);
        binding.retryButton.setVisibility(error == GutendexRepository.GutendexError.INVALID_QUERY
                ? View.GONE : View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        this.loading = loading;
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.searchButton.setEnabled(!loading);
        binding.queryInput.setEnabled(!loading);
        binding.previousButton.setEnabled(!loading && hasPrevious);
        binding.nextButton.setEnabled(!loading && hasNext);
        if (loading) {
            binding.errorState.setVisibility(View.GONE);
            binding.emptyState.setVisibility(View.GONE);
        }
    }
}
