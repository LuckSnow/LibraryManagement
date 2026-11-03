package com.example.librarymanagement.ui.admin;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.ui.ProtectedRoleActivity;

public final class AdminHomeActivity extends ProtectedRoleActivity {
    @Override
    protected String requiredRole() {
        return AuthRepository.ROLE_ADMIN;
    }

    @Override
    protected int titleResource() {
        return R.string.admin_home_title;
    }

    @Override
    protected int noticeResource() {
        return R.string.phase_two_admin_notice;
    }
}
