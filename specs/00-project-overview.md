# 00 — Project overview

## Goal
BookNest is a single-device Android ebook catalog and reading app for coursework. One installed app supports ADMIN and USER logins against the same local SQLite database. Admin imports public-domain ebook metadata and compatible full text from Gutendex, reviews the record and publishes it; Users browse only published records, favorite them, add them to personal libraries and read supported authorized content.

## Stack
Java, XML Views, Material Components, RecyclerView, ViewBinding, SQLiteOpenHelper + DAO, Retrofit + Gson, Glide/Picasso, ExecutorService, SharedPreferences. Do not use Room, Kotlin, Compose, Firebase or server-side services.

## Demonstration scenario
1. Start the app; it idempotently seeds the single demo Admin from development-only local configuration, then create a normal USER through registration.
2. Admin logs in, searches Gutendex, confirms content-use rights, imports a readable unpublished draft with an HTML/TXT source, and explicitly publishes it.
3. Admin logs out; USER logs in on **same device**.
4. User sees the newly published title in Home/Discover, favorites it, adds it to personal library, opens reader if eligible and saves progress.
5. User logs out; Admin can still see the catalog. User records remain isolated per user.

## Scope
Admin dashboard, book management, categories, Gutendex import, publish/unpublish, user account registration/login, Home, Discover, Favorites, Settings, personal library, reading progress, text/HTML reader where permitted. Existing Open Library records remain supported as local catalog data. No payments, borrowing workflow, social login, reviews, remote sync or full-featured EPUB rendering in MVP.

## Assumptions
- Offline SQLite data is visible to every account **inside the same app installation**, not across devices.
- Gutendex and Project Gutenberg content are online; imported metadata persists offline, but remote covers and ebook content need network unless explicitly cached.
- Gutendex metadata may be English or other languages. UI chrome is Vietnamese; source metadata and ebook content are not translated.
- Gutendex `copyright=false` means public domain in the USA only. Admin must confirm applicable content-use rights before import.
- Project branding `BookNest` and package name are defaults only: preserve an existing project name/applicationId.
