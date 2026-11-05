# 01 — Functional requirements

## Authentication
- FR-AUTH-01: Shared email/password login screen for Admin and User. Route based on role fetched from SQLite, never a role selector trusted from client input.
- FR-AUTH-02: User registration requires full name, unique valid email, password and confirmation. Public registration always assigns USER.
- FR-AUTH-03: Seed exactly one local demo Admin with email `admin@booknest.local` when no Admin exists. The seed is idempotent, has no public UI, and reads its password from development-only local configuration that is excluded from version control. A legacy Phase 2 Admin row may be migrated in place to the default demo identity without deleting its row or any other data. Never hardcode or commit the plaintext password, store plaintext in SQLite, or ship the demo secret as a production credential.
- FR-AUTH-04: Session stores only userId and optional minimal login flags; verify the user still exists on launch. Logout clears session, does not delete SQLite.
- FR-AUTH-05: Display Vietnamese validation and error messages; never log credentials.

## Admin
- FR-ADM-01: Dashboard shows total books, published books, drafts, categories.
- FR-ADM-02: Search Gutendex by text; show loading, timeout, network/HTTP errors, empty state and pagination.
- FR-ADM-03: Preview Gutenberg ID, title, authors, languages, subjects, cover, downloads and EPUB availability. Import only when Gutendex returns an `application/epub+zip` HTTPS URL, applicable rights are confirmed, and `gutendex_id` is not already present. Never synthesize an EPUB URL or fall back to TXT/HTML.
- FR-ADM-04: Create/edit local book metadata and category assignments; allow manually created books without a Gutenberg ID. Preserve existing Open Library identifiers and records.
- FR-ADM-05: Publish/unpublish. Publishing metadata does not automatically imply reading permission.
- FR-ADM-06: Verify reading format/URL and record explicit rights review before enabling in-app reading; otherwise metadata-only.
- FR-ADM-07: Delete with confirmation; prefer unpublish for books referenced by user records.
- FR-ADM-08: CRUD categories; prevent deletion when referenced, unless safely reassigned.
- FR-ADM-09: Admin may explicitly mark whether a catalog record has an Ebook edition and/or a physical edition. A valid confirmed Gutendex full-text import enables only the Ebook flag; it never infers a physical edition.

## User
- FR-USR-01: Exactly four bottom tabs: Trang chủ, Khám phá, Yêu thích, Cài đặt.
- FR-USR-02: Home shows welcome, published recent/featured titles and continue-reading items; featured may initially be newest published, no extra table needed.
- FR-USR-03: Discover searches locally stored published books by title/author, filters by category, sorts, switches grid/list.
- FR-USR-04: Detail shows cover, title, author, description, categories, language, reading availability and source info.
- FR-USR-05: Favorites add/remove/list scoped to signed-in user; favorite does not require library membership.
- FR-USR-05A: Book cards and details show Ebook/physical-edition tags only when the corresponding Admin-managed catalog flag is enabled; these tags do not imply reading eligibility.
- FR-USR-06: Personal library add/remove/list with statuses WANT_TO_READ, READING, FINISHED, scoped to user. Removal never deletes the shared catalog book.
- FR-USR-07: Reader opens only if published + in library + rights approved + supported format and URL. Otherwise show Vietnamese explanation and disable Read.
- FR-USR-08: Reader follows the EPUB spine, renders XHTML with packaged CSS/images, exposes chapter and table-of-contents navigation, supports font size and light/dark theme, and stores an EPUB chapter/scroll locator per user/book.
- FR-USR-09: Settings shows profile, personal library entry, appearance toggle, logout. No fifth tab.

## Nonfunctional
- NFR-01: No DB/network operations on main thread; loading/error/empty states.
- NFR-02: App survives logout, process restart, device restart without losing persisted catalog or favorites.
- NFR-03: Vietnamese user-facing strings, accessibility labels, no untranslated generic English UI placeholders.
- NFR-04: Safe SQL binding, unique keys, foreign keys, transactions, password hashing, role checks.
- NFR-05: Reasonable offline behavior; no false claim that a remote ebook is available offline.
