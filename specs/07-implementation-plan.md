# 07 — Incremental implementation plan

**Agent rule:** Implement ONE phase, verify, report in Vietnamese, then STOP until explicitly instructed to proceed. Inspect existing project before Phase 1.

## Phase 1 — Project foundation and SQLite
- Check Gradle/SDK/applicationId; configure Java/XML, Material, ViewBinding, Retrofit/Gson and image library as needed.
- Create `DatabaseHelper`, schema v1, foreign keys, DAO skeletons, repositories/executors and Vietnamese strings.
- Add database smoke tests for schema creation, unique constraints, foreign keys and restart persistence.
- Acceptance: `assembleDebug` succeeds where Android toolchain exists; no Room/Kotlin/Compose.

## Phase 2 — Auth and roles
- Implement User registration, shared login, session, and idempotent development-only seed for the single demo Admin; provide no Admin creation UI.
- Enforce role checks in services; logout preserves SQLite; clear task stack on switching roles.
- Acceptance: Admin and User log in on same installation; no cross-role access; hashed passwords.

## Phase 3 — Admin local catalog
- Dashboard, local book CRUD, categories, draft/publish/unpublish, deletion confirmation.
- Acceptance: draft hidden from User; published book visible after Admin logout/User login.

## Phase 4 — Open Library integration
- Retrofit DTOs, search, paging, Work detail lookup, cover loading, error handling, preview and duplicate-safe metadata import.
- Acceptance: import unreadable draft with unique `open_library_work_id`; no invented description or assumed ebook URL; failed network retains local and legacy Gutendex data.

## Phase 5 — User discovery and favorites
- Four-tab shell, Home, Discover, search/filter/sort/grid-list, detail, favorites.
- Acceptance: only published books; favorites isolated by user.

## Phase 6 — Library and reader
- Personal library, status, reader eligibility, safe text/HTML reading, font size, theme and progress.
- Acceptance: metadata-only titles cannot open reader; progress restored per user/book.

## Phase 7 — Polish and regression
- Vietnamese string audit, dark mode, loading/empty/error UX, migrations, rotation, accessibility, full acceptance test suite.
- Acceptance: `08-acceptance-tests.md` passed; report remaining limitations honestly.

## Required phase report
1. Completed requirements and files changed.
2. Build/test commands run and results (or explicit environment limitations).
3. Bugs/risks and follow-up tasks.
4. Stop and wait for next phase.
