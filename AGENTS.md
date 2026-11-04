# AGENTS.md — BookNest coding-agent contract

## Source of truth and execution
Read all `specs/00-project-overview.md` through `specs/08-acceptance-tests.md` before changing code. Resolve conflicts by asking the developer; the developer's latest explicit instruction takes precedence. Do not add unrequested features. Inspect the existing project, package name, Gradle, SDK, and source files before implementation. Implement exactly ONE phase per request; report changed files, build/tests, remaining risks, then STOP.

## Non-negotiable technology
- Native Android **Java** and **XML Views** only; Activities/Fragments, RecyclerView, ViewBinding, Material Components.
- Local **SQLite** via `SQLiteOpenHelper`, `SQLiteDatabase`, `Cursor`, `ContentValues`, DAO and repository. **NO Room, ORM, Kotlin, Compose, Firebase or remote backend**.
- Open Library REST API via Retrofit + Gson; Glide or Picasso for covers.
- Off-main-thread DB and network execution via ExecutorService; deliver UI results on main thread.
- SharedPreferences is for minimal session (`userId`) and preferences only, never book catalog or plaintext passwords.

## Language policy
- Specifications, Java identifiers, SQL identifiers, code comments and filenames: **English**.
- **ALL user-facing UI strings, errors, dialogs, labels, accessibility descriptions and notifications: Vietnamese**, stored in `res/values/strings.xml` (and `values-vi` if localization is added). No hardcoded visible strings in Java/XML.
- Agent's explanations, phase summaries and questions to developer: **Vietnamese**.
- Never automatically translate Open Library book metadata or ebook content; preserve source language. Technical log tags may be English.

## Invariants
1. ONE APK, ONE Android device, ONE persistent SQLite database shared by Admin and User accounts. Logout clears session ONLY, never database records.
2. Public registration always creates USER. Exactly one demo ADMIN is seeded idempotently from ignored development-only local configuration; no Admin creation UI and no permanent hardcoded production credential.
3. Only authenticated ADMIN can import, create/edit, hide/publish or delete catalog books and manage categories. Re-check role in business layer, not just UI.
4. USER sees published books only. Favorites, personal library and reading progress must be scoped by authenticated `user_id` in every query and mutation.
5. Open Library is a source for admin metadata import, NOT a directly browsable user catalog or assumed full-text provider. `open_library_work_id` is unique. Import creates an unreadable unpublished draft; Admin explicitly publishes. Preserve legacy `gutendex_id` data.
6. A book may be published as metadata-only. Enable reading only when content format/URL is supported and content-use rights have been checked; user must have added it to their library.
7. Use prepared/bound SQL arguments, close Cursors and response bodies, enable foreign keys, transactions for multi-table writes, non-destructive migrations, and background execution.
8. Hash passwords using per-user random salt and PBKDF2WithHmacSHA256 (with appropriate iteration count); never store plaintext or passwords in preferences/logs.
9. User bottom navigation has EXACTLY four tabs: **Trang chủ**, **Khám phá**, **Yêu thích**, **Cài đặt**. Personal library is accessed inside Home/Settings, not a fifth tab.
10. No payment, cart, OTP, social login, reviews, social features, audiobook, or cloud sync.

## Development workflow
- Read all specs; provide gap analysis and implementation plan; then execute requested phase only.
- Preserve existing code and package/applicationId unless explicitly authorized.
- Build with `./gradlew assembleDebug` if available; report honest status if Android SDK is unavailable.
- Do not claim an Open Library request, reading format or build succeeded without testing it.
- Follow `specs/07-implementation-plan.md` and `specs/08-acceptance-tests.md`.
