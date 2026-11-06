package com.example.librarymanagement.ui.user;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.FragmentUserSettingsBinding;
import com.example.librarymanagement.databinding.ItemSettingsMenuBinding;
import com.example.librarymanagement.ui.Navigation;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class UserSettingsFragment extends Fragment {
    private FragmentUserSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUserSettingsBinding.inflate(inflater, container, false);
        binding.profileButton.setOnClickListener(view -> open(PersonalInfoActivity.class));
        addMenu(R.drawable.ic_person_24, R.string.personal_info,
                view -> open(PersonalInfoActivity.class), false);
        addMenu(R.drawable.ic_settings_24, R.string.preferences_title,
                view -> open(PreferencesActivity.class), false);
        addMenu(R.drawable.ic_security_24, R.string.security_title,
                view -> open(SecurityActivity.class), false);
        addMenu(R.drawable.ic_language_24, R.string.language_title,
                view -> open(LanguageActivity.class), false);
        addMenu(R.drawable.ic_palette_24, R.string.appearance_title,
                view -> open(AppearanceActivity.class), false);
        addMenu(R.drawable.ic_help_24, R.string.help_center_title,
                view -> open(HelpCenterActivity.class), false);
        addMenu(R.drawable.ic_library_24, R.string.my_library_title,
                view -> ((UserHomeActivity) requireActivity()).openMyLibrary(), false);
        addMenu(R.drawable.ic_logout_24, R.string.logout,
                view -> confirmLogout(), true);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        populateProfile();
    }

    private void addMenu(int icon, int title, View.OnClickListener listener, boolean danger) {
        ItemSettingsMenuBinding row = ItemSettingsMenuBinding.inflate(
                getLayoutInflater(), binding.menuContainer, false);
        row.icon.setImageResource(icon);
        row.title.setText(title);
        if (danger) row.title.setTextColor(requireContext().getColor(R.color.status_error));
        row.getRoot().setContentDescription(getString(title));
        row.getRoot().setOnClickListener(listener);
        binding.menuContainer.addView(row.getRoot());
    }

    private void populateProfile() {
        if (binding == null) return;
        UserHomeActivity activity = (UserHomeActivity) requireActivity();
        long userId = activity.application().sessionManager().getUserId();
        activity.application().authRepository().findUserById(userId, result -> {
            if (!isAdded() || binding == null || !result.isSuccess()) return;
            User user = result.value;
            binding.profileName.setText(user.fullName);
            binding.profileEmail.setText(user.email);
            Glide.with(binding.profileAvatar).load(user.avatarUri)
                    .placeholder(R.drawable.ic_person_24)
                    .error(R.drawable.ic_person_24).circleCrop().into(binding.profileAvatar);
        });
    }

    private void open(Class<?> destination) {
        startActivity(new Intent(requireContext(), destination));
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout_confirmation_title)
                .setMessage(R.string.logout_confirmation_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    UserHomeActivity activity = (UserHomeActivity) requireActivity();
                    activity.application().sessionManager().clear();
                    Navigation.openLogin(activity);
                }).show();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
