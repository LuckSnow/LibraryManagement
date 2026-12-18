package com.example.librarymanagement.ui.user;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityUserHomeBinding;
import com.example.librarymanagement.ui.UiUtils;

public final class UserHomeActivity extends UserProtectedActivity {// UserHomeActivity kế thừa từ class userProtected
    //
    private static final String STATE_SELECTED_TAB = "selected_tab";

    private ActivityUserHomeBinding binding;
    private User currentUser;
    private int currentTab = R.id.nav_home;
    private String pendingQuery;
    private Long pendingCategoryId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUserHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsWithBottomInset(
                this, binding.getRoot(), binding.navigationBarInset);

        binding.bottomNavigation.setOnItemSelectedListener(item -> {// ghi nhận tab mà người dùng vừa chọn 
            currentTab = item.getItemId();
            if (currentTab == R.id.nav_home) {
                // hiển thị trang chủ 
                showFragment(new UserHomeFragment());
            } else if (currentTab == R.id.nav_discover) {// khám phá
                showFragment(DiscoverFragment.newInstance(pendingQuery, pendingCategoryId));
                pendingQuery = null;
                pendingCategoryId = null;
            } else if (currentTab == R.id.nav_favorites) {// trang yêu thsich
                showFragment(new FavoritesFragment());
            } else if (currentTab == R.id.nav_settings) {
                showFragment(new UserSettingsFragment());
            } else {
                return false;
            }
            return true;
        });

        if (savedInstanceState == null) {
            currentTab = R.id.nav_home;
            showFragment(new UserHomeFragment());
        } else {
            currentTab = savedInstanceState.getInt(STATE_SELECTED_TAB, R.id.nav_home);
            binding.bottomNavigation.getMenu().findItem(currentTab).setChecked(true);
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentTab != R.id.nav_home) {
                    binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onUserAuthorized(User user) {
        currentUser = user;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_SELECTED_TAB, currentTab);
        super.onSaveInstanceState(outState);
    }

    public User currentUser() {
        return currentUser;
    }

    public void openDiscover(String query, Long categoryId) {
        pendingQuery = query;
        pendingCategoryId = categoryId;
        if (currentTab == R.id.nav_discover) {
            showFragment(DiscoverFragment.newInstance(query, categoryId));
        } else {
            binding.bottomNavigation.setSelectedItemId(R.id.nav_discover);
        }
    }

    public void openSettings() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_settings);
    }

    public void openBookDetails(long bookId) {
        Intent intent = new Intent(this, BookDetailActivity.class);
        intent.putExtra(BookDetailActivity.EXTRA_BOOK_ID, bookId);
        startActivity(intent);
    }

    public void openMyLibrary() {// mở thư viện cá nhân mà không tạo thêm tab điều hướng
        startActivity(new Intent(this, MyLibraryActivity.class));
    }

    public void openSearch(String query) {
        startActivity(SearchActivity.createIntent(this, query));
    }

    private void showFragment(Fragment fragment) { // Thay fragment trong vùng nội dung của màn hình chính
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.user_content, fragment)
                .commit();
    }
}
