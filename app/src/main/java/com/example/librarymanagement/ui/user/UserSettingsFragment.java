package com.example.librarymanagement.ui.user;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.FragmentUserSettingsBinding;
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
        populateProfile();
        binding.myLibraryButton.setOnClickListener(view ->
                ((UserHomeActivity) requireActivity()).openMyLibrary());
        binding.logoutButton.setOnClickListener(view -> confirmLogout());
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        populateProfile();
    }

    private void populateProfile() {
        if (binding == null) return;
        User user = ((UserHomeActivity) requireActivity()).currentUser();
        if (user != null) {
            binding.profileName.setText(user.fullName);
            binding.profileEmail.setText(user.email);
        }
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
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
