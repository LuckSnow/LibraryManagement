package com.example.librarymanagement.ui.user;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.LibraryBook;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.LibraryRepository;
import com.example.librarymanagement.databinding.ActivityMyLibraryBinding;
import com.example.librarymanagement.ui.UiUtils;
import com.example.librarymanagement.ui.reader.ReaderActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class MyLibraryActivity extends UserProtectedActivity
        implements LibraryBookAdapter.Listener, ContinueReadingAdapter.Listener {
    private ActivityMyLibraryBinding binding;
    private LibraryBookAdapter libraryAdapter;
    private ContinueReadingAdapter continueAdapter;
    private boolean authorized;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMyLibraryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        libraryAdapter = new LibraryBookAdapter(this);
        continueAdapter = new ContinueReadingAdapter(this);
        binding.libraryList.setLayoutManager(new GridLayoutManager(
                this, UiUtils.bookGridSpanCount(this)));
        binding.libraryList.setAdapter(libraryAdapter);
        binding.continueList.setLayoutManager(new LinearLayoutManager(
                this, LinearLayoutManager.HORIZONTAL, false));
        binding.continueList.setAdapter(continueAdapter);
        binding.backButton.setOnClickListener(view -> finish());
        binding.retryButton.setOnClickListener(view -> loadLibrary());
    }

    @Override
    protected void onUserAuthorized(User user) {
        if (!authorized) {
            authorized = true;
            loadLibrary();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null && authorized) loadLibrary();
    }

    private void loadLibrary() {
        showLoading(true);
        application().libraryRepository().listLibrary(result -> {
            if (isFinishing() || isDestroyed()) return;
            showLoading(false);
            if (!result.isSuccess()) {
                binding.errorState.setVisibility(View.VISIBLE);
                return;
            }
            LibraryRepository.LibraryData data = result.value;
            libraryAdapter.submit(data.entries);
            continueAdapter.submit(data.continueReading);
            boolean empty = data.entries.isEmpty();
            binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.allBooksTitle.setVisibility(empty ? View.GONE : View.VISIBLE);
            binding.libraryList.setVisibility(empty ? View.GONE : View.VISIBLE);
            binding.continueSection.setVisibility(data.continueReading.isEmpty()
                    ? View.GONE : View.VISIBLE);
        });
    }

    @Override
    public void onOpenDetails(LibraryBook entry) {
        Intent intent = new Intent(this, BookDetailActivity.class);
        intent.putExtra(BookDetailActivity.EXTRA_BOOK_ID, entry.book.id);
        startActivity(intent);
    }

    @Override
    public void onRead(LibraryBook entry) {
        openReader(entry.book.id);
    }

    @Override
    public void onContinueReading(LibraryBook entry) {
        openReader(entry.book.id);
    }

    @Override
    public void onRemove(LibraryBook entry) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.remove_library_title)
                .setMessage(getString(R.string.remove_library_message, entry.book.title))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.remove, (dialog, which) ->
                        application().libraryRepository().toggleLibrary(entry.book.id, result -> {
                            if (!result.isSuccess()) {
                                Toast.makeText(this, R.string.error_database,
                                        Toast.LENGTH_LONG).show();
                            } else {
                                loadLibrary();
                            }
                        }))
                .show();
    }

    @Override
    public void onChangeStatus(LibraryBook entry) {
        String[] labels = getResources().getStringArray(R.array.reading_status_labels);
        String[] values = {LibraryRepository.STATUS_WANT_TO_READ,
                LibraryRepository.STATUS_READING, LibraryRepository.STATUS_FINISHED};
        int checked = LibraryRepository.STATUS_READING.equals(entry.readingStatus) ? 1
                : LibraryRepository.STATUS_FINISHED.equals(entry.readingStatus) ? 2 : 0;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.change_status)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    application().libraryRepository().setReadingStatus(
                            entry.book.id, values[which], result -> {
                                if (!result.isSuccess()) {
                                    Toast.makeText(this, R.string.error_database,
                                            Toast.LENGTH_LONG).show();
                                } else {
                                    loadLibrary();
                                }
                            });
                })
                .show();
    }

    private void openReader(long bookId) {
        startActivity(ReaderActivity.createIntent(this, bookId));
    }

    private void showLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            binding.errorState.setVisibility(View.GONE);
            binding.emptyState.setVisibility(View.GONE);
            binding.continueSection.setVisibility(View.GONE);
            binding.allBooksTitle.setVisibility(View.GONE);
            binding.libraryList.setVisibility(View.GONE);
        }
    }
}
