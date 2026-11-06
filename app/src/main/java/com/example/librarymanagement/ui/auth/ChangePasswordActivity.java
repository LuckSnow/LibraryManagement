package com.example.librarymanagement.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.databinding.ActivityChangePasswordBinding;
import com.example.librarymanagement.ui.Navigation;
import com.example.librarymanagement.ui.UiUtils;

import java.util.Arrays;

public final class ChangePasswordActivity extends AppCompatActivity {
    public static final String EXTRA_SETTINGS_MODE = "settings_mode";
    private ActivityChangePasswordBinding binding;
    private BookNestApplication application;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsAndIme(this, binding.getRoot());
        application = (BookNestApplication) getApplication();
        if (!application.sessionManager().hasSession()) {
            Navigation.openLogin(this);
            return;
        }
        binding.backButton.setOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());
        UiUtils.keepVisibleOnFocus(binding.getRoot(), binding.currentInput,
                binding.newInput, binding.confirmInput);
        binding.changeButton.setOnClickListener(view -> changePassword());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (getIntent().getBooleanExtra(EXTRA_SETTINGS_MODE, false)) {
                    finish();
                    return;
                }
                application.sessionManager().clear();
                Navigation.openLogin(ChangePasswordActivity.this);
            }
        });
    }

    private void changePassword() {
        char[] currentPassword = UiUtils.password(binding.currentInput);
        char[] newPassword = UiUtils.password(binding.newInput);
        char[] confirmation = UiUtils.password(binding.confirmInput);
        if (!Arrays.equals(newPassword, confirmation)) {
            clearArrays(currentPassword, newPassword, confirmation);
            binding.confirmLayout.setError(getString(R.string.error_password_mismatch));
            return;
        }
        binding.confirmLayout.setError(null);
        setLoading(true);
        long userId = application.sessionManager().getUserId();
        application.authRepository().changePassword(userId, currentPassword, newPassword, result -> {
            clearArrays(currentPassword, newPassword, confirmation);
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            clearFields();
            if (!result.isSuccess()) {
                Toast.makeText(this, AuthErrorMessages.forError(result.error), Toast.LENGTH_LONG).show();
                if (result.error == com.example.librarymanagement.data.repository.AuthRepository.AuthError.USER_NOT_FOUND) {
                    application.sessionManager().clear();
                    Navigation.openLogin(this);
                }
                return;
            }
            Toast.makeText(this, R.string.password_change_success, Toast.LENGTH_LONG).show();
            if (getIntent().getBooleanExtra(EXTRA_SETTINGS_MODE, false)) finish();
            else Navigation.routeAuthenticated(this, result.value);
        });
    }

    private static void clearArrays(char[]... passwords) {
        for (char[] password : passwords) Arrays.fill(password, '\0');
    }

    private void clearFields() {
        binding.currentInput.setText(null);
        binding.newInput.setText(null);
        binding.confirmInput.setText(null);
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.changeButton.setEnabled(!loading);
    }
}
