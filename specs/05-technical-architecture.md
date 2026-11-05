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

`formats` maps MIME types to Project Gutenberg URLs. Cover uses an `image/*` entry only for display. Reader selection accepts only the `application/epub+zip` entry with a safe HTTPS URL. It ignores images, TXT, HTML, PDF and generic ZIP entries and never derives an EPUB URL from the Gutenberg ID.

## Import mapping
- `id` -> `books.gutendex_id`; `title` -> `title`; author names joined -> `author`; first language -> `language_code`; `download_count` -> `download_count`.
- First returned summary is stored only when available; subjects remain preview metadata and are not auto-created as local categories.
- Selected compatible source -> `read_format`, `read_url`, and exact `read_mime_type`; image format -> `cover_url`.
- Import requires `copyright=false`, a Gutendex-provided HTTPS EPUB source and explicit Admin rights confirmation. It creates an unpublished readable Ebook draft with `rights_status=APPROVED`; publishing remains a separate Admin action.
- Preserve `open_library_work_id`, its unique index and every existing Open Library row. Do not match old and new records by title.

## Reader security and functionality
- Reader supports EPUB only. `epub4j-core` parses the container, spine, resources and table of contents; a Java/XML `WebView` renders one spine XHTML resource at a time using only intercepted resources from the parsed EPUB, preserving packaged CSS and images while blocking external navigation and JavaScript.
- Download EPUB asynchronously into the private app cache. Validate HTTPS URLs and resolved hosts, follow only trusted HTTPS 301/302/303/307/308 redirects (maximum five, loop detection), enforce HTTP/content type/timeouts, cap the archive at 64 MiB and validate ZIP paths, EPUB `mimetype`, container and uncompressed-size limits before parsing.
- Save `epub:{spineIndex}:{scrollRatio}` and a percentage derived from the real spine position. Restore this locator after font/theme changes and on the next reader launch. Preserve legacy `char:` rows without mapping their offsets to EPUB.
- Reader font size and light/dark preference are stored in private SharedPreferences; catalog, membership and progress remain in SQLite.
- A validated EPUB is reused from the private cache while present; cache eviction requires a new network download. The catalog and progress remain in SQLite, not in the cache.

## Threading, state and security
- Execute DAO and network operations in background ExecutorService; post results to main thread. Do not use `allowMainThreadQueries`.
- Use `SharedPreferences` for userId/session and theme only. On app launch validate saved userId exists; never persist plaintext passwords.
- PasswordHasher uses PBKDF2WithHmacSHA256, per-user secure salt, stored iterations and constant-time comparison.
- The debug build reads the demo Admin password from an ignored local property and exposes it only through generated build configuration for startup seeding. Release configuration must not contain the demo password. Seeding runs on the database executor and is transactional/idempotent. It never duplicates an Admin; a legacy Phase 2 Admin may be updated in place to the default demo identity while preserving the same database row and all unrelated data.
- SQLite foreign keys enabled, `Cursor` closed, selection args bound, transactions for multi-table changes.
- Avoid logging credentials, tokens, ebook body, sensitive user data. Set backup policy consciously for local credentials.
- No cloud synchronization; one installation means one local shared catalog.
