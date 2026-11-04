package com.example.librarymanagement.ui.user;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.LibraryBook;
import com.example.librarymanagement.data.repository.LibraryRepository;
import com.example.librarymanagement.databinding.ItemLibraryBookBinding;
import com.example.librarymanagement.domain.ReaderEligibility;

import java.util.ArrayList;
import java.util.List;

final class LibraryBookAdapter
        extends RecyclerView.Adapter<LibraryBookAdapter.EntryHolder> {
    interface Listener {
        void onOpenDetails(LibraryBook entry);
        void onRead(LibraryBook entry);
        void onRemove(LibraryBook entry);
        void onChangeStatus(LibraryBook entry);
    }

    private final Listener listener;
    private final List<LibraryBook> entries = new ArrayList<>();

    LibraryBookAdapter(Listener listener) {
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
        return new EntryHolder(ItemLibraryBookBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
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
        private final ItemLibraryBookBinding binding;

        EntryHolder(ItemLibraryBookBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(LibraryBook entry) {
            binding.bookCoverContainer.post(() -> {
                int width = binding.bookCoverContainer.getWidth();
                if (width <= 0) return;
                ViewGroup.LayoutParams params = binding.bookCoverContainer.getLayoutParams();
                int height = width * 3 / 2;
                if (params.height != height) {
                    params.height = height;
                    binding.bookCoverContainer.setLayoutParams(params);
                }
            });
            binding.bookTitle.setText(entry.book.title);
            binding.bookAuthor.setText(entry.book.author);
            binding.status.setText(statusLabel(entry.readingStatus));
            boolean hasProgress = entry.progress != null;
            binding.progressGroup.setVisibility(hasProgress ? View.VISIBLE : View.GONE);
            if (hasProgress) {
                int percent = (int) Math.round(entry.progress.progressPercent);
                binding.readingProgress.setProgressCompat(percent, false);
                binding.progressText.setText(binding.getRoot().getContext().getString(
                        R.string.reading_progress_short, percent));
            }
            boolean readable = ReaderEligibility.isEligible(entry.book);
            binding.readButton.setVisibility(readable ? View.VISIBLE : View.GONE);
            binding.readButton.setText(hasProgress
                    ? R.string.continue_reading_action : R.string.read_book);
            Glide.with(binding.bookCover).load(entry.book.coverUrl)
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder).centerCrop().into(binding.bookCover);
            binding.getRoot().setOnClickListener(view -> listener.onOpenDetails(entry));
            binding.readButton.setOnClickListener(view -> listener.onRead(entry));
            binding.removeButton.setOnClickListener(view -> listener.onRemove(entry));
            binding.statusButton.setOnClickListener(view -> listener.onChangeStatus(entry));
        }

        private int statusLabel(String status) {
            if (LibraryRepository.STATUS_READING.equals(status)) return R.string.status_reading;
            if (LibraryRepository.STATUS_FINISHED.equals(status)) return R.string.status_finished;
            return R.string.status_want_to_read;
        }
    }
}
