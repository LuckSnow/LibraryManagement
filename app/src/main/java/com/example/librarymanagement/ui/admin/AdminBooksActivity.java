package com.example.librarymanagement.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityAdminBooksBinding;
import com.example.librarymanagement.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class AdminBooksActivity extends AdminProtectedActivity
        implements AdminBookAdapter.Listener {
    public static final String EXTRA_BOOK_ID = "book_id";
    private ActivityAdminBooksBinding binding;
    private AdminBookAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminBooksBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        adapter = new AdminBookAdapter(this);
        binding.bookList.setLayoutManager(new LinearLayoutManager(this));
        binding.bookList.setAdapter(adapter);
        binding.backButton.setOnClickListener(view -> finish());
        binding.addBookButton.setOnClickListener(view -> openEditor(0L));
        binding.retryButton.setOnClickListener(view -> loadBooks());
    }

    @Override
    protected void onAdminAuthorized(User admin) {
        loadBooks();
    }

    private void loadBooks() {
        binding.errorState.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        setLoading(true);
        application().bookRepository().listAdminBooks(result -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) {
                binding.bookList.setVisibility(View.GONE);
                binding.errorMessage.setText(CatalogErrorMessages.forError(result.error));
                binding.errorState.setVisibility(View.VISIBLE);
                return;
            }
            adapter.submit(result.value);
            binding.bookList.setVisibility(View.VISIBLE);
            binding.emptyState.setVisibility(result.value.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    // Mở màn hình thêm hoặc chỉnh sửa theo mã sách.
    private void openEditor(long bookId) {
    Intent intent = new Intent(this, BookEditorActivity.class);
    intent.putExtra(EXTRA_BOOK_ID, bookId);
    startActivity(intent);
    }

    @Override
    public void onEdit(Book book) {
        // Truyền mã sách được chọn để chỉnh sửa.
        openEditor(book.id);
    }


    @Override
    public void onTogglePublished(Book book) {
        setLoading(true);

        // Đảo trạng thái xuất bản hiện tại của sách.
        application().bookRepository().setPublished(
                book.id, !book.published, result -> {
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);

                    // Hiển thị lỗi hoặc cập nhật lại danh sách.
                    if (!result.isSuccess()) showError(result.error);
                    else loadBooks();
                });
    }


    @Override
    public void onDelete(Book book) {
        new MaterialAlertDialogBuilder(this) // Xác nhận xem là có thật sự muốn xóa sách không
                .setTitle(R.string.delete_book_title)
                .setMessage(getString(R.string.delete_book_message, book.title))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteBook(book.id))
                .show();
    }

    private void deleteBook(long bookId) {
        setLoading(true);
        application().bookRepository().deleteBook(bookId, result -> {// gọi đến tần nghiệp vụ để kiểm tra điều kiện xóa sách
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (!result.isSuccess()) showError(result.error);
            else {// thông báo thành công và tải lại danh sách
                Toast.makeText(this, R.string.book_deleted, Toast.LENGTH_SHORT).show();
                loadBooks();
            }
        });
    }

    private void showError(com.example.librarymanagement.data.repository.BookRepository.CatalogError error) {
        Toast.makeText(this, CatalogErrorMessages.forError(error), Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.addBookButton.setEnabled(!loading);
        if (adapter != null) adapter.setActionsEnabled(!loading);
    }
}
