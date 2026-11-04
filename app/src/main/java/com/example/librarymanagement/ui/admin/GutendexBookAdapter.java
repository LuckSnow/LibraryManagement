package com.example.librarymanagement.ui.admin;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.remote.dto.GutendexBookDto;
import com.example.librarymanagement.data.repository.GutendexRepository;
import com.example.librarymanagement.data.repository.GutendexRepository.EbookSource;
import com.example.librarymanagement.databinding.ItemGutendexBookBinding;

import java.util.ArrayList;
import java.util.List;

final class GutendexBookAdapter
        extends RecyclerView.Adapter<GutendexBookAdapter.BookHolder> {
    interface Listener {
        void onPreview(GutendexBookDto book);
    }

    private final Listener listener;
    private final List<GutendexBookDto> books = new ArrayList<>();

    GutendexBookAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<GutendexBookDto> items) {
        books.clear();
        if (items != null) books.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new BookHolder(ItemGutendexBookBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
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
        private final ItemGutendexBookBinding binding;

        BookHolder(ItemGutendexBookBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(GutendexBookDto book) {
            Context context = binding.getRoot().getContext();
            EbookSource source = GutendexRepository.selectReadableSource(book);
            binding.bookTitle.setText(book.title);
            binding.bookAuthor.setText(GutendexRepository.joinAuthors(book.authors));
            binding.bookMetadata.setText(context.getString(
                    R.string.gutendex_result_metadata, book.id, book.downloadCount));
            if (source != null && Boolean.FALSE.equals(book.copyright)) {
                binding.ebookStatus.setText(context.getString(
                        R.string.gutendex_readable_format, source.format, source.mimeType));
            } else if (source != null) {
                binding.ebookStatus.setText(context.getString(
                        R.string.gutendex_format_rights_unavailable,
                        source.format, source.mimeType));
            } else if (GutendexRepository.hasEpub(book)) {
                binding.ebookStatus.setText(R.string.gutendex_epub_unsupported);
            } else {
                binding.ebookStatus.setText(R.string.gutendex_no_supported_ebook);
            }
            binding.bookCover.setContentDescription(context.getString(
                    R.string.book_cover_description, book.title));
            Glide.with(binding.bookCover)
                    .load(GutendexRepository.coverUrl(book))
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder)
                    .centerCrop()
                    .into(binding.bookCover);
            binding.previewButton.setOnClickListener(view -> listener.onPreview(book));
            binding.getRoot().setOnClickListener(view -> listener.onPreview(book));
        }
    }
}
