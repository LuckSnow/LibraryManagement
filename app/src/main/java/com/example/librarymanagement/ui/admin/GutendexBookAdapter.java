package com.example.librarymanagement.ui.admin;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.remote.dto.GutendexBookDto;
import com.example.librarymanagement.data.repository.GutendexRepository;
import com.example.librarymanagement.data.repository.GutendexRepository.EbookSource;
import com.example.librarymanagement.databinding.ItemGutendexBookBinding;
import com.example.librarymanagement.databinding.ItemGutendexFooterBinding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class GutendexBookAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_BOOK = 0;
    private static final int TYPE_FOOTER = 1;

    interface Listener {
        void onPreview(GutendexBookDto book);
        void onImport(GutendexBookDto book);
        void onRetryLoadMore();
    }

    private final Listener listener;
    private final List<GutendexBookDto> books = new ArrayList<>();
    private final Set<Long> bookIds = new HashSet<>();
    private final Set<Long> importedIds = new HashSet<>();
    private boolean footerVisible;
    private boolean footerError;
    @StringRes private int footerErrorMessage = R.string.error_gutendex_response;

    GutendexBookAdapter(Listener listener) {
        this.listener = listener;
    }

    void replace(List<GutendexBookDto> items, Set<Long> imported) {
        books.clear();
        bookIds.clear();
        importedIds.clear();
        addUnique(items);
        if (imported != null) importedIds.addAll(imported);
        footerVisible = false;
        footerError = false;
        notifyDataSetChanged();
    }

    void append(List<GutendexBookDto> items, Set<Long> imported) {
        int start = books.size();
        addUnique(items);
        if (imported != null) importedIds.addAll(imported);
        int added = books.size() - start;
        if (added > 0) notifyItemRangeInserted(start, added);
    }

    void markImported(long gutenbergId) {
        importedIds.add(gutenbergId);
        for (int index = 0; index < books.size(); index++) {
            if (books.get(index).id == gutenbergId) {
                notifyItemChanged(index);
                return;
            }
        }
    }

    void showLoadingFooter() {
        showFooter(false);
    }

    void showErrorFooter(@StringRes int message) {
        footerErrorMessage = message;
        showFooter(true);
    }

    void hideFooter() {
        if (!footerVisible) return;
        int footerPosition = books.size();
        footerVisible = false;
        footerError = false;
        notifyItemRemoved(footerPosition);
    }

    boolean isEmpty() {
        return books.isEmpty();
    }

    private void showFooter(boolean error) {
        if (!footerVisible) {
            footerVisible = true;
            footerError = error;
            notifyItemInserted(books.size());
        } else if (footerError != error) {
            footerError = error;
            notifyItemChanged(books.size());
        }
    }

    private void addUnique(List<GutendexBookDto> items) {
        if (items == null) return;
        for (GutendexBookDto book : items) {
            if (book != null && book.id > 0L && bookIds.add(book.id)) books.add(book);
        }
    }

    @Override
    public int getItemViewType(int position) {
        return position < books.size() ? TYPE_BOOK : TYPE_FOOTER;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_FOOTER) {
            return new FooterHolder(ItemGutendexFooterBinding.inflate(inflater, parent, false));
        }
        return new BookHolder(ItemGutendexBookBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof BookHolder) {
            ((BookHolder) holder).bind(books.get(position));
        } else {
            ((FooterHolder) holder).bind();
        }
    }

    @Override
    public int getItemCount() {
        return books.size() + (footerVisible ? 1 : 0);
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
            boolean imported = importedIds.contains(book.id);
            boolean importable = source != null && Boolean.FALSE.equals(book.copyright);
            binding.bookTitle.setText(book.title);
            binding.bookAuthor.setText(GutendexRepository.joinAuthors(book.authors));
            binding.bookMetadata.setText(context.getString(
                    R.string.gutendex_result_metadata, book.id, book.downloadCount));
            if (imported) {
                binding.ebookStatus.setText(R.string.gutendex_already_imported);
            } else if (importable) {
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
            binding.importButton.setText(imported
                    ? R.string.gutendex_imported : R.string.import_book);
            binding.importButton.setEnabled(!imported && importable);
            binding.importButton.setOnClickListener(view -> listener.onImport(book));
            binding.getRoot().setOnClickListener(view -> listener.onPreview(book));
            binding.bookCover.setContentDescription(context.getString(
                    R.string.book_cover_description, book.title));
            Glide.with(binding.bookCover)
                    .load(GutendexRepository.coverUrl(book))
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder)
                    .centerCrop()
                    .into(binding.bookCover);
        }
    }

    final class FooterHolder extends RecyclerView.ViewHolder {
        private final ItemGutendexFooterBinding binding;

        FooterHolder(ItemGutendexFooterBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind() {
            binding.footerProgress.setVisibility(footerError ? View.GONE : View.VISIBLE);
            binding.footerMessage.setVisibility(footerError ? View.VISIBLE : View.GONE);
            binding.footerMessage.setText(footerErrorMessage);
            binding.footerRetry.setVisibility(footerError ? View.VISIBLE : View.GONE);
            binding.footerRetry.setOnClickListener(view -> listener.onRetryLoadMore());
        }
    }
}
