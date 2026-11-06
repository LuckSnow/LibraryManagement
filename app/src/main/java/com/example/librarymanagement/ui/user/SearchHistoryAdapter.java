package com.example.librarymanagement.ui.user;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.librarymanagement.data.local.model.SearchHistory;
import com.example.librarymanagement.databinding.ItemSearchHistoryBinding;

import java.util.ArrayList;
import java.util.List;

final class SearchHistoryAdapter
        extends RecyclerView.Adapter<SearchHistoryAdapter.HistoryHolder> {
    interface Listener {
        void onSearch(SearchHistory item);
        void onDelete(SearchHistory item);
    }

    private final Listener listener;
    private final List<SearchHistory> items = new ArrayList<>();

    SearchHistoryAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<SearchHistory> values) {
        items.clear();
        if (values != null) items.addAll(values);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new HistoryHolder(ItemSearchHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class HistoryHolder extends RecyclerView.ViewHolder {
        private final ItemSearchHistoryBinding binding;

        HistoryHolder(ItemSearchHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(SearchHistory item) {
            binding.keyword.setText(item.keyword);
            binding.getRoot().setOnClickListener(view -> listener.onSearch(item));
            binding.deleteButton.setOnClickListener(view -> listener.onDelete(item));
        }
    }
}
