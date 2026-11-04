package com.example.librarymanagement.ui.user;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.repository.LibraryRepository;
import com.example.librarymanagement.databinding.FragmentUserHomeBinding;
import com.example.librarymanagement.ui.reader.ReaderActivity;

public final class UserHomeFragment extends Fragment {
    private FragmentUserHomeBinding binding;
    private HomeBookAdapter recentAdapter;
    private HomeBookAdapter exploreAdapter;
    private CategoryChipAdapter categoryAdapter;
    private ContinueReadingAdapter continueAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUserHomeBinding.inflate(inflater, container, false);
        HomeBookAdapter.Listener bookListener = new HomeBookAdapter.Listener() {
            @Override
            public void onOpenBook(Book book) {
                host().openBookDetails(book.id);
            }

            @Override
            public void onToggleFavorite(Book book) {
                toggleFavorite(book.id);
            }
        };
        recentAdapter = new HomeBookAdapter(bookListener);
        exploreAdapter = new HomeBookAdapter(bookListener);
        categoryAdapter = new CategoryChipAdapter(false,
                categoryId -> host().openDiscover("", categoryId));
        continueAdapter = new ContinueReadingAdapter(entry ->
                startActivity(ReaderActivity.createIntent(requireContext(), entry.book.id)));
        binding.categoryList.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.categoryList.setAdapter(categoryAdapter);
        binding.recentList.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.recentList.setAdapter(recentAdapter);
        binding.exploreList.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.exploreList.setAdapter(exploreAdapter);
        binding.continueList.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.continueList.setAdapter(continueAdapter);
        binding.accountButton.setOnClickListener(view -> host().openSettings());
        binding.myLibraryCard.setOnClickListener(view -> host().openMyLibrary());
        binding.viewLibraryButton.setOnClickListener(view -> host().openMyLibrary());
        binding.retryButton.setOnClickListener(view -> loadHome());
        binding.viewAllRecent.setOnClickListener(view -> host().openDiscover("", null));
        binding.viewAllExplore.setOnClickListener(view -> host().openDiscover("", null));
        binding.searchInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                host().openDiscover(text(binding.searchInput), null);
                return true;
            }
            return false;
        });
        binding.searchLayout.setEndIconOnClickListener(view ->
                host().openDiscover(text(binding.searchInput), null));
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHome();
    }

    private void loadHome() {
        showLoading(true);
        application().libraryRepository().getHome(result -> {
            if (!isAdded() || binding == null) return;
            showLoading(false);
            if (!result.isSuccess()) {
                binding.errorState.setVisibility(View.VISIBLE);
                binding.content.setVisibility(View.GONE);
                return;
            }
            LibraryRepository.HomeData data = result.value;
            binding.welcome.setText(getString(R.string.home_greeting, data.user.fullName));
            categoryAdapter.submit(data.categories, null);
            recentAdapter.submit(data.recentBooks, data.favoriteIds);
            exploreAdapter.submit(data.exploreBooks, data.favoriteIds);
            continueAdapter.submit(data.continueReading);
            binding.continueSection.setVisibility(data.continueReading.isEmpty()
                    ? View.GONE : View.VISIBLE);
            boolean empty = data.recentBooks.isEmpty() && data.exploreBooks.isEmpty();
            binding.homeEmptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.bookSections.setVisibility(empty ? View.GONE : View.VISIBLE);
            binding.errorState.setVisibility(View.GONE);
            binding.content.setVisibility(View.VISIBLE);
        });
    }

    private void toggleFavorite(long bookId) {
        application().libraryRepository().toggleFavorite(bookId, result -> {
            if (!isAdded() || binding == null) return;
            if (!result.isSuccess()) {
                Toast.makeText(requireContext(), R.string.error_database,
                        Toast.LENGTH_LONG).show();
                return;
            }
            recentAdapter.setFavorite(bookId, result.value);
            exploreAdapter.setFavorite(bookId, result.value);
        });
    }

    private void showLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            binding.errorState.setVisibility(View.GONE);
            binding.content.setVisibility(View.GONE);
        }
    }

    private BookNestApplication application() {
        return (BookNestApplication) requireActivity().getApplication();
    }

    private UserHomeActivity host() {
        return (UserHomeActivity) requireActivity();
    }

    private static String text(android.widget.EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
