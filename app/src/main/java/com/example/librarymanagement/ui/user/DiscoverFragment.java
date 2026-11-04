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
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.databinding.FragmentDiscoverBinding;
import com.example.librarymanagement.ui.UiUtils;

public final class DiscoverFragment extends Fragment implements BookGridAdapter.Listener {
    private static final String ARG_QUERY = "query";
    private static final String ARG_CATEGORY_ID = "category_id";
    private static final String ARG_HAS_CATEGORY = "has_category";

    private FragmentDiscoverBinding binding;
    private BookGridAdapter bookAdapter;
    private CategoryChipAdapter categoryAdapter;
    private Long selectedCategoryId;

    public static DiscoverFragment newInstance(String query, Long categoryId) {
        DiscoverFragment fragment = new DiscoverFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_QUERY, query == null ? "" : query);
        if (categoryId != null) {
            arguments.putBoolean(ARG_HAS_CATEGORY, true);
            arguments.putLong(ARG_CATEGORY_ID, categoryId);
        }
        fragment.setArguments(arguments);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDiscoverBinding.inflate(inflater, container, false);
        Bundle arguments = getArguments();
        if (arguments != null) {
            binding.searchInput.setText(arguments.getString(ARG_QUERY, ""));
            if (arguments.getBoolean(ARG_HAS_CATEGORY)) {
                selectedCategoryId = arguments.getLong(ARG_CATEGORY_ID);
            }
        }
        bookAdapter = new BookGridAdapter(this);
        categoryAdapter = new CategoryChipAdapter(true, categoryId -> {
            selectedCategoryId = categoryId;
            search();
        });
        binding.bookGrid.setLayoutManager(new GridLayoutManager(
                requireContext(), UiUtils.bookGridSpanCount(requireContext())));
        binding.bookGrid.setAdapter(bookAdapter);
        binding.categoryList.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.categoryList.setAdapter(categoryAdapter);
        binding.retryButton.setOnClickListener(view -> search());
        binding.searchInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                search();
                return true;
            }
            return false;
        });
        binding.searchLayout.setEndIconOnClickListener(view -> search());
        search();
        return binding.getRoot();
    }

    private void search() {
        showLoading(true);
        application().libraryRepository().discover(
                text(binding.searchInput), selectedCategoryId, result -> {
                    if (!isAdded() || binding == null) return;
                    showLoading(false);
                    if (!result.isSuccess()) {
                        binding.errorState.setVisibility(View.VISIBLE);
                        binding.emptyState.setVisibility(View.GONE);
                        binding.bookGrid.setVisibility(View.GONE);
                        return;
                    }
                    categoryAdapter.submit(result.value.categories, selectedCategoryId);
                    bookAdapter.submit(result.value.books, result.value.favoriteIds);
                    boolean empty = result.value.books.isEmpty();
                    binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
                    binding.bookGrid.setVisibility(empty ? View.GONE : View.VISIBLE);
                    binding.errorState.setVisibility(View.GONE);
                });
    }

    @Override
    public void onOpenBook(Book book) {
        ((UserHomeActivity) requireActivity()).openBookDetails(book.id);
    }

    @Override
    public void onToggleFavorite(Book book) {
        application().libraryRepository().toggleFavorite(book.id, result -> {
            if (!isAdded() || binding == null) return;
            if (!result.isSuccess()) {
                Toast.makeText(requireContext(), R.string.error_database,
                        Toast.LENGTH_LONG).show();
            } else {
                bookAdapter.setFavorite(book.id, result.value);
            }
        });
    }

    private void showLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            binding.errorState.setVisibility(View.GONE);
            binding.emptyState.setVisibility(View.GONE);
            binding.bookGrid.setVisibility(View.GONE);
        }
    }

    private BookNestApplication application() {
        return (BookNestApplication) requireActivity().getApplication();
    }

    private static String text(android.widget.EditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
