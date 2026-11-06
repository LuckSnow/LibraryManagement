package com.example.librarymanagement.ui.user;

import android.content.Intent;
import android.os.Bundle;

import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivitySecurityBinding;
import com.example.librarymanagement.domain.RememberLoginPreferences;
import com.example.librarymanagement.ui.UiUtils;
import com.example.librarymanagement.ui.auth.ChangePasswordActivity;

public final class SecurityActivity extends UserProtectedActivity {
    private ActivitySecurityBinding binding;
    private RememberLoginPreferences rememberPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySecurityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        rememberPreferences = new RememberLoginPreferences(this);
        binding.rememberSwitch.setChecked(rememberPreferences.isRemembered());
        binding.rememberSwitch.setOnCheckedChangeListener((button, checked) -> {
            long userId = application().sessionManager().getUserId();
            application().sessionManager().saveUserId(userId, checked);
            if (!checked) rememberPreferences.clear();
            else application().authRepository().findUserById(
                    application().sessionManager().getUserId(), result -> {
                        if (!isFinishing() && !isDestroyed() && binding.rememberSwitch.isChecked()
                                && result.isSuccess()) rememberPreferences.save(result.value.email);
                    });
        });
        binding.backButton.setOnClickListener(view -> finish());
        binding.changePasswordButton.setOnClickListener(view -> {
            Intent intent = new Intent(this, ChangePasswordActivity.class);
            intent.putExtra(ChangePasswordActivity.EXTRA_SETTINGS_MODE, true);
            startActivity(intent);
        });
    }

    @Override protected void onUserAuthorized(User user) { }
}
