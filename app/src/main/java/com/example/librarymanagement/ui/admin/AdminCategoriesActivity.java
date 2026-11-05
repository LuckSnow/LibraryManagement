package com.example.librarymanagement.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityAdminCategoriesBinding;
import com.example.librarymanagement.databinding.DialogCategoryBinding;
import com.example.librarymanagement.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class AdminCategoriesActivity extends AdminProtectedActivity
        implements AdminCategoryAdapter.Listener {
    private ActivityAdminCategoriesBinding binding;
    private AdminCategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminCategoriesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        adapter = new AdminCategoryAdapter(this);
        binding.categoryList.setLayoutManager(new LinearLayoutManager(this));
        binding.categoryList.setAdapter(adapter);
        binding.backButton.setOnClickListener(view -> finish());
        binding.addCategoryButton.setOnClickListener(view -> showEditor(null));
        binding.retryButton.setOnClickListener(view -> loadCategories());
    }

    @Override
    protected void onAdminAuthorized(User admin) {
        loadCategories();
    }

    private void loadCategories() {
        binding.errorState.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        setLoading(true);
        application().bookRepository().listCategories(result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                binding.categoryList.setVisibility(View.GONE);
                binding.errorMessage.setText(CatalogErrorMessages.forError(result.error));
                binding.errorState.setVisibility(View.VISIBLE);
                return;
            }
            adapter.submit(result.value);
            binding.categoryList.setVisibility(View.VISIBLE);
            binding.emptyState.setVisibility(result.value.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void showEditor(Category category) {
        DialogCategoryBinding dialogBinding = DialogCategoryBinding.inflate(getLayoutInflater());
        if (category != null) {
            dialogBinding.nameInput.setText(category.name);
            dialogBinding.descriptionInput.setText(category.description);
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(category == null
                        ? R.string.add_category_title : R.string.edit_category_title)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String name = UiUtils.text(dialogBinding.nameInput).trim();
                    if (name.isEmpty()) {
                        dialogBinding.nameLayout.setError(getString(R.string.error_invalid_category));
                        return;
                    }
                    dialogBinding.nameLayout.setError(null);
                    long id = category == null ? 0L : category.id;
                    dialog.dismiss();
                    saveCategory(id, name, UiUtils.text(dialogBinding.descriptionInput));
                }));
        dialog.show();
    }

    private void saveCategory(long id, String name, String description) {
        setLoading(true);
        application().bookRepository().saveCategory(id, name, description, result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) showError(result.error);
            else {
                Toast.makeText(this, R.string.category_saved, Toast.LENGTH_SHORT).show();
                loadCategories();
            }
        });
    }

    @Override
    public void onEdit(Category category) {
        showEditor(category);
    }

    @Override
    public void onDelete(Category category) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_category_title)
                .setMessage(getString(R.string.delete_category_message, category.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteCategory(category.id))
                .show();
    }

    private void deleteCategory(long id) {
        setLoading(true);
        application().bookRepository().deleteCategory(id, result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) showError(result.error);
            else {
                Toast.makeText(this, R.string.category_deleted, Toast.LENGTH_SHORT).show();
                loadCategories();
            }
        });
    }

    private void showError(com.example.librarymanagement.data.repository.BookRepository.CatalogError error) {
        Toast.makeText(this, CatalogErrorMessages.forError(error), Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.addCategoryButton.setEnabled(!loading);
        if (adapter != null) adapter.setActionsEnabled(!loading);
    }
}
