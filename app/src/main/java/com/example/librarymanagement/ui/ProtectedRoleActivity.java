package com.example.librarymanagement.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.databinding.ActivityRoleHomeBinding;
import com.example.librarymanagement.domain.AuthorizationGuard.AccessError;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public abstract class ProtectedRoleActivity extends AppCompatActivity {
    private ActivityRoleHomeBinding binding;
    private BookNestApplication application;

    protected abstract String requiredRole();

    @StringRes
    protected abstract int titleResource();

    @StringRes
    protected abstract int noticeResource();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoleHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        application = (BookNestApplication) getApplication();
        binding.title.setText(titleResource());
        binding.notice.setText(noticeResource());
        binding.logoutButton.setOnClickListener(view -> confirmLogout());
    }

    @Override
    protected void onStart() {
        super.onStart();
        binding.progress.setVisibility(View.VISIBLE);
        binding.logoutButton.setEnabled(false);
        application.authorizationGuard().requireRole(requiredRole(), result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess()) {
                if (result.error == AccessError.PASSWORD_CHANGE_REQUIRED) {
                    Navigation.openChangePassword(this);
                } else {
                    int message = result.error == AccessError.WRONG_ROLE
                            ? R.string.error_unauthorized : R.string.error_session_expired;
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    application.sessionManager().clear();
                    Navigation.openLogin(this);
                }
                return;
            }
            binding.progress.setVisibility(View.GONE);
            binding.logoutButton.setEnabled(true);
            binding.welcome.setText(getString(R.string.welcome_user, result.value.fullName));
        });
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_confirmation_title)
                .setMessage(R.string.logout_confirmation_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    application.sessionManager().clear();
                    Navigation.openLogin(this);
                })
                .show();
    }
}
