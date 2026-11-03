# 05 — Technical architecture and Gutendex integration

## Suggested packages (adapt to existing applicationId)
```text
com.example.booknest/
  data/local/DatabaseHelper.java
  data/local/dao/{UserDao,BookDao,CategoryDao,BookCategoryDao,FavoriteDao,UserLibraryDao,ReadingProgressDao}.java
  data/local/model/{User,Book,Category,Favorite,UserLibrary,ReadingProgress}.java
  data/remote/GutendexApi.java
  data/remote/dto/{GutendexResponse,GutendexBookDto,GutendexAuthorDto}.java
  data/repository/{AuthRepository,BookRepository,LibraryRepository}.java
  domain/{SessionManager,PasswordHasher,AuthorizationGuard,ReaderEligibility}.java
  ui/auth/; ui/admin/; ui/user/; ui/reader/
  util/{AppExecutors,Result}.java
```

## Gutendex API
Base URL `https://gutendex.com/`. Retrofit endpoint `GET /books?search={query}&page={page}`; also support pagination using returned `next` URL only after validating it belongs to the expected HTTPS API host. Parse JSON `count`, `next`, `previous`, `results`. A book typically has `id`, `title`, `authors[]`, `subjects[]`, `languages[]`, `download_count`, `formats{mimeType:url}`. Preserve source metadata; handle missing optional fields.

## Import mapping
- `id` -> `books.gutendex_id`; `title` -> `title`; authors joined -> `author`.
- First `languages` entry -> `language_code`; `download_count` -> count.
- `formats['image/jpeg']` if present -> `cover_url`.
- Prefer supported `text/plain; charset=utf-8` or supported `text/html` only when source and rights have been reviewed; store selected MIME in `read_format` and HTTPS URL in `read_url`. MIME keys can differ in case/parameters; normalize carefully.
- Gutendex `subjects` may suggest categories; Admin reviews local category mapping, do not automatically create hundreds of categories.
- Gutendex does not guarantee `description` or reader-ready text. Keep null where absent; do not fabricate summaries.
- Initial `rights_status=UNVERIFIED`, `is_readable=0`, `is_published=0`.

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
