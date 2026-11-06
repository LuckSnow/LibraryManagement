package com.example.librarymanagement.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.databinding.ActivityResetPasswordBinding;
import com.example.librarymanagement.ui.UiUtils;

import java.util.Arrays;

public final class ResetPasswordActivity extends AppCompatActivity {
    private ActivityResetPasswordBinding binding;
    private BookNestApplication application;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityResetPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsAndIme(this, binding.getRoot());
        UiUtils.keepVisibleOnFocus(binding.getRoot(), binding.emailInput,
                binding.newPasswordInput, binding.confirmInput);
        application = (BookNestApplication) getApplication();

        binding.backButton.setOnClickListener(view -> finish());
        binding.loginButton.setOnClickListener(view -> finish());
        binding.resetButton.setOnClickListener(view -> resetPassword());
    }

    private void resetPassword() {
        String email = UiUtils.text(binding.emailInput);
        char[] password = UiUtils.password(binding.newPasswordInput);
        char[] confirmation = UiUtils.password(binding.confirmInput);
        if (!Arrays.equals(password, confirmation)) {
            clearPasswords(password, confirmation);
            binding.confirmLayout.setError(getString(R.string.error_password_mismatch));
            return;
        }
        binding.confirmLayout.setError(null);
        setLoading(true);
        application.authRepository().resetUserPassword(email, password, result -> {
            clearPasswords(password, confirmation);
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            binding.newPasswordInput.setText(null);
            binding.confirmInput.setText(null);
            if (!result.isSuccess()) {
                Toast.makeText(this, AuthErrorMessages.forError(result.error),
                        Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(this, R.string.password_reset_success, Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.resetButton.setEnabled(!loading);
        binding.loginButton.setEnabled(!loading);
        binding.backButton.setEnabled(!loading);
    }

    private static void clearPasswords(char[]... values) {
        for (char[] value : values) Arrays.fill(value, '\0');
    }
}
