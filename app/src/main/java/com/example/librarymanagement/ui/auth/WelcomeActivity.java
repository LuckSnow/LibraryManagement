package com.example.librarymanagement.ui.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.librarymanagement.databinding.ActivityWelcomeBinding;
import com.example.librarymanagement.domain.WelcomePreferences;
import com.example.librarymanagement.ui.Navigation;
import com.example.librarymanagement.ui.UiUtils;

public final class WelcomeActivity extends AppCompatActivity {
    private WelcomePreferences welcomePreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityWelcomeBinding binding = ActivityWelcomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        welcomePreferences = new WelcomePreferences(this);

        binding.getStartedButton.setOnClickListener(view -> {
            welcomePreferences.markWelcomeSeen();
            Navigation.openRegister(this);
        });
        binding.loginButton.setOnClickListener(view -> {
            welcomePreferences.markWelcomeSeen();
            Navigation.openLogin(this);
        });
    }
}
