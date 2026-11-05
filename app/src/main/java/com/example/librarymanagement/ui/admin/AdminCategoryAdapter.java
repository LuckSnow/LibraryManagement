package com.example.librarymanagement.ui.admin;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.databinding.ItemAdminCategoryBinding;

import java.util.ArrayList;
import java.util.List;

final class AdminCategoryAdapter
        extends RecyclerView.Adapter<AdminCategoryAdapter.CategoryViewHolder> {
    interface Listener {
        void onEdit(Category category);
        void onDelete(Category category);
    }

    private final List<Category> items = new ArrayList<>();
    private final Listener listener;
    private boolean actionsEnabled = true;

    AdminCategoryAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<Category> categories) {
        items.clear();
        items.addAll(categories);
        notifyDataSetChanged();
    }

    void setActionsEnabled(boolean enabled) {
        if (actionsEnabled == enabled) return;
        actionsEnabled = enabled;
        notifyItemRangeChanged(0, items.size());
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminCategoryBinding binding = ItemAdminCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CategoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class CategoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemAdminCategoryBinding binding;

        CategoryViewHolder(ItemAdminCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Category category) {
            binding.categoryName.setText(category.name);
            binding.categoryDescription.setText(category.description == null ? "" : category.description);
            binding.editButton.setEnabled(actionsEnabled);
            binding.deleteButton.setEnabled(actionsEnabled);
            binding.editButton.setOnClickListener(view -> listener.onEdit(category));
            binding.deleteButton.setOnClickListener(view -> listener.onDelete(category));
        }
    }
}
