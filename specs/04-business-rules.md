# 04 — Business rules and authorization

## Roles and lifecycle
- BR-01: Login uses one screen and authenticates against SQLite; role is read from trusted database record.
- BR-02: Public signup creates USER only. On startup, an idempotent development seed creates the single demo ADMIN with email `admin@booknest.local` when no Admin exists, or migrates the legacy Phase 2 Admin row in place when necessary. Its password comes from ignored local development configuration and is hashed with the normal salted password architecture before persistence; no UI can create an Admin.
- BR-03: Session logout removes login state only. It must NOT delete `booknest.db`, imported books, categories, favorites, library or progress.
- BR-04: Every protected repository/service operation validates active user and role. UI hiding is not authorization.

## Catalog
- BR-05: Only ADMIN imports Open Library metadata and edits catalog.
- BR-06: Import produces `is_published=0`, `is_readable=0`, `rights_status=UNVERIFIED` draft. `open_library_work_id` must be unique; repeated import is idempotent/rejected with Vietnamese message. Legacy Gutendex records are retained unchanged.
- BR-07: Publishing is an explicit Admin action. Only published books are returned to USER queries, including joins for favorites and personal library.
- BR-08: `is_published` and `is_readable` are independent. A published book can be metadata-only.
- BR-09: `is_readable=1` requires `rights_status=APPROVED`, supported format and a validated legal full-text URL. Open Library previews, lending pages, metadata URLs and availability flags are never stored as full-text reading URLs.
- BR-10: User cannot create, edit, delete, publish or unpublish shared books. Remove-from-library changes only user's membership.

## Personal data
- BR-11: Favorites do not imply library membership. Library membership does not imply favorite.
- BR-12: Favorite, library and progress operations use session userId, not an arbitrary userId supplied by the UI.
- BR-13: A user can read only if book is published, in their library, approved for reading, supported and accessible. If not, explain in Vietnamese.
- BR-14: Reading progress belongs to `(user_id,book_id)` and is restored only for that user.
- BR-15: If book is unpublished, it disappears from User browsing and reading until republished; underlying personal references may remain for restoration.

## Error handling
- Network unavailable: show retry, do not delete locally imported metadata.
- Missing cover: placeholder; missing ebook URL: disable reading.
- SQL constraint failure: show clear localized error, do not crash.
- No destructive migration or data wipe on logout, app restart or account switch.
