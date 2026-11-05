# 03 — SQLite database design

## Implementation
Database filename: `booknest.db`; schema v4. `DatabaseHelper extends SQLiteOpenHelper`. Enable foreign keys in `onConfigure` (`db.setForeignKeyConstraintsEnabled(true)`). Use English identifiers, parameterized `selectionArgs` or prepared statements, `ContentValues`, transactions and try-with-resources for `Cursor`. Never execute database calls on UI thread.

## Schema v4
```sql
CREATE TABLE users (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 email TEXT NOT NULL UNIQUE COLLATE NOCASE,
 full_name TEXT NOT NULL,
 password_hash TEXT NOT NULL,
 password_salt TEXT NOT NULL,
 password_iterations INTEGER NOT NULL,
 role TEXT NOT NULL CHECK(role IN ('ADMIN','USER')),
 must_change_password INTEGER NOT NULL DEFAULT 0 CHECK(must_change_password IN (0,1)),
 created_at INTEGER NOT NULL
);
CREATE TABLE categories (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 name TEXT NOT NULL UNIQUE COLLATE NOCASE,
 description TEXT
);
CREATE TABLE books (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 gutendex_id INTEGER UNIQUE,
 open_library_work_id TEXT,
 first_publish_year INTEGER,
 has_ebook INTEGER NOT NULL DEFAULT 0 CHECK(has_ebook IN (0,1)),
 has_physical INTEGER NOT NULL DEFAULT 0 CHECK(has_physical IN (0,1)),
 title TEXT NOT NULL,
 author TEXT NOT NULL DEFAULT 'Unknown',
 description TEXT,
 cover_url TEXT,
 language_code TEXT,
 download_count INTEGER NOT NULL DEFAULT 0,
 read_format TEXT,
 read_url TEXT,
 read_mime_type TEXT,
 rights_status TEXT NOT NULL DEFAULT 'UNVERIFIED'
   CHECK(rights_status IN ('UNVERIFIED','APPROVED','REJECTED')),
 is_readable INTEGER NOT NULL DEFAULT 0 CHECK(is_readable IN (0,1)),
 is_published INTEGER NOT NULL DEFAULT 0 CHECK(is_published IN (0,1)),
 created_at INTEGER NOT NULL,
 updated_at INTEGER NOT NULL
);
CREATE TABLE book_categories (
 book_id INTEGER NOT NULL,
 category_id INTEGER NOT NULL,
 PRIMARY KEY(book_id, category_id),
 FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE,
 FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE RESTRICT
);
CREATE TABLE favorites (
 user_id INTEGER NOT NULL,
 book_id INTEGER NOT NULL,
 created_at INTEGER NOT NULL,
 PRIMARY KEY(user_id, book_id),
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE,
 FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE
);
CREATE TABLE user_library (
 user_id INTEGER NOT NULL,
 book_id INTEGER NOT NULL,
 reading_status TEXT NOT NULL DEFAULT 'WANT_TO_READ'
   CHECK(reading_status IN ('WANT_TO_READ','READING','FINISHED')),
 added_at INTEGER NOT NULL,
 updated_at INTEGER NOT NULL,
 PRIMARY KEY(user_id, book_id),
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE,
 FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE
);
CREATE TABLE reading_progress (
 user_id INTEGER NOT NULL,
 book_id INTEGER NOT NULL,
 locator TEXT NOT NULL DEFAULT '0',
 progress_percent REAL NOT NULL DEFAULT 0
   CHECK(progress_percent >= 0 AND progress_percent <= 100),
 updated_at INTEGER NOT NULL,
 PRIMARY KEY(user_id, book_id),
 FOREIGN KEY(user_id, book_id) REFERENCES user_library(user_id, book_id) ON DELETE CASCADE
);
CREATE INDEX idx_books_published ON books(is_published, updated_at);
CREATE INDEX idx_books_title ON books(title);
CREATE INDEX idx_books_author ON books(author);
CREATE UNIQUE INDEX idx_books_open_library_work_id ON books(open_library_work_id);
CREATE INDEX idx_book_categories_category ON book_categories(category_id);
CREATE INDEX idx_favorites_book ON favorites(book_id);
CREATE INDEX idx_library_book ON user_library(book_id);
```

## DAO contracts
- `UserDao`: `insertUser`, `findByEmail`, `findById`, `updatePassword`; public registration must set role USER in trusted logic.
- `BookDao`: `insertDraft`, `insertGutendexDraft`, `updateLegacyGutendexEpubSource`, `updateBook`, `deleteBook`, `findById`, `findByGutendexId`, `findByOpenLibraryWorkId` for preserved legacy records, `listAdminBooks`, `listPublishedBooks`, `searchPublishedBooks`, `setPublished`.
- `CategoryDao`: `insert`, `update`, `delete`, `listAll`; `BookCategoryDao.replaceCategories` in transaction.
- `FavoriteDao`: `add`, `remove`, `exists`, `listForUser` with published-book JOIN.
- `UserLibraryDao`: `add`, `remove`, `setStatus`, `exists`, `listForUser`, `listEntriesForUser` and `findEntry` with published-book JOIN.
- `ReadingProgressDao`: `upsert`, `upsertAndSetLibraryStatus`, `get`, `listContinueReading`; require matching library membership and published book. Progress and reading-status updates are transactional.

## Data integrity and migration
- Import book + category links atomically; rollback on error.
- Re-import of the same `gutendex_id` must not duplicate; show a Vietnamese duplicate message. Existing `open_library_work_id` uniqueness remains intact.
- Migration v1 -> v2 adds `open_library_work_id`, `first_publish_year` and its unique index without dropping or rewriting any table. Existing `gutendex_id` values and imported Gutendex books remain untouched.
- Migration v2 -> v3 adds `has_ebook` and `has_physical` with a safe default of `0`.
- Migration v3 -> v4 adds nullable `read_mime_type`; existing books, account data, favorites, library entries, progress and publication state remain unchanged.
- EPUB-only uses the existing `read_format`, `read_url` and `read_mime_type` columns (`EPUB`, HTTPS URL, `application/epub+zip`), so it requires no destructive schema migration. A legacy Gutendex TXT/HTML source may be updated in place only when the same verified `gutendex_id` is returned by Gutendex with a valid EPUB URL; all IDs, publication state and user relations stay unchanged.
- New progress locators use `epub:{spineIndex}:{scrollRatio}`. Existing `char:{offset}` rows are preserved but are not interpreted as equivalent EPUB positions; the first EPUB reading session starts at its beginning and replaces that user's locator only after real EPUB progress is saved.
- Removing personal-library entry cascades reading_progress but not favorite or catalog book.
- Deleting catalog book cascades user references; require confirmation and prefer unpublish.
- `onUpgrade` must migrate data incrementally; never drop tables as a generic upgrade strategy.
- Password: PBKDF2WithHmacSHA256, cryptographically random per-user salt (>=16 bytes), stored iteration count, constant-time hash comparison; use an Android-compatible implementation and handle unsupported algorithms safely.
