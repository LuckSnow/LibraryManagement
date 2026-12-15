package com.example.librarymanagement.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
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
            binding.bookStatus.setBackgroundResource(book.published
                    ? R.drawable.bg_status_published : R.drawable.bg_status_draft);
            binding.bookStatus.setTextColor(ContextCompat.getColor(
                    binding.getRoot().getContext(), book.published
                            ? R.color.status_success : R.color.primary_strong));
            binding.bookCover.setContentDescription(binding.getRoot().getContext().getString(
                    R.string.book_cover_description, book.title));
            Glide.with(binding.bookCover)
                    .load(book.coverUrl)
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder)
                    .centerCrop()
                    .into(binding.bookCover);
            binding.moreButton.setEnabled(actionsEnabled);
            binding.moreButton.setOnClickListener(view -> showActions(view, book));
            binding.getRoot().setOnClickListener(view -> {
                if (actionsEnabled) listener.onEdit(book);
            });
        }

        private void showActions(View anchor, Book book) {
            PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
            menu.inflate(R.menu.menu_admin_book_actions);
            // Sách đã xuất bản hiển thị thao tác ẩn và ngược lại.
            menu.getMenu().findItem(R.id.action_toggle_published).setTitle(book.published
                    ? R.string.unpublish_book : R.string.publish_book);
            menu.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_edit) {
                    listener.onEdit(book);
                    return true;
                }
                if (id == R.id.action_toggle_published) {
                    listener.onTogglePublished(book);
                    return true;
                }
                if (id == R.id.action_delete) {
                    listener.onDelete(book);
                    return true;
                }
                return false;
            });
            menu.show();
        }
    }
}
