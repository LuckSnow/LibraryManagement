package com.example.librarymanagement.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.core.view.WindowCompat;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityAdminDashboardBinding;
import com.example.librarymanagement.ui.Navigation;
import com.example.librarymanagement.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class AdminHomeActivity extends AdminProtectedActivity {
    private ActivityAdminDashboardBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .setAppearanceLightNavigationBars(true);
        binding.manageBooksButton.setOnClickListener(view ->
                startActivity(new Intent(this, AdminBooksActivity.class)));
        binding.importBooksButton.setOnClickListener(view ->
                startActivity(new Intent(this, GutendexImportActivity.class)));
        binding.manageCategoriesButton.setOnClickListener(view ->
                startActivity(new Intent(this, AdminCategoriesActivity.class)));
        binding.logoutButton.setOnClickListener(view -> confirmLogout());
        binding.retryButton.setOnClickListener(view -> loadDashboard());
    }

    @Override
    protected void onAdminAuthorized(User admin) {
        binding.welcome.setText(R.string.admin_role_title);
        loadDashboard();
    }

    private void loadDashboard() {
        binding.errorState.setVisibility(View.GONE);
        setLoading(true);
        application().bookRepository().getDashboard(result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                binding.errorMessage.setText(CatalogErrorMessages.forError(result.error));
                binding.errorState.setVisibility(View.VISIBLE);
                return;
            }
            binding.totalBooksValue.setText(String.valueOf(result.value.totalBooks));
            binding.publishedBooksValue.setText(String.valueOf(result.value.publishedBooks));
            binding.draftBooksValue.setText(String.valueOf(result.value.draftBooks));
            binding.totalCategoriesValue.setText(String.valueOf(result.value.totalCategories));
            binding.totalBooksValue.setContentDescription(getString(
                    R.string.total_books_value, result.value.totalBooks));
            binding.publishedBooksValue.setContentDescription(getString(
                    R.string.published_books_value, result.value.publishedBooks));
            binding.draftBooksValue.setContentDescription(getString(
                    R.string.draft_books_value, result.value.draftBooks));
            binding.totalCategoriesValue.setContentDescription(getString(
                    R.string.total_categories_value, result.value.totalCategories));
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.manageBooksButton.setEnabled(!loading);
        binding.importBooksButton.setEnabled(!loading);
        binding.manageCategoriesButton.setEnabled(!loading);
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_confirmation_title)
                .setMessage(R.string.logout_confirmation_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    application().sessionManager().clear();
                    Navigation.openLogin(this);
                })
                .show();
    }
}
