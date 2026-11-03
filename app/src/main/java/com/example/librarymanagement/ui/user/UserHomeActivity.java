package com.example.librarymanagement.ui.user;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.ui.ProtectedRoleActivity;

public final class UserHomeActivity extends ProtectedRoleActivity {
    @Override
    protected String requiredRole() {
        return AuthRepository.ROLE_USER;
    }

    @Override
    protected int titleResource() {
        return R.string.user_home_title;
    }

    @Override
    protected int noticeResource() {
        return R.string.phase_two_user_notice;
    }
}
