package com.example.librarymanagement.ui.user;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.ui.Navigation;

public abstract class UserProtectedActivity extends AppCompatActivity {
    private BookNestApplication application;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        application = (BookNestApplication) getApplication();
    }

    @Override
    protected void onStart() {
        super.onStart();
        application.authorizationGuard().requireRole(AuthRepository.ROLE_USER, result -> {
            if (isFinishing() || isDestroyed()) return;
            if (!result.isSuccess()) {
                int message = result.error == AuthorizationGuard.AccessError.WRONG_ROLE
                        ? R.string.error_unauthorized : R.string.error_session_expired;
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                application.sessionManager().clear();
                Navigation.openLogin(this);
                return;
            }
            onUserAuthorized(result.value);
        });
    }

    protected final BookNestApplication application() {
        return application;
    }

    protected abstract void onUserAuthorized(User user);
}
