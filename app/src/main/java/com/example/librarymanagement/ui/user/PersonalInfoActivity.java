package com.example.librarymanagement.ui.user;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.databinding.ActivityPersonalInfoBinding;
import com.example.librarymanagement.ui.UiUtils;

public final class PersonalInfoActivity extends UserProtectedActivity {
    private static final String STATE_AVATAR_URI = "avatar_uri";
    private static final String STATE_PROFILE_BOUND = "profile_bound";
    private ActivityPersonalInfoBinding binding;
    private String avatarUri;
    private boolean profileBound;
    private final ActivityResultLauncher<String[]> imagePicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException ignored) {
                    // The selected provider may already grant durable app access.
                }
                avatarUri = uri.toString();
                showAvatar(avatarUri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPersonalInfoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        if (savedInstanceState != null) {
            avatarUri = savedInstanceState.getString(STATE_AVATAR_URI);
            profileBound = savedInstanceState.getBoolean(STATE_PROFILE_BOUND, false);
            showAvatar(avatarUri);
        }
        UiUtils.applySystemBarsAndIme(this, binding.getRoot());
        UiUtils.keepVisibleOnFocus(binding.getRoot(), binding.nameInput);
        binding.backButton.setOnClickListener(view -> finish());
        binding.chooseAvatarButton.setOnClickListener(view -> imagePicker.launch(
                new String[]{"image/jpeg", "image/png", "image/webp"}));
        binding.saveButton.setOnClickListener(view -> save());
    }

    @Override
    protected void onUserAuthorized(User user) {
        if (profileBound) return;
        profileBound = true;
        binding.nameInput.setText(user.fullName);
        binding.emailInput.setText(user.email);
        avatarUri = user.avatarUri;
        showAvatar(avatarUri);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_AVATAR_URI, avatarUri);
        outState.putBoolean(STATE_PROFILE_BOUND, profileBound);
        super.onSaveInstanceState(outState);
    }

    private void save() {
        binding.nameLayout.setError(null);
        setLoading(true);
        application().authRepository().updateUserProfile(
                application().sessionManager().getUserId(), UiUtils.text(binding.nameInput),
                avatarUri, result -> {
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);
                    if (!result.isSuccess()) {
                        if (result.error == AuthRepository.AuthError.INVALID_NAME) {
                            binding.nameLayout.setError(getString(R.string.error_invalid_name));
                            binding.nameInput.requestFocus();
                            return;
                        }
                        Toast.makeText(this, R.string.profile_update_error, Toast.LENGTH_LONG).show();
                        return;
                    }
                    Toast.makeText(this, R.string.profile_update_success, Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void showAvatar(String value) {
        Glide.with(binding.avatar).load(value).placeholder(R.drawable.ic_person_24)
                .error(R.drawable.ic_person_24).circleCrop().into(binding.avatar);
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveButton.setEnabled(!loading);
        binding.chooseAvatarButton.setEnabled(!loading);
    }
}
