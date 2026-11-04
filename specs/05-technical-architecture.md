# 05 — Technical architecture and Open Library integration

## Suggested packages (adapt to existing applicationId)
```text
com.example.booknest/
  data/local/DatabaseHelper.java
  data/local/dao/{UserDao,BookDao,CategoryDao,BookCategoryDao,FavoriteDao,UserLibraryDao,ReadingProgressDao}.java
  data/local/model/{User,Book,Category,Favorite,UserLibrary,ReadingProgress}.java
  data/remote/OpenLibraryApi.java
  data/remote/dto/{OpenLibrarySearchResponse,OpenLibraryBookDto,OpenLibraryWorkDto}.java
  data/repository/{AuthRepository,BookRepository,LibraryRepository,OpenLibraryRepository}.java
  domain/{SessionManager,PasswordHasher,AuthorizationGuard,ReaderEligibility}.java
  ui/auth/; ui/admin/; ui/user/; ui/reader/
  util/{AppExecutors,Result}.java
```

## Open Library API
Base URL `https://openlibrary.org/`. Retrofit endpoints are `GET /search.json?q={query}&page={page}&limit={limit}` and `GET /works/{workId}.json`. Search pages start at 1. Parse `numFound`, `docs`, and common work fields including `key`, `title`, `author_name`, `first_publish_year`, `cover_i`, `language`, and `subject`. Work details may add description, covers and subjects. Preserve source metadata and handle missing optional fields.

Cover URLs are derived only from numeric cover IDs using `https://covers.openlibrary.org/b/id/{coverId}-M.jpg`. Open Library search and Work metadata are not full-text ebook URLs.

## Import mapping
- Normalized Work ID from `key` -> `books.open_library_work_id`; `title` -> `title`; `author_name[]` joined -> `author`.
- `first_publish_year` -> `books.first_publish_year`; first `language` entry -> `language_code`; `cover_i` or first valid Work cover -> `cover_url`.
- Work description is stored only when returned by the API; do not fabricate summaries.
- Open Library subjects are preview metadata only; Admin reviews local category mapping, and import does not automatically create categories.
- Import never maps preview, lending, availability, metadata or Work page URLs to `read_url`.
- Initial values are `read_format=NULL`, `read_url=NULL`, `rights_status=UNVERIFIED`, `is_readable=0`, `is_published=0`.
- Keep the legacy `gutendex_id` column and all existing rows during the v1 -> v2 migration.

## Reader security and functionality
- MVP reader supports UTF-8 plain text and safe HTML rendering. For HTML, sanitize or restrict active content: disable JavaScript, file access and arbitrary navigation if WebView is used; do not execute untrusted scripts. Prefer text extraction/rendering when feasible.
- Validate HTTPS ebook URL and allowed host; do not treat arbitrary imported URL as safe.
- Save a stable locator (e.g. scroll offset or text position) and percentage where feasible; resume should be tested for each format.
- Remote ebooks may need Internet. Optional offline cache is future work, not guaranteed by SQLite.

## Threading, state and security
- Execute DAO and network operations in background ExecutorService; post results to main thread. Do not use `allowMainThreadQueries`.
- Use `SharedPreferences` for userId/session and theme only. On app launch validate saved userId exists; never persist plaintext passwords.
- PasswordHasher uses PBKDF2WithHmacSHA256, per-user secure salt, stored iterations and constant-time comparison.
- The debug build reads the demo Admin password from an ignored local property and exposes it only through generated build configuration for startup seeding. Release configuration must not contain the demo password. Seeding runs on the database executor and is transactional/idempotent. It never duplicates an Admin; a legacy Phase 2 Admin may be updated in place to the default demo identity while preserving the same database row and all unrelated data.
- SQLite foreign keys enabled, `Cursor` closed, selection args bound, transactions for multi-table changes.
- Avoid logging credentials, tokens, ebook body, sensitive user data. Set backup policy consciously for local credentials.
- No cloud synchronization; one installation means one local shared catalog.
