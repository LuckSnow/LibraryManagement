package com.example.librarymanagement.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.databinding.ActivityRegisterBinding;
import com.example.librarymanagement.ui.UiUtils;

import java.util.Arrays;

public final class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding binding;
    private BookNestApplication application;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        application = (BookNestApplication) getApplication();
        binding.createButton.setOnClickListener(view -> register());
    }

    private void register() {
        String name = UiUtils.text(binding.nameInput);
        String email = UiUtils.text(binding.emailInput);
        char[] password = UiUtils.password(binding.passwordInput);
        char[] confirmation = UiUtils.password(binding.confirmInput);
        if (!Arrays.equals(password, confirmation)) {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            binding.confirmLayout.setError(getString(R.string.error_password_mismatch));
            return;
        }
        binding.confirmLayout.setError(null);
        setLoading(true);
        application.authRepository().registerUser(name, email, password, result -> {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            clearPasswords();
            if (!result.isSuccess()) {
                Toast.makeText(this, AuthErrorMessages.forError(result.error), Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(this, R.string.registration_success, Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void clearPasswords() {
        binding.passwordInput.setText(null);
        binding.confirmInput.setText(null);
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.createButton.setEnabled(!loading);
    }
}
