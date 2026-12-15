package com.example.librarymanagement.ui.user;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.data.local.model.ReadingProgress;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.LibraryRepository;
import com.example.librarymanagement.databinding.ActivityBookDetailBinding;
import com.example.librarymanagement.ui.UiUtils;
import com.example.librarymanagement.ui.reader.ReaderActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public final class BookDetailActivity extends UserProtectedActivity {
    public static final String EXTRA_BOOK_ID = "book_id";

    private ActivityBookDetailBinding binding;
    private long bookId;
    private boolean favorite;
    private boolean inLibrary;
    private boolean readerEligible;
    private boolean authorized;
    private String readingStatus;
    private ReadingProgress readingProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        configureResponsiveCover();
        bookId = getIntent().getLongExtra(EXTRA_BOOK_ID, 0L);
        binding.backButton.setOnClickListener(view -> finish());

        binding.favoriteButton.setOnClickListener(view -> toggleFavorite());//thêm hoặc bỏ sách khỏi yêu thích
        // thêm hoặc gỡ sách 
        binding.libraryButton.setOnClickListener(view -> toggleLibrary());
        //mở trình đọc sách 
        binding.readButton.setOnClickListener(view ->
                startActivity(ReaderActivity.createIntent(this, bookId)));
        binding.retryButton.setOnClickListener(view -> loadBook());
    }

    @Override
    protected void onUserAuthorized(User user) {
        if (!authorized) {
            authorized = true;
            loadBook();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (authorized) loadBook();
    }

    private void loadBook() {
        setLoading(true);
        application().libraryRepository().getBookDetails(bookId, result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                binding.content.setVisibility(View.GONE);
                binding.errorState.setVisibility(View.VISIBLE);
                return;
            }
            populate(result.value);
        });
    }

    private void populate(LibraryRepository.BookDetailsData data) {
        Book book = data.book;
        favorite = data.favorite;
        inLibrary = data.inLibrary;
        readerEligible = data.readerDenialReason == null;
        readingStatus = data.readingStatus;
        readingProgress = data.progress;
        binding.content.setVisibility(View.VISIBLE);
        binding.errorState.setVisibility(View.GONE);
        binding.bookTitle.setText(book.title);
        binding.bookAuthor.setText(book.author);
        binding.bookYear.setText(book.firstPublishYear == null
                ? getString(R.string.not_available)
                : String.valueOf(book.firstPublishYear));
        binding.bookDescription.setText(book.description == null || book.description.trim().isEmpty()
                ? getString(R.string.description_unavailable) : book.description);
        binding.bookLanguage.setText(book.languageCode == null || book.languageCode.trim().isEmpty()
                ? getString(R.string.not_available) : book.languageCode);
        binding.bookCategories.setText(categoryNames(data.categories));
        binding.bookSource.setText(source(book));
        binding.ebookTag.setVisibility(book.hasEbook ? View.VISIBLE : View.GONE);
        binding.physicalTag.setVisibility(book.hasPhysical ? View.VISIBLE : View.GONE);
        binding.tagRow.setVisibility(book.hasEbook || book.hasPhysical
                ? View.VISIBLE : View.GONE);
        updateReadingStatus();
        updateFavoriteButton();
        updateLibraryButtons();
        Glide.with(binding.bookCover)
                .load(book.coverUrl)
                .placeholder(R.drawable.ic_book_placeholder)
                .error(R.drawable.ic_book_placeholder)
                .centerCrop()
                .into(binding.bookCover);
    }

    private void toggleFavorite() {
        binding.favoriteButton.setEnabled(false);
        application().libraryRepository().toggleFavorite(bookId, result -> {
            if (isFinishing() || isDestroyed()) return;
            binding.favoriteButton.setEnabled(true);
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_database, Toast.LENGTH_LONG).show();
                return;
            }
            favorite = result.value;
            updateFavoriteButton();
        });
    }

    private void updateFavoriteButton() {
        binding.favoriteButton.setText(favorite
                ? R.string.remove_from_favorites : R.string.add_to_favorites);
        binding.favoriteButton.setIconResource(favorite
                ? R.drawable.ic_favorite_24 : R.drawable.ic_favorite_border_24);
    }

    private void toggleLibrary() {
        if (inLibrary) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.remove_library_title)
                    .setMessage(R.string.remove_library_progress_warning)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.remove, (dialog, which) -> updateLibrary())
                    .show();
        } else {
            updateLibrary();
        }
    }

    private void updateLibrary() {
        binding.libraryButton.setEnabled(false);
        application().libraryRepository().toggleLibrary(bookId, result -> {
            if (isFinishing() || isDestroyed()) return;
            binding.libraryButton.setEnabled(true);
            if (!result.isSuccess()) {
                Toast.makeText(this, R.string.error_database, Toast.LENGTH_LONG).show();
                return;
            }
            inLibrary = result.value;
            readingStatus = inLibrary ? LibraryRepository.STATUS_WANT_TO_READ : null;
            if (!inLibrary) readingProgress = null;
            updateLibraryButtons();
            updateReadingStatus();
            Toast.makeText(this, inLibrary ? R.string.added_to_library
                    : R.string.removed_from_library, Toast.LENGTH_SHORT).show();
        });
    }

    private void updateLibraryButtons() {// cập nhập nhãn theo trạng thái sách theo thư viện 
        binding.libraryButton.setText(inLibrary
                ? R.string.remove_from_library : R.string.add_to_library);
        binding.readButton.setEnabled(readerEligible && inLibrary);
        binding.readButton.setText(!readerEligible ? R.string.ebook_not_available_short
                : inLibrary ? R.string.read_book : R.string.add_to_library_to_read);
    }

    private void updateReadingStatus() {
        int message;
        if (!readerEligible) message = R.string.ebook_not_available;
        else if (!inLibrary) message = R.string.reader_requires_library;
        else if (LibraryRepository.STATUS_FINISHED.equals(readingStatus)) {
            message = R.string.ebook_finished_status;
        } else if (readingProgress != null && readingProgress.progressPercent > 0) {
            message = R.string.ebook_continue_status;
        } else {
            message = R.string.ebook_ready_status;
        }
        binding.readingStatus.setText(message);
        binding.readingStatus.setCompoundDrawablesRelativeWithIntrinsicBounds(
                readerEligible && inLibrary
                        ? R.drawable.ic_check_circle_24 : R.drawable.ic_info_24,
                0, 0, 0);
    }

    private String categoryNames(List<Category> categories) {
        if (categories.isEmpty()) return getString(R.string.not_available);
        List<String> names = new ArrayList<>();
        for (Category category : categories) names.add(category.name);
        return android.text.TextUtils.join(", ", names);
    }

    private String source(Book book) {
        if (book.openLibraryWorkId != null) {
            return getString(R.string.source_open_library, book.openLibraryWorkId);
        }
        if (book.gutendexId != null) {
            return getString(R.string.source_gutendex, book.gutendexId);
        }
        return getString(R.string.source_local);
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.favoriteButton.setEnabled(!loading);
        binding.libraryButton.setEnabled(!loading);
        binding.readButton.setEnabled(!loading);
        if (loading) {
            binding.content.setVisibility(View.GONE);
            binding.errorState.setVisibility(View.GONE);
        }
    }

    private void configureResponsiveCover() {
        binding.coverHeader.post(() -> {
            int screenWidth = binding.coverHeader.getWidth();
            if (screenWidth <= 0) return;
            int minWidth = dp(128);
            int maxWidth = dp(168);
            int coverWidth = Math.max(minWidth,
                    Math.min(maxWidth, Math.round(screenWidth * 0.42f)));
            int coverHeight = coverWidth * 3 / 2;
            ViewGroup.LayoutParams coverParams = binding.bookCover.getLayoutParams();
            coverParams.width = coverWidth;
            coverParams.height = coverHeight;
            binding.bookCover.setLayoutParams(coverParams);
            ViewGroup.LayoutParams headerParams = binding.coverHeader.getLayoutParams();
            headerParams.height = coverHeight + dp(32);
            binding.coverHeader.setLayoutParams(headerParams);
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
