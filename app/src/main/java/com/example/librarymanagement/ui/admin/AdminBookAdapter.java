package com.example.librarymanagement.ui.admin;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.databinding.ItemAdminBookBinding;

import java.util.ArrayList;
import java.util.List;

final class AdminBookAdapter extends RecyclerView.Adapter<AdminBookAdapter.BookViewHolder> {
    interface Listener {
        void onEdit(Book book);
        void onTogglePublished(Book book);
        void onDelete(Book book);
    }

    private final List<Book> items = new ArrayList<>();
    private final Listener listener;
    private boolean actionsEnabled = true;

    AdminBookAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<Book> books) {
        items.clear();
        items.addAll(books);
        notifyDataSetChanged();
    }

    void setActionsEnabled(boolean enabled) {
        if (actionsEnabled == enabled) return;
        actionsEnabled = enabled;
        notifyItemRangeChanged(0, items.size());
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminBookBinding binding = ItemAdminBookBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new BookViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BookViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class BookViewHolder extends RecyclerView.ViewHolder {
        private final ItemAdminBookBinding binding;

        BookViewHolder(ItemAdminBookBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Book book) {
            binding.bookTitle.setText(book.title);
            binding.bookAuthor.setText(book.author);
            binding.bookStatus.setText(book.published
                    ? R.string.book_status_published : R.string.book_status_draft);
            binding.togglePublishedButton.setText(book.published
                    ? R.string.unpublish_book : R.string.publish_book);
            binding.editButton.setEnabled(actionsEnabled);
            binding.togglePublishedButton.setEnabled(actionsEnabled);
            binding.deleteButton.setEnabled(actionsEnabled);
            binding.editButton.setOnClickListener(view -> listener.onEdit(book));
            binding.togglePublishedButton.setOnClickListener(
                    view -> listener.onTogglePublished(book));
            binding.deleteButton.setOnClickListener(view -> listener.onDelete(book));
        }
    }
}
