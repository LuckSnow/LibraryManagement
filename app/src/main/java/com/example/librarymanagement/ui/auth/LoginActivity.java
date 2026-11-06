package com.example.librarymanagement.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.databinding.ActivityLoginBinding;
import com.example.librarymanagement.domain.RememberLoginPreferences;
import com.example.librarymanagement.domain.WelcomePreferences;
import com.example.librarymanagement.ui.Navigation;
import com.example.librarymanagement.ui.UiUtils;

import java.util.Arrays;

public final class LoginActivity extends AppCompatActivity {
    static final String EXTRA_RETURN_TO_REGISTER = "return_to_register";
    private ActivityLoginBinding binding;
    private BookNestApplication application;
    private RememberLoginPreferences rememberLoginPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsAndIme(this, binding.getRoot());
        UiUtils.keepVisibleOnFocus(binding.getRoot(),
                binding.emailInput, binding.passwordInput);
        application = (BookNestApplication) getApplication();
        rememberLoginPreferences = new RememberLoginPreferences(this);

        if (savedInstanceState == null) restoreRememberedLogin();
        binding.rememberMeCheckbox.setOnCheckedChangeListener((button, checked) -> {
            if (!checked) rememberLoginPreferences.clear();
        });

        binding.loginButton.setOnClickListener(view -> login());
        binding.forgotPasswordButton.setOnClickListener(view ->
                startActivity(new Intent(this, ResetPasswordActivity.class)));
        binding.registerButton.setOnClickListener(view -> openRegister());
    }

    private void restoreRememberedLogin() {
        boolean remembered = rememberLoginPreferences.isRemembered();
        binding.rememberMeCheckbox.setChecked(remembered);
        if (remembered) binding.emailInput.setText(rememberLoginPreferences.getRememberedEmail());
        binding.passwordInput.setText(null);
    }

    private void openRegister() {
        if (getIntent().getBooleanExtra(EXTRA_RETURN_TO_REGISTER, false)) {
            finish();
            return;
        }
        Intent intent = new Intent(this, RegisterActivity.class);
        intent.putExtra(RegisterActivity.EXTRA_RETURN_TO_LOGIN, true);
        startActivity(intent);
    }

    private void login() {
        String email = UiUtils.text(binding.emailInput);
        char[] password = UiUtils.password(binding.passwordInput);
        setLoading(true);
        application.authRepository().login(email, password, result -> {
            Arrays.fill(password, '\0');
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                Toast.makeText(this, AuthErrorMessages.forError(result.error), Toast.LENGTH_LONG).show();
                return;
            }
            new WelcomePreferences(this).markWelcomeSeen();
            if (binding.rememberMeCheckbox.isChecked()) {
                rememberLoginPreferences.save(result.value.email);
            } else {
                rememberLoginPreferences.clear();
            }
            application.sessionManager().saveUserId(
                    result.value.id, binding.rememberMeCheckbox.isChecked());
            Navigation.routeAuthenticated(this, result.value);
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.loginButton.setEnabled(!loading);
        binding.registerButton.setEnabled(!loading);
        binding.rememberMeCheckbox.setEnabled(!loading);
        binding.forgotPasswordButton.setEnabled(!loading);
    }
}
