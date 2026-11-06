package com.example.librarymanagement.ui.user;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.librarymanagement.databinding.ItemFaqBinding;

import java.util.ArrayList;
import java.util.List;

final class FaqAdapter extends RecyclerView.Adapter<FaqAdapter.Holder> {
    static final class Item {
        final String question;
        final String answer;
        boolean expanded;
        Item(String question, String answer) { this.question = question; this.answer = answer; }
    }

    private final List<Item> items = new ArrayList<>();

    void submit(List<Item> values) {
        items.clear();
        items.addAll(values);
        notifyDataSetChanged();
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(ItemFaqBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override public int getItemCount() { return items.size(); }

    final class Holder extends RecyclerView.ViewHolder {
        private final ItemFaqBinding binding;
        Holder(ItemFaqBinding binding) { super(binding.getRoot()); this.binding = binding; }
        void bind(Item item) {
            binding.question.setText(item.question);
            binding.answer.setText(item.answer);
            binding.answer.setVisibility(item.expanded ? View.VISIBLE : View.GONE);
            binding.indicator.setRotation(item.expanded ? 90f : 0f);
            binding.getRoot().setOnClickListener(view -> {
                item.expanded = !item.expanded;
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) notifyItemChanged(position);
            });
        }
    }
}
