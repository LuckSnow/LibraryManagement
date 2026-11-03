package com.example.librarymanagement.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.databinding.ActivityLoginBinding;
import com.example.librarymanagement.ui.Navigation;
import com.example.librarymanagement.ui.UiUtils;

import java.util.Arrays;

public final class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private BookNestApplication application;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        application = (BookNestApplication) getApplication();

        binding.loginButton.setOnClickListener(view -> login());
        binding.registerButton.setOnClickListener(view ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void login() {
        String email = UiUtils.text(binding.emailInput);
        char[] password = UiUtils.password(binding.passwordInput);
        setLoading(true);
        application.authRepository().login(email, password, result -> {
            Arrays.fill(password, '\0');
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            binding.passwordInput.setText(null);
            if (!result.isSuccess()) {
                Toast.makeText(this, AuthErrorMessages.forError(result.error), Toast.LENGTH_LONG).show();
                return;
            }
            application.sessionManager().saveUserId(result.value.id);
            Navigation.routeAuthenticated(this, result.value);
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.loginButton.setEnabled(!loading);
        binding.registerButton.setEnabled(!loading);
    }
}
