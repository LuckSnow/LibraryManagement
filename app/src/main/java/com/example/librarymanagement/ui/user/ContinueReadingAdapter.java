package com.example.librarymanagement.ui.user;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.LibraryBook;
import com.example.librarymanagement.databinding.ItemContinueReadingBinding;

import java.util.ArrayList;
import java.util.List;

final class ContinueReadingAdapter
        extends RecyclerView.Adapter<ContinueReadingAdapter.EntryHolder> {
    interface Listener {
        void onContinueReading(LibraryBook entry);
    }

    private final Listener listener;
    private final List<LibraryBook> entries = new ArrayList<>();

    ContinueReadingAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<LibraryBook> values) {
        entries.clear();
        if (values != null) entries.addAll(values);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EntryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemContinueReadingBinding binding = ItemContinueReadingBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        int available = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
        if (available <= 0) available = parent.getResources().getDisplayMetrics().widthPixels;
        ViewGroup.LayoutParams params = binding.getRoot().getLayoutParams();
        params.width = Math.max(dp(parent, 208),
                Math.min(dp(parent, 280), Math.round(available * 0.78f)));
        binding.getRoot().setLayoutParams(params);
        return new EntryHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryHolder holder, int position) {
        holder.bind(entries.get(position));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    final class EntryHolder extends RecyclerView.ViewHolder {
        private final ItemContinueReadingBinding binding;

        EntryHolder(ItemContinueReadingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(LibraryBook entry) {
            binding.bookTitle.setText(entry.book.title);
            binding.bookAuthor.setText(entry.book.author);
            int percent = entry.progress == null ? 0
                    : (int) Math.round(entry.progress.progressPercent);
            binding.readingProgress.setProgressCompat(percent, false);
            binding.progressText.setText(binding.getRoot().getContext().getString(
                    R.string.reading_progress_percent, percent));
            Glide.with(binding.bookCover).load(entry.book.coverUrl)
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder).centerCrop().into(binding.bookCover);
            binding.getRoot().setOnClickListener(view -> listener.onContinueReading(entry));
        }
    }

    private static int dp(ViewGroup view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
