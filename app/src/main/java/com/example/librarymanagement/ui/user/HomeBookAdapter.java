package com.example.librarymanagement.ui.user;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.databinding.ItemBookHomeBinding;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class HomeBookAdapter extends RecyclerView.Adapter<HomeBookAdapter.BookHolder> {
    interface Listener {
        void onOpenBook(Book book);
        void onToggleFavorite(Book book);
    }

    private final Listener listener;
    private final List<Book> books = new ArrayList<>();
    private final Set<Long> favoriteIds = new LinkedHashSet<>();

    HomeBookAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<Book> values, Set<Long> favorites) {
        books.clear();
        if (values != null) books.addAll(values);
        favoriteIds.clear();
        if (favorites != null) favoriteIds.addAll(favorites);
        notifyDataSetChanged();
    }

    void setFavorite(long bookId, boolean favorite) {
        if (favorite) favoriteIds.add(bookId); else favoriteIds.remove(bookId);
        for (int index = 0; index < books.size(); index++) {
            if (books.get(index).id == bookId) notifyItemChanged(index);
        }
    }

    @NonNull
    @Override
    public BookHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBookHomeBinding binding = ItemBookHomeBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        int horizontalPadding = parent.getPaddingLeft() + parent.getPaddingRight();
        int availableWidth = parent.getWidth() - horizontalPadding;
        if (availableWidth <= 0) {
            availableWidth = parent.getResources().getDisplayMetrics().widthPixels
                    - horizontalPadding;
        }
        int minWidth = dp(parent, 120);
        int maxWidth = dp(parent, 156);
        int responsiveWidth = Math.round(availableWidth * 0.44f);
        ViewGroup.LayoutParams params = binding.getRoot().getLayoutParams();
        params.width = Math.max(minWidth, Math.min(maxWidth, responsiveWidth));
        binding.getRoot().setLayoutParams(params);
        return new BookHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BookHolder holder, int position) {
        holder.bind(books.get(position));
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    final class BookHolder extends RecyclerView.ViewHolder {
        private final ItemBookHomeBinding binding;

        BookHolder(ItemBookHomeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Book book) {
            binding.bookCoverContainer.post(() -> {
                int coverWidth = binding.bookCoverContainer.getWidth();
                if (coverWidth <= 0) return;
                ViewGroup.LayoutParams params = binding.bookCoverContainer.getLayoutParams();
                int expectedHeight = coverWidth * 3 / 2;
                if (params.height != expectedHeight) {
                    params.height = expectedHeight;
                    binding.bookCoverContainer.setLayoutParams(params);
                }
            });
            binding.bookTitle.setText(book.title);
            binding.bookAuthor.setText(book.author);
            binding.ebookTag.setVisibility(book.hasEbook ? View.VISIBLE : View.GONE);
            binding.physicalTag.setVisibility(book.hasPhysical ? View.VISIBLE : View.GONE);
            binding.tagRow.setVisibility(book.hasEbook || book.hasPhysical
                    ? View.VISIBLE : View.GONE);
            boolean favorite = favoriteIds.contains(book.id);
            binding.favoriteButton.setImageResource(favorite
                    ? R.drawable.ic_favorite_24 : R.drawable.ic_favorite_border_24);
            binding.favoriteButton.setContentDescription(binding.getRoot().getContext().getString(
                    favorite ? R.string.remove_favorite : R.string.add_favorite));
            Glide.with(binding.bookCover)
                    .load(book.coverUrl)
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder)
                    .centerCrop()
                    .into(binding.bookCover);
            binding.favoriteButton.setOnClickListener(view -> listener.onToggleFavorite(book));
            binding.getRoot().setOnClickListener(view -> listener.onOpenBook(book));
        }
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
