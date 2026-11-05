package com.example.librarymanagement.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.BookRepository.BookEditorData;
import com.example.librarymanagement.data.repository.BookRepository.BookInput;
import com.example.librarymanagement.databinding.ActivityBookEditorBinding;
import com.example.librarymanagement.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class BookEditorActivity extends AdminProtectedActivity {
    private ActivityBookEditorBinding binding;
    private long bookId;
    private final List<Category> categories = new ArrayList<>();
    private final Set<Long> selectedCategoryIds = new LinkedHashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookEditorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        bookId = getIntent().getLongExtra(AdminBooksActivity.EXTRA_BOOK_ID, 0L);
        binding.screenTitle.setText(bookId == 0L
                ? R.string.add_book_title : R.string.edit_book_title);
        binding.backButton.setOnClickListener(view -> finish());
        binding.cancelButton.setOnClickListener(view -> finish());
        binding.selectCategoriesButton.setOnClickListener(view -> selectCategories());
        binding.saveButton.setOnClickListener(view -> save());
    }

    @Override
    protected void onAdminAuthorized(User admin) {
        loadEditor();
    }

    private void loadEditor() {
        setLoading(true);
        application().bookRepository().getBookEditorData(bookId, result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                showError(result.error);
                if (result.error == com.example.librarymanagement.data.repository.BookRepository.CatalogError.BOOK_NOT_FOUND) {
                    finish();
                }
                return;
            }
            populate(result.value);
        });
    }

    private void populate(BookEditorData data) {
        categories.clear();
        categories.addAll(data.categories);
        selectedCategoryIds.clear();
        selectedCategoryIds.addAll(data.selectedCategoryIds);
        Book book = data.book;
        if (book != null) {
            binding.titleInput.setText(book.title);
            binding.authorInput.setText(book.author);
            binding.descriptionInput.setText(book.description);
            binding.coverUrlInput.setText(book.coverUrl);
            binding.languageInput.setText(book.languageCode);
            binding.ebookSwitch.setChecked(book.hasEbook);
            binding.physicalSwitch.setChecked(book.hasPhysical);
            binding.readFormatInput.setText(book.readFormat);
            binding.readUrlInput.setText(book.readUrl);
            binding.rightsApprovedSwitch.setChecked("APPROVED".equals(book.rightsStatus));
            binding.readableSwitch.setChecked(book.readable);
            binding.publishedSwitch.setChecked(book.published);
        }
        updateCategorySummary();
    }

    private void selectCategories() {
        if (categories.isEmpty()) {
            Toast.makeText(this, R.string.no_categories_for_selection, Toast.LENGTH_LONG).show();
            return;
        }
        String[] names = new String[categories.size()];
        boolean[] checked = new boolean[categories.size()];
        for (int index = 0; index < categories.size(); index++) {
            Category category = categories.get(index);
            names[index] = category.name;
            checked[index] = selectedCategoryIds.contains(category.id);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.select_categories)
                .setMultiChoiceItems(names, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.apply, (dialog, which) -> {
                    selectedCategoryIds.clear();
                    for (int index = 0; index < categories.size(); index++) {
                        if (checked[index]) selectedCategoryIds.add(categories.get(index).id);
                    }
                    updateCategorySummary();
                })
                .show();
    }

    private void updateCategorySummary() {
        List<String> names = new ArrayList<>();
        for (Category category : categories) {
            if (selectedCategoryIds.contains(category.id)) names.add(category.name);
        }
        binding.categorySummary.setText(names.isEmpty()
                ? getString(R.string.no_category_selected) : String.join(", ", names));
    }

    private void save() {
        BookInput input = new BookInput(
                bookId,
                UiUtils.text(binding.titleInput),
                UiUtils.text(binding.authorInput),
                UiUtils.text(binding.descriptionInput),
                UiUtils.text(binding.coverUrlInput),
                UiUtils.text(binding.languageInput),
                binding.publishedSwitch.isChecked(),
                binding.ebookSwitch.isChecked(),
                binding.physicalSwitch.isChecked(),
                new ArrayList<>(selectedCategoryIds),
                UiUtils.text(binding.readFormatInput),
                UiUtils.text(binding.readUrlInput),
                binding.rightsApprovedSwitch.isChecked(),
                binding.readableSwitch.isChecked());
        setLoading(true);
        application().bookRepository().saveManualBook(input, result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) showError(result.error);
            else {
                Toast.makeText(this, R.string.book_saved, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void showError(com.example.librarymanagement.data.repository.BookRepository.CatalogError error) {
        Toast.makeText(this, CatalogErrorMessages.forError(error), Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!loading);
        binding.cancelButton.setEnabled(!loading);
        binding.selectCategoriesButton.setEnabled(!loading);
        binding.ebookSwitch.setEnabled(!loading);
        binding.physicalSwitch.setEnabled(!loading);
        binding.readFormatInput.setEnabled(!loading);
        binding.readUrlInput.setEnabled(!loading);
        binding.rightsApprovedSwitch.setEnabled(!loading);
        binding.readableSwitch.setEnabled(!loading);
    }
}
