package com.example.librarymanagement.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.databinding.ActivityRegisterBinding;
import com.example.librarymanagement.domain.RememberLoginPreferences;
import com.example.librarymanagement.domain.WelcomePreferences;
import com.example.librarymanagement.ui.Navigation;
import com.example.librarymanagement.ui.UiUtils;

import java.util.Arrays;

public final class RegisterActivity extends AppCompatActivity {
    static final String EXTRA_RETURN_TO_LOGIN = "return_to_login";
    private ActivityRegisterBinding binding;
    private BookNestApplication application;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsAndIme(this, binding.getRoot());
        UiUtils.keepVisibleOnFocus(binding.getRoot(), binding.nameInput,
                binding.emailInput, binding.passwordInput, binding.confirmInput);
        application = (BookNestApplication) getApplication();
        binding.createButton.setOnClickListener(view -> register());
        binding.loginButton.setOnClickListener(view -> openLogin());
    }

    private void openLogin() {
        if (getIntent().getBooleanExtra(EXTRA_RETURN_TO_LOGIN, false)) {
            finish();
            return;
        }
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra(LoginActivity.EXTRA_RETURN_TO_REGISTER, true);
        startActivity(intent);
    }

    private void register() {
        String name = UiUtils.text(binding.nameInput);
        String email = UiUtils.text(binding.emailInput);
        char[] password = UiUtils.password(binding.passwordInput);
        char[] confirmation = UiUtils.password(binding.confirmInput);
        if (!Arrays.equals(password, confirmation)) {// lấy dữ liệu từ biểu mẫu và kiểm tra mật khẩu xác nhận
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
            if (!result.isSuccess()) {
                Toast.makeText(this, AuthErrorMessages.forError(result.error), Toast.LENGTH_LONG).show();
                return;
            }
            clearPasswords();
            Toast.makeText(this, R.string.registration_success, Toast.LENGTH_LONG).show();
            new WelcomePreferences(this).markWelcomeSeen();
            RememberLoginPreferences rememberPreferences = new RememberLoginPreferences(this);
            if (binding.rememberMeCheckbox.isChecked()) {
                rememberPreferences.save(result.value.email);
            } else {
                rememberPreferences.clear();
            }
            application.sessionManager().saveUserId(
                    result.value.id, binding.rememberMeCheckbox.isChecked());
            Navigation.routeAuthenticated(this, result.value);
        });
    }

    private void clearPasswords() {
        binding.passwordInput.setText(null);
        binding.confirmInput.setText(null);
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.createButton.setEnabled(!loading);
        binding.loginButton.setEnabled(!loading);
        binding.rememberMeCheckbox.setEnabled(!loading);
    }
}
