# 00 — Project overview

## Goal
BookNest is a single-device Android ebook catalog and reading app for coursework. One installed app supports ADMIN and USER logins against the same local SQLite database. Admin imports book metadata from Open Library, reviews the record and publishes it; Users browse only published records, favorite them, add them to personal libraries and read supported authorized content.

## Stack
Java, XML Views, Material Components, RecyclerView, ViewBinding, SQLiteOpenHelper + DAO, Retrofit + Gson, Glide/Picasso, ExecutorService, SharedPreferences. Do not use Room, Kotlin, Compose, Firebase or server-side services.

## Demonstration scenario
1. Start the app; it idempotently seeds the single demo Admin from development-only local configuration, then create a normal USER through registration.
2. Admin logs in, searches Open Library, imports a title as an unreadable unpublished draft, checks rights/reader availability independently, and publishes its metadata.
3. Admin logs out; USER logs in on **same device**.
4. User sees the newly published title in Home/Discover, favorites it, adds it to personal library, opens reader if eligible and saves progress.
5. User logs out; Admin can still see the catalog. User records remain isolated per user.

## Scope
Admin dashboard, book management, categories, Open Library import, publish/unpublish, user account registration/login, Home, Discover, Favorites, Settings, personal library, reading progress, text/HTML reader where permitted. No payments, borrowing workflow, social login, reviews, remote sync or full-featured EPUB rendering in MVP.

## Assumptions
- Offline SQLite data is visible to every account **inside the same app installation**, not across devices.
- Open Library is online; imported metadata persists offline, but remote covers need network unless explicitly cached.
- Open Library metadata may be English or other languages. UI chrome is Vietnamese; source metadata is not translated.
- Open Library metadata, previews, lending pages and availability flags are not treated as verified full-text ebook sources.
- Project branding `BookNest` and package name are defaults only: preserve an existing project name/applicationId.
