# 05 — Technical architecture and Gutendex integration

## Suggested packages (adapt to existing applicationId)
```text
com.example.booknest/
  data/local/DatabaseHelper.java
  data/local/dao/{UserDao,BookDao,CategoryDao,BookCategoryDao,FavoriteDao,UserLibraryDao,ReadingProgressDao}.java
  data/local/model/{User,Book,Category,Favorite,UserLibrary,ReadingProgress}.java
  data/remote/GutendexApi.java
  data/remote/dto/{GutendexSearchResponse,GutendexBookDto}.java
  data/repository/{AuthRepository,BookRepository,LibraryRepository,GutendexRepository}.java
  domain/{SessionManager,PasswordHasher,AuthorizationGuard,ReaderEligibility}.java
  ui/auth/; ui/admin/; ui/user/; ui/reader/
  util/{AppExecutors,Result}.java
```

## Gutendex API
Base URL `https://gutendex.com/`. Retrofit endpoints are `GET /books/?search={query}&page={page}`, `GET /books/?ids={id}` for numeric lookup, and `GET /books/{id}`. Parse `count`, `next`, `previous`, and book fields including `id`, `title`, `authors`, `languages`, `subjects`, `summaries`, `copyright`, `formats`, `media_type` and `download_count`. Preserve source metadata and handle missing optional fields.

`formats` maps MIME types to Project Gutenberg URLs. Cover uses an `image/*` entry only for display. Reader selection ignores images and ZIP files, chooses supported HTML first and TXT second, and reports EPUB as unsupported until a working EPUB renderer exists.

## Import mapping
- `id` -> `books.gutendex_id`; `title` -> `title`; author names joined -> `author`; first language -> `language_code`; `download_count` -> `download_count`.
- First returned summary is stored only when available; subjects remain preview metadata and are not auto-created as local categories.
- Selected compatible source -> `read_format`, `read_url`, and exact `read_mime_type`; image format -> `cover_url`.
- Import requires `copyright=false`, a supported HTTPS HTML/TXT source and explicit Admin rights confirmation. It creates an unpublished readable Ebook draft with `rights_status=APPROVED`; publishing remains a separate Admin action.
- Preserve `open_library_work_id`, its unique index and every existing Open Library row. Do not match old and new records by title.

## Reader security and functionality
- MVP reader supports UTF-8 plain text (`TXT`) and safe HTML (`HTML`) only. HTML is converted to styled Android text with images, external links, source colors and source font sizes disabled; WebView is not used. EPUB and PDF are not claimed as supported in this phase.
- Validate HTTPS ebook URLs, reject local/private/Gutendex/Open Library metadata hosts and preview/borrow/loan paths, revalidate redirects, enforce content type, timeouts and a 3 MiB safety limit.
- Save a stable `char:{offset}` rendered-text locator and a percentage derived from the real character position. Restore the locator after text-size changes and on the next reader launch.
- Reader font size and light/dark preference are stored in private SharedPreferences; catalog, membership and progress remain in SQLite.
- Remote ebooks may need Internet. Optional offline cache is future work, not guaranteed by SQLite.

## Threading, state and security
- Execute DAO and network operations in background ExecutorService; post results to main thread. Do not use `allowMainThreadQueries`.
- Use `SharedPreferences` for userId/session and theme only. On app launch validate saved userId exists; never persist plaintext passwords.
- PasswordHasher uses PBKDF2WithHmacSHA256, per-user secure salt, stored iterations and constant-time comparison.
- The debug build reads the demo Admin password from an ignored local property and exposes it only through generated build configuration for startup seeding. Release configuration must not contain the demo password. Seeding runs on the database executor and is transactional/idempotent. It never duplicates an Admin; a legacy Phase 2 Admin may be updated in place to the default demo identity while preserving the same database row and all unrelated data.
- SQLite foreign keys enabled, `Cursor` closed, selection args bound, transactions for multi-table changes.
- Avoid logging credentials, tokens, ebook body, sensitive user data. Set backup policy consciously for local credentials.
- No cloud synchronization; one installation means one local shared catalog.
