package com.example.librarymanagement.data.local.dao;

import android.database.Cursor;

import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.local.model.User;

final class DaoMappers {
    private DaoMappers() {
    }

    static User user(Cursor cursor) {
        return new User(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("email")),
                cursor.getString(cursor.getColumnIndexOrThrow("full_name")),
                cursor.getString(cursor.getColumnIndexOrThrow("password_hash")),
                cursor.getString(cursor.getColumnIndexOrThrow("password_salt")),
                cursor.getInt(cursor.getColumnIndexOrThrow("password_iterations")),
                cursor.getString(cursor.getColumnIndexOrThrow("role")),
                cursor.getInt(cursor.getColumnIndexOrThrow("must_change_password")) == 1,
                cursor.getString(cursor.getColumnIndexOrThrow("avatar_uri")),
                cursor.getLong(cursor.getColumnIndexOrThrow("created_at")));
    }

    static Book book(Cursor cursor) {
        int gutendexColumn = cursor.getColumnIndexOrThrow("gutendex_id");
        Long gutendexId = cursor.isNull(gutendexColumn) ? null : cursor.getLong(gutendexColumn);
        int openLibraryColumn = cursor.getColumnIndexOrThrow("open_library_work_id");
        String openLibraryWorkId = cursor.isNull(openLibraryColumn)
                ? null : cursor.getString(openLibraryColumn);
        int publishYearColumn = cursor.getColumnIndexOrThrow("first_publish_year");
        Integer firstPublishYear = cursor.isNull(publishYearColumn)
                ? null : cursor.getInt(publishYearColumn);
        return new Book(
                cursor.getLong(cursor.getColumnIndexOrThrow("id")), gutendexId,
                openLibraryWorkId, firstPublishYear,
                cursor.getInt(cursor.getColumnIndexOrThrow("has_ebook")) == 1,
                cursor.getInt(cursor.getColumnIndexOrThrow("has_physical")) == 1,
                cursor.getString(cursor.getColumnIndexOrThrow("title")),
                cursor.getString(cursor.getColumnIndexOrThrow("author")),
                cursor.getString(cursor.getColumnIndexOrThrow("description")),
                cursor.getString(cursor.getColumnIndexOrThrow("cover_url")),
                cursor.getString(cursor.getColumnIndexOrThrow("language_code")),
                cursor.getInt(cursor.getColumnIndexOrThrow("download_count")),
                cursor.getString(cursor.getColumnIndexOrThrow("read_format")),
                cursor.getString(cursor.getColumnIndexOrThrow("read_url")),
                cursor.getString(cursor.getColumnIndexOrThrow("read_mime_type")),
                cursor.getString(cursor.getColumnIndexOrThrow("rights_status")),
                cursor.getInt(cursor.getColumnIndexOrThrow("is_readable")) == 1,
                cursor.getInt(cursor.getColumnIndexOrThrow("is_published")) == 1,
                cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
                cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")));
    }
}
