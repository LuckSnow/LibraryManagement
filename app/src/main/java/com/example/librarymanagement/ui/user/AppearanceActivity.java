package com.example.librarymanagement.ui.user;

import android.os.Bundle;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityAppearanceBinding;
import com.example.librarymanagement.domain.AppPreferences;
import com.example.librarymanagement.ui.UiUtils;

public final class AppearanceActivity extends UserProtectedActivity {
    private ActivityAppearanceBinding binding;
    private AppPreferences preferences;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAppearanceBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        preferences = new AppPreferences(this);
        binding.backButton.setOnClickListener(view -> finish());
        String value = preferences.appearance();
        binding.appearanceGroup.check(AppPreferences.APPEARANCE_LIGHT.equals(value)
                ? R.id.light_option : AppPreferences.APPEARANCE_DARK.equals(value)
                ? R.id.dark_option : R.id.system_option);
        binding.appearanceGroup.setOnCheckedChangeListener((group, checkedId) ->
                preferences.setAppearance(checkedId == R.id.light_option
                        ? AppPreferences.APPEARANCE_LIGHT : checkedId == R.id.dark_option
                        ? AppPreferences.APPEARANCE_DARK : AppPreferences.APPEARANCE_SYSTEM));
    }

    @Override protected void onUserAuthorized(User user) { }
}
