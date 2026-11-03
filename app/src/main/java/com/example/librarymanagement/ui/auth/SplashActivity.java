package com.example.librarymanagement.ui.auth;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.databinding.ActivitySplashBinding;
import com.example.librarymanagement.domain.AuthorizationGuard.AccessError;
import com.example.librarymanagement.ui.Navigation;
import com.example.librarymanagement.ui.UiUtils;

public final class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());

        BookNestApplication application = (BookNestApplication) getApplication();
        application.ensureDemoAdmin(seedResult -> {
            if (isFinishing() || isDestroyed()) return;
            if (!seedResult.isSuccess()
                    && seedResult.error == AuthRepository.AuthError.DEMO_ADMIN_CONFIGURATION_MISSING) {
                Toast.makeText(this, R.string.error_demo_admin_configuration,
                        Toast.LENGTH_LONG).show();
            }
            routeCurrentSession(application);
        });
    }

    private void routeCurrentSession(BookNestApplication application) {
        application.authorizationGuard().validateSession(result -> {
            if (isFinishing() || isDestroyed()) return;
            if (result.isSuccess()) {
                Navigation.routeAuthenticated(this, result.value);
            } else if (result.error == AccessError.PASSWORD_CHANGE_REQUIRED) {
                Navigation.openChangePassword(this);
            } else {
                Navigation.openLogin(this);
            }
        });
    }
}
