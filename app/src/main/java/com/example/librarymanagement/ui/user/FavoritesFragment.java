package com.example.librarymanagement.ui.user;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.librarymanagement.BookNestApplication;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.databinding.FragmentFavoritesBinding;
import com.example.librarymanagement.ui.UiUtils;

public final class FavoritesFragment extends Fragment implements BookGridAdapter.Listener {
    private FragmentFavoritesBinding binding;
    private BookGridAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFavoritesBinding.inflate(inflater, container, false);
        adapter = new BookGridAdapter(this);
        binding.bookGrid.setLayoutManager(new GridLayoutManager(
                requireContext(), UiUtils.bookGridSpanCount(requireContext())));
        binding.bookGrid.setAdapter(adapter);
        binding.retryButton.setOnClickListener(view -> loadFavorites());
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFavorites();
    }

    private void loadFavorites() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.errorState.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        binding.bookGrid.setVisibility(View.GONE);
        application().libraryRepository().listFavorites(result -> {
            if (!isAdded() || binding == null) return;
            binding.progress.setVisibility(View.GONE);
            if (!result.isSuccess()) {
                binding.errorState.setVisibility(View.VISIBLE);
                binding.emptyState.setVisibility(View.GONE);
                binding.bookGrid.setVisibility(View.GONE);
                return;
            }
            adapter.submit(result.value.books, result.value.favoriteIds);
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
                loadFavorites();
            }
        });
    }

    private BookNestApplication application() {
        return (BookNestApplication) requireActivity().getApplication();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
