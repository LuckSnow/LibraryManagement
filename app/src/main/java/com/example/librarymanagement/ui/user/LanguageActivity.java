package com.example.librarymanagement.ui.user;

import android.os.Bundle;

import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityLanguageBinding;
import com.example.librarymanagement.ui.UiUtils;

public final class LanguageActivity extends UserProtectedActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityLanguageBinding binding = ActivityLanguageBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        binding.backButton.setOnClickListener(view -> finish());
    }

    @Override protected void onUserAuthorized(User user) { }
}
