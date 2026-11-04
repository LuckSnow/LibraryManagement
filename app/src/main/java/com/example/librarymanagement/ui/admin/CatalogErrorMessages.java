package com.example.librarymanagement.ui.admin;

import androidx.annotation.StringRes;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.repository.BookRepository.CatalogError;

final class CatalogErrorMessages {
    private CatalogErrorMessages() {
    }

    @StringRes
    static int forError(CatalogError error) {
        if (error == null) return R.string.error_database;
        switch (error) {
            case UNAUTHORIZED: return R.string.error_unauthorized;
            case INVALID_BOOK: return R.string.error_invalid_book;
            case INVALID_COVER_URL: return R.string.error_invalid_cover_url;
            case INVALID_READER_SOURCE: return R.string.error_invalid_reader_source;
            case DUPLICATE_BOOK: return R.string.error_duplicate_book;
            case BOOK_NOT_FOUND: return R.string.error_book_not_found;
            case BOOK_IN_USE: return R.string.error_book_in_use;
            case INVALID_CATEGORY_SELECTION: return R.string.error_invalid_category_selection;
            case INVALID_CATEGORY: return R.string.error_invalid_category;
            case DUPLICATE_CATEGORY: return R.string.error_duplicate_category;
            case CATEGORY_NOT_FOUND: return R.string.error_category_not_found;
            case CATEGORY_IN_USE: return R.string.error_category_in_use;
            case DATABASE_ERROR:
            default: return R.string.error_database;
        }
    }
}
