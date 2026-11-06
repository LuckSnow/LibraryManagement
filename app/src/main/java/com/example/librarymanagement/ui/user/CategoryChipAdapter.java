package com.example.librarymanagement.ui.user;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Category;
import com.example.librarymanagement.databinding.ItemCategoryChipBinding;

import java.util.ArrayList;
import java.util.List;

final class CategoryChipAdapter
        extends RecyclerView.Adapter<CategoryChipAdapter.CategoryHolder> {
    interface Listener {
        void onCategorySelected(Long categoryId);
    }

    private final Listener listener;
    private final boolean includeAll;
    private final List<Category> categories = new ArrayList<>();
    private Long selectedId;

    CategoryChipAdapter(boolean includeAll, Listener listener) {
        this.includeAll = includeAll;
        this.listener = listener;
    }

    void submit(List<Category> values, Long selectedId) {
        categories.clear();
        if (values != null) categories.addAll(values);
        this.selectedId = selectedId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new CategoryHolder(ItemCategoryChipBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryHolder holder, int position) {
        boolean allItem = includeAll && position == 0;
        Category category = allItem ? null : categories.get(position - (includeAll ? 1 : 0));
        if (allItem) {
            holder.binding.categoryButton.setText(R.string.all_categories);
        } else {
            holder.binding.categoryButton.setText(category.name);
        }
        holder.binding.getRoot().setContentDescription(
                holder.binding.categoryButton.getText());
        holder.binding.categoryButton.setChecked(allItem
                ? selectedId == null : Long.valueOf(category.id).equals(selectedId));
        holder.binding.getRoot().setOnClickListener(view -> {
            selectedId = category == null ? null : category.id;
            notifyDataSetChanged();
            listener.onCategorySelected(selectedId);
        });
    }

    @Override
    public int getItemCount() {
        return categories.size() + (includeAll ? 1 : 0);
    }

    static final class CategoryHolder extends RecyclerView.ViewHolder {
        final ItemCategoryChipBinding binding;

        CategoryHolder(ItemCategoryChipBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
