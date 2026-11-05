# 08 — Acceptance and regression tests

## Core same-device scenario (must pass)
- AT-01: Install app with the local demo password configured; verify exactly one seeded Admin at `admin@booknest.local`, create a User account, restart the app, and verify the Admin was not duplicated and the roles remain distinct.
- AT-02: Admin imports a Gutendex title with compatible full text after confirming rights. It is a readable draft and is NOT visible to User until explicitly published.
- AT-03: Admin publishes title; logs out; User logs in on same phone and sees title in Home/Discover.
- AT-04: User adds title to Favorites and My Library; logs out; logs in again; both persist.
- AT-05: Another User on same phone does NOT see first User's favorites, library or progress.
- AT-06: User removes from My Library; shared Book remains and favorite remains unchanged.
- AT-07: Admin unpublishes title; User cannot discover/read it; Admin can still manage it.

## Reader and API
- AT-08: Gutendex search handles empty result, slow network, error, pagination, book detail lookup, missing/invalid EPUB and duplicate Gutenberg ID import; TXT/HTML-only titles cannot be imported as readable ebooks.
- AT-09: Book without approved rights/supported format is shown as metadata-only; Read disabled with Vietnamese explanation.
- AT-10: Eligible EPUB book in library downloads into private cache, follows spine/TOC, renders packaged CSS/images and resumes its EPUB locator for the same user, not another user. Legacy `char:` progress is preserved but not falsely mapped to EPUB.
- AT-11: Offline: imported metadata, favorites and library still visible; remote content without cache is honestly unavailable.

## Data and security
- AT-12: DB persists after logout and app process restart; logout clears only session.
- AT-13: SQL foreign keys/unique constraints reject invalid/duplicate data; Cursor resources closed.
- AT-14: No plaintext passwords in database, logs, committed source or SharedPreferences; the demo password is supplied only by ignored development configuration, signup cannot choose ADMIN, and no Admin setup UI exists.
- AT-15: USER cannot call catalog mutation service methods; role enforced beyond hidden buttons.
- AT-16: Schema upgrades preserve data; no unconditional DROP TABLE.
- AT-17: No SQLite or HTTP work on main thread; no crashes on missing optional API fields.

## UI and delivery
- AT-18: Every user-visible label, dialog, validation and accessibility description is Vietnamese; source ebook metadata stays original.
- AT-19: User navigation has exactly four tabs: Trang chủ, Khám phá, Yêu thích, Cài đặt.
- AT-20: Java + XML + SQLiteOpenHelper only; no Room, Kotlin, Compose, Firebase or backend.
- AT-21: `./gradlew assembleDebug` passes when SDK available; agent records actual test outcomes, not assumptions.
