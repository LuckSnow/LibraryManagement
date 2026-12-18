# Chỉ mục source: mở đúng file, tìm đúng hàm

Chụp từ source ngày 16/12/2026. Số dòng là vị trí tại lúc tạo tài liệu, có thể đổi khi bạn sửa code. Trong VS Code dùng Ctrl+G để tới dòng. Đây là chỉ mục khai báo/listener để hỗ trợ lần code, không thay phần giải thích ở các bài trước.

## Điểm mở nhanh

| Cần chỉ | File |
|---|---|
| RecyclerView User | [BookGridAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/BookGridAdapter.java) |
| Màn Khám phá | [DiscoverFragment.java](../../app/src/main/java/com/example/librarymanagement/ui/user/DiscoverFragment.java) |
| Remote search UI | [GutendexImportActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexImportActivity.java) |
| Remote Adapter | [GutendexBookAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexBookAdapter.java) |
| Remote request | [GutendexRepository.java](../../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java) |
| SQLite/schema | [DatabaseHelper.java](../../app/src/main/java/com/example/librarymanagement/data/local/DatabaseHelper.java) |
| CRUD sách | [BookDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/BookDao.java) |
| Admin lưu sách | [BookEditorActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/BookEditorActivity.java) |
| Worker/main | [AppExecutors.java](../../app/src/main/java/com/example/librarymanagement/util/AppExecutors.java) |

## Khai báo hàm và listener theo file

### AdminBookAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/AdminBookAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/AdminBookAdapter.java)

**Hàm package-private (nếu có):** `onEdit()` (dòng 23), `onTogglePublished()` (dòng 24), `onDelete()` (dòng 25), `submit()` (dòng 36), `setActionsEnabled()` (dòng 42), `bind()` (dòng 74).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 50), `onBindViewHolder()` (dòng 57), `getItemCount()` (dòng 62), `showActions()` (dòng 99).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 93 | `binding.moreButton.setOnClickListener(view -> showActions(view, book));` |
| 94 | `binding.getRoot().setOnClickListener(view -> {` |
| 105 | `menu.setOnMenuItemClickListener(item -> {` |

### AdminBooksActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/AdminBooksActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/AdminBooksActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 24), `onAdminAuthorized()` (dòng 38), `loadBooks()` (dòng 42), `openEditor()` (dòng 62), `onEdit()` (dòng 69), `onTogglePublished()` (dòng 76), `onDelete()` (dòng 93), `deleteBook()` (dòng 102), `showError()` (dòng 115), `setLoading()` (dòng 119).

**Lời gọi Repository từ file này:** `deleteBook()`, `listAdminBooks()`, `setPublished()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 32 | `binding.backButton.setOnClickListener(view -> finish());` |
| 33 | `binding.addBookButton.setOnClickListener(view -> openEditor(0L));` |
| 34 | `binding.retryButton.setOnClickListener(view -> loadBooks());` |

### AdminCategoriesActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/AdminCategoriesActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/AdminCategoriesActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 24), `onAdminAuthorized()` (dòng 38), `loadCategories()` (dòng 42), `showEditor()` (dòng 61), `saveCategory()` (dòng 89), `onEdit()` (dòng 103), `onDelete()` (dòng 108), `deleteCategory()` (dòng 117), `showError()` (dòng 130), `setLoading()` (dòng 134).

**Lời gọi Repository từ file này:** `deleteCategory()`, `listCategories()`, `saveCategory()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 32 | `binding.backButton.setOnClickListener(view -> finish());` |
| 33 | `binding.addCategoryButton.setOnClickListener(view -> showEditor(null));` |
| 34 | `binding.retryButton.setOnClickListener(view -> loadCategories());` |
| 74 | `dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)` |
| 75 | `.setOnClickListener(view -> {` |

### AdminCategoryAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/AdminCategoryAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/AdminCategoryAdapter.java)

**Hàm package-private (nếu có):** `onEdit()` (dòng 21), `onDelete()` (dòng 22), `submit()` (dòng 33), `setActionsEnabled()` (dòng 39), `bind()` (dòng 71).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 47), `onBindViewHolder()` (dòng 54), `getItemCount()` (dòng 59), `showActions()` (dòng 84).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 78 | `binding.moreButton.setOnClickListener(view -> showActions(view, category));` |
| 79 | `binding.getRoot().setOnClickListener(view -> {` |
| 87 | `menu.setOnMenuItemClickListener(item -> {` |

### AdminHomeActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/AdminHomeActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/AdminHomeActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 20), `onAdminAuthorized()` (dòng 40), `loadDashboard()` (dòng 45), `setLoading()` (dòng 71), `confirmLogout()` (dòng 78).

**Lời gọi Repository từ file này:** `getDashboard()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 29 | `binding.manageBooksButton.setOnClickListener(view ->` |
| 31 | `binding.importBooksButton.setOnClickListener(view ->` |
| 33 | `binding.manageCategoriesButton.setOnClickListener(view ->` |
| 35 | `binding.logoutButton.setOnClickListener(view -> confirmLogout());` |
| 36 | `binding.retryButton.setOnClickListener(view -> loadDashboard());` |

### AdminProtectedActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/AdminProtectedActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/AdminProtectedActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 20), `onStart()` (dòng 26), `application()` (dòng 42), `onAdminAuthorized()` (dòng 46).

### BookEditorActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/BookEditorActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/BookEditorActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 29), `onAdminAuthorized()` (dòng 44), `loadEditor()` (dòng 48), `populate()` (dòng 64), `selectCategories()` (dòng 87), `updateCategorySummary()` (dòng 113), `save()` (dòng 122), `showError()` (dòng 150), `setLoading()` (dòng 154).

**Lời gọi Repository từ file này:** `getBookEditorData()`, `saveManualBook()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 37 | `binding.backButton.setOnClickListener(view -> finish());` |
| 38 | `binding.cancelButton.setOnClickListener(view -> finish());` |
| 39 | `binding.selectCategoriesButton.setOnClickListener(view -> selectCategories());` |
| 40 | `binding.saveButton.setOnClickListener(view -> save());` |

### CatalogErrorMessages

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/CatalogErrorMessages.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/CatalogErrorMessages.java)

### GutendexBookAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/GutendexBookAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexBookAdapter.java)

**Hàm package-private (nếu có):** `onPreview()` (dòng 30), `onImport()` (dòng 31), `onRetryLoadMore()` (dòng 32), `replace()` (dòng 47), `append()` (dòng 58), `markImported()` (dòng 66), `showLoadingFooter()` (dòng 76), `showErrorFooter()` (dòng 80), `hideFooter()` (dòng 85), `isEmpty()` (dòng 93), `bind()` (dòng 152), `bind()` (dòng 194).

**Hàm/callback được khai báo:** `showFooter()` (dòng 97), `addUnique()` (dòng 108), `getItemViewType()` (dòng 116), `onCreateViewHolder()` (dòng 122), `onBindViewHolder()` (dòng 131), `getItemCount()` (dòng 140).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 173 | `binding.importButton.setOnClickListener(view -> listener.onImport(book));` |
| 174 | `binding.getRoot().setOnClickListener(view -> listener.onPreview(book));` |
| 199 | `binding.footerRetry.setOnClickListener(view -> listener.onRetryLoadMore());` |

### GutendexErrorMessages

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/GutendexErrorMessages.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexErrorMessages.java)

### GutendexImportActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/admin/GutendexImportActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexImportActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 58), `onScrolled()` (dòng 70), `afterTextChanged()` (dòng 96), `onAdminAuthorized()` (dòng 105), `onSaveInstanceState()` (dòng 113), `onDestroy()` (dòng 119), `scheduleForQuery()` (dòng 125), `startSearchImmediately()` (dòng 149), `cancelActiveSearchRequest()` (dòng 155), `startSearch()` (dòng 161), `loadMoreSearchResults()` (dòng 186), `loadCachedRecommendations()` (dòng 209), `refreshRecommendations()` (dòng 227), `applyRecommendations()` (dòng 262), `showRecommendationsOrLoadCache()` (dòng 274), `showRecommendations()` (dòng 282), `revealNextRecommendationBatch()` (dòng 296), `retryCurrentMode()` (dòng 305), `onRetryLoadMore()` (dòng 311), `onImport()` (dòng 316), `onPreview()` (dòng 321), `showPreview()` (dòng 342), `importBook()` (dòng 389), `valueOrUnavailable()` (dòng 406), `importStateMessage()` (dòng 411), `showInitialState()` (dòng 417), `showCatalogState()` (dòng 424), `showError()` (dòng 432), `showInitialLoading()` (dòng 441), `isSearchMode()` (dòng 450), `hasNext()` (dòng 454), `normalizeQuery()` (dòng 459).

**Lời gọi Repository từ file này:** `getPreview()`, `importDraft()`, `loadRecommendations()`, `refreshRecommendations()`, `search()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 68 | `binding.resultList.addOnScrollListener(new RecyclerView.OnScrollListener() {` |
| 79 | `binding.backButton.setOnClickListener(view -> finish());` |
| 80 | `binding.retryButton.setOnClickListener(view -> retryCurrentMode());` |
| 82 | `binding.swipeRefresh.setOnRefreshListener(() -> {` |
| 91 | `binding.queryInput.addTextChangedListener(new TextWatcher() {` |
| 381 | `dialog.setOnShowListener(ignored -> {` |
| 384 | `importButton.setOnClickListener(view -> importBook(data, dialog));` |

### AuthErrorMessages

[Mở app/src/main/java/com/example/librarymanagement/ui/auth/AuthErrorMessages.java](../../app/src/main/java/com/example/librarymanagement/ui/auth/AuthErrorMessages.java)

### ChangePasswordActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/auth/ChangePasswordActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/auth/ChangePasswordActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 24), `handleOnBackPressed()` (dòng 40), `changePassword()` (dòng 51), `clearArrays()` (dòng 82), `clearFields()` (dòng 86), `setLoading()` (dòng 92).

**Lời gọi Repository từ file này:** `changePassword()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 34 | `binding.backButton.setOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());` |
| 37 | `binding.changeButton.setOnClickListener(view -> changePassword());` |

### LoginActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/auth/LoginActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/auth/LoginActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 26), `restoreRememberedLogin()` (dòng 47), `openRegister()` (dòng 54), `login()` (dòng 64), `setLoading()` (dòng 88).

**Lời gọi Repository từ file này:** `login()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 37 | `binding.rememberMeCheckbox.setOnCheckedChangeListener((button, checked) -> {` |
| 41 | `binding.loginButton.setOnClickListener(view -> login());` |
| 42 | `binding.forgotPasswordButton.setOnClickListener(view ->` |
| 44 | `binding.registerButton.setOnClickListener(view -> openRegister());` |

### RegisterActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/auth/RegisterActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/auth/RegisterActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 26), `openLogin()` (dòng 38), `register()` (dòng 48), `clearPasswords()` (dòng 85), `setLoading()` (dòng 90).

**Lời gọi Repository từ file này:** `registerUser()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 34 | `binding.createButton.setOnClickListener(view -> register());` |
| 35 | `binding.loginButton.setOnClickListener(view -> openLogin());` |

### ResetPasswordActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/auth/ResetPasswordActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/auth/ResetPasswordActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 21), `resetPassword()` (dòng 35), `setLoading()` (dòng 62), `clearPasswords()` (dòng 69).

**Lời gọi Repository từ file này:** `resetUserPassword()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 30 | `binding.backButton.setOnClickListener(view -> finish());` |
| 31 | `binding.loginButton.setOnClickListener(view -> finish());` |
| 32 | `binding.resetButton.setOnClickListener(view -> resetPassword());` |

### SplashActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/auth/SplashActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/auth/SplashActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 22), `routeCurrentSession()` (dòng 43).

### WelcomeActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/auth/WelcomeActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/auth/WelcomeActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 16).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 23 | `binding.getStartedButton.setOnClickListener(view -> {` |
| 27 | `binding.loginButton.setOnClickListener(view -> {` |

### Navigation

[Mở app/src/main/java/com/example/librarymanagement/ui/Navigation.java](../../app/src/main/java/com/example/librarymanagement/ui/Navigation.java)

**Hàm/callback được khai báo:** `openLogin()` (dòng 19), `openWelcome()` (dòng 23), `openRegister()` (dòng 27), `openChangePassword()` (dòng 31), `routeAuthenticated()` (dòng 35), `openCleared()` (dòng 54).

### ProtectedRoleActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/ProtectedRoleActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/ProtectedRoleActivity.java)

**Hàm/callback được khai báo:** `requiredRole()` (dòng 20), `titleResource()` (dòng 23), `noticeResource()` (dòng 26), `onCreate()` (dòng 29), `onStart()` (dòng 41), `confirmLogout()` (dòng 65).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 37 | `binding.logoutButton.setOnClickListener(view -> confirmLogout());` |

### ReaderActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/reader/ReaderActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/reader/ReaderActivity.java)

**Hàm/callback được khai báo:** `createIntent()` (dòng 68), `onCreate()` (dòng 76), `onUserAuthorized()` (dòng 112), `loadSession()` (dòng 116), `loadContent()` (dòng 132), `renderCurrentChapter()` (dòng 148), `applyReadingStyle()` (dòng 168), `ensureResponsiveViewport()` (dòng 227), `changeChapter()` (dòng 240), `showTableOfContents()` (dòng 250), `onReaderScrolled()` (dòng 279), `calculateProgress()` (dòng 286), `restorePosition()` (dòng 300), `saveProgress()` (dòng 310), `changeFontSize()` (dòng 324), `toggleTheme()` (dòng 333), `applyReaderPreferences()` (dòng 340), `updateChapterButtons()` (dòng 369), `showLoading()` (dòng 377), `showError()` (dòng 386), `contentErrorMessage()` (dòng 396), `parseLocator()` (dòng 423), `colorToCss()` (dòng 436), `onStop()` (dòng 442), `onDestroy()` (dòng 449), `shouldInterceptRequest()` (dòng 459), `shouldOverrideUrlLoading()` (dòng 473), `onPageFinished()` (dòng 480), `blockedResponse()` (dòng 495).

**Lời gọi Repository từ file này:** `getReaderSession()`, `load()`, `saveReadingProgress()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 97 | `binding.readerWebView.setOnScrollChangeListener(` |
| 100 | `binding.backButton.setOnClickListener(view -> finish());` |
| 101 | `binding.retryButton.setOnClickListener(view -> loadSession());` |
| 102 | `binding.decreaseFontButton.setOnClickListener(view -> changeFontSize(-2f));` |
| 103 | `binding.increaseFontButton.setOnClickListener(view -> changeFontSize(2f));` |
| 104 | `binding.themeButton.setOnClickListener(view -> toggleTheme());` |
| 105 | `binding.previousChapterButton.setOnClickListener(view -> changeChapter(-1));` |
| 106 | `binding.nextChapterButton.setOnClickListener(view -> changeChapter(1));` |
| 107 | `binding.tocButton.setOnClickListener(view -> showTableOfContents());` |

### UiUtils

[Mở app/src/main/java/com/example/librarymanagement/ui/UiUtils.java](../../app/src/main/java/com/example/librarymanagement/ui/UiUtils.java)

**Hàm/callback được khai báo:** `applySystemBars()` (dòng 21), `applySystemBarsAndIme()` (dòng 40), `applySystemBarsAndIme()` (dòng 65), `keepVisibleOnFocus()` (dòng 83), `scrollDescendantIntoView()` (dòng 92), `applySystemBarsWithBottomInset()` (dòng 101), `applySystemBarAppearance()` (dòng 124), `text()` (dòng 133), `password()` (dòng 137), `bookGridSpanCount()` (dòng 141).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 28 | `ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {` |
| 47 | `ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {` |
| 72 | `ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {` |
| 85 | `field.setOnFocusChangeListener((view, hasFocus) -> {` |
| 108 | `ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {` |

### AppearanceActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/AppearanceActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/AppearanceActivity.java)

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 21 | `binding.backButton.setOnClickListener(view -> finish());` |
| 26 | `binding.appearanceGroup.setOnCheckedChangeListener((group, checkedId) ->` |

### BookDetailActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/BookDetailActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/BookDetailActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 36), `onUserAuthorized()` (dòng 55), `onResume()` (dòng 63), `loadBook()` (dòng 68), `populate()` (dòng 82), `toggleFavorite()` (dòng 117), `updateFavoriteButton()` (dòng 131), `toggleLibrary()` (dòng 138), `updateLibrary()` (dòng 151), `updateLibraryButtons()` (dòng 170), `updateReadingStatus()` (dòng 178), `categoryNames()` (dòng 196), `source()` (dòng 203), `setLoading()` (dòng 213), `configureResponsiveCover()` (dòng 224), `dp()` (dòng 243).

**Lời gọi Repository từ file này:** `getBookDetails()`, `toggleFavorite()`, `toggleLibrary()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 43 | `binding.backButton.setOnClickListener(view -> finish());` |
| 45 | `binding.favoriteButton.setOnClickListener(view -> toggleFavorite());//thêm hoặc bỏ sách khỏi yêu thích` |
| 47 | `binding.libraryButton.setOnClickListener(view -> toggleLibrary());` |
| 49 | `binding.readButton.setOnClickListener(view ->` |
| 51 | `binding.retryButton.setOnClickListener(view -> loadBook());` |

### BookGridAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/user/BookGridAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/BookGridAdapter.java)

**Hàm package-private (nếu có):** `onOpenBook()` (dòng 22), `onToggleFavorite()` (dòng 23), `submit()` (dòng 34), `setFavorite()` (dòng 42), `bind()` (dòng 74).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 51), `onBindViewHolder()` (dòng 57), `getItemCount()` (dòng 62).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 102 | `binding.favoriteButton.setOnClickListener(view -> listener.onToggleFavorite(book));` |
| 103 | `binding.getRoot().setOnClickListener(view -> listener.onOpenBook(book));` |

### CategoryChipAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/user/CategoryChipAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/CategoryChipAdapter.java)

**Hàm package-private (nếu có):** `onCategorySelected()` (dòng 19), `submit()` (dòng 32).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 41), `onBindViewHolder()` (dòng 47), `getItemCount()` (dòng 67).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 59 | `holder.binding.getRoot().setOnClickListener(view -> {` |

### ContinueReadingAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/user/ContinueReadingAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/ContinueReadingAdapter.java)

**Hàm package-private (nếu có):** `onContinueReading()` (dòng 20), `submit()` (dòng 30), `bind()` (dòng 68).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 38), `onBindViewHolder()` (dòng 51), `getItemCount()` (dòng 56), `dp()` (dòng 83).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 79 | `binding.getRoot().setOnClickListener(view -> listener.onContinueReading(entry));` |

### DiscoverFragment

[Mở app/src/main/java/com/example/librarymanagement/ui/user/DiscoverFragment.java](../../app/src/main/java/com/example/librarymanagement/ui/user/DiscoverFragment.java)

**Hàm/callback được khai báo:** `newInstance()` (dòng 31), `onCreateView()` (dòng 45), `search()` (dòng 76), `onOpenBook()` (dòng 98), `onToggleFavorite()` (dòng 103), `showLoading()` (dòng 115), `application()` (dòng 124), `text()` (dòng 128), `onDestroyView()` (dòng 133).

**Lời gọi Repository từ file này:** `discover()`, `toggleFavorite()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 67 | `binding.retryButton.setOnClickListener(view -> search());` |
| 70 | `binding.searchLayout.setOnClickListener(openSearch);` |
| 71 | `binding.searchInput.setOnClickListener(openSearch);` |

### FaqAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/user/FaqAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/FaqAdapter.java)

**Hàm package-private (nếu có):** `submit()` (dòng 25), `bind()` (dòng 44).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 49 | `binding.getRoot().setOnClickListener(view -> {` |

### FavoritesFragment

[Mở app/src/main/java/com/example/librarymanagement/ui/user/FavoritesFragment.java](../../app/src/main/java/com/example/librarymanagement/ui/user/FavoritesFragment.java)

**Hàm/callback được khai báo:** `onCreateView()` (dòng 26), `onResume()` (dòng 39), `loadFavorites()` (dòng 44), `onOpenBook()` (dòng 67), `onToggleFavorite()` (dòng 72), `application()` (dòng 84), `onDestroyView()` (dòng 89).

**Lời gọi Repository từ file này:** `listFavorites()`, `toggleFavorite()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 34 | `binding.retryButton.setOnClickListener(view -> loadFavorites());` |

### HelpCenterActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/HelpCenterActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/HelpCenterActivity.java)

**Hàm/callback được khai báo:** `addFaq()` (dòng 51), `filter()` (dòng 55).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 29 | `binding.backButton.setOnClickListener(view -> finish());` |
| 42 | `binding.searchInput.addTextChangedListener(new TextWatcher() {` |

### HomeBookAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/user/HomeBookAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/HomeBookAdapter.java)

**Hàm package-private (nếu có):** `onOpenBook()` (dòng 22), `onToggleFavorite()` (dòng 23), `submit()` (dòng 34), `setFavorite()` (dòng 42), `bind()` (dòng 87).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 51), `onBindViewHolder()` (dòng 70), `getItemCount()` (dòng 75), `dp()` (dòng 120).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 115 | `binding.favoriteButton.setOnClickListener(view -> listener.onToggleFavorite(book));` |
| 116 | `binding.getRoot().setOnClickListener(view -> listener.onOpenBook(book));` |

### LanguageActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/LanguageActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/LanguageActivity.java)

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 15 | `binding.backButton.setOnClickListener(view -> finish());` |

### LibraryBookAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/user/LibraryBookAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/LibraryBookAdapter.java)

**Hàm package-private (nếu có):** `onOpenDetails()` (dòng 23), `onRead()` (dòng 24), `onRemove()` (dòng 25), `onChangeStatus()` (dòng 26), `submit()` (dòng 36), `bind()` (dòng 67).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 44), `onBindViewHolder()` (dòng 50), `getItemCount()` (dòng 55), `statusLabel()` (dòng 102).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 96 | `binding.getRoot().setOnClickListener(view -> listener.onOpenDetails(entry));` |
| 97 | `binding.readButton.setOnClickListener(view -> listener.onRead(entry));` |
| 98 | `binding.removeButton.setOnClickListener(view -> listener.onRemove(entry));` |
| 99 | `binding.statusButton.setOnClickListener(view -> listener.onChangeStatus(entry));` |

### MyLibraryActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/MyLibraryActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/MyLibraryActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 28), `onUserAuthorized()` (dòng 46), `onResume()` (dòng 54), `loadLibrary()` (dòng 59), `onOpenDetails()` (dòng 81), `onRead()` (dòng 88), `onContinueReading()` (dòng 93), `onRemove()` (dòng 98), `onChangeStatus()` (dòng 116), `openReader()` (dòng 139), `showLoading()` (dòng 143).

**Lời gọi Repository từ file này:** `listLibrary()`, `setReadingStatus()`, `toggleLibrary()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 41 | `binding.backButton.setOnClickListener(view -> finish());` |
| 42 | `binding.retryButton.setOnClickListener(view -> loadLibrary());` |

### PersonalInfoActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/PersonalInfoActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/PersonalInfoActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 39), `onUserAuthorized()` (dòng 57), `onSaveInstanceState()` (dòng 67), `save()` (dòng 73), `showAvatar()` (dòng 95), `setLoading()` (dòng 100).

**Lời gọi Repository từ file này:** `updateUserProfile()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 25 | `private final ActivityResultLauncher<String[]> imagePicker = registerForActivityResult(` |
| 50 | `binding.backButton.setOnClickListener(view -> finish());` |
| 51 | `binding.chooseAvatarButton.setOnClickListener(view -> imagePicker.launch(` |
| 53 | `binding.saveButton.setOnClickListener(view -> save());` |

### PreferencesActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/PreferencesActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/PreferencesActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 25), `confirmClearCache()` (dòng 56), `updateFontLabel()` (dòng 83).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 32 | `binding.backButton.setOnClickListener(view -> finish());` |
| 38 | `binding.wifiOnlySwitch.setOnCheckedChangeListener((button, checked) ->` |
| 40 | `binding.readerDarkSwitch.setOnCheckedChangeListener((button, checked) ->` |
| 42 | `binding.fontSizeSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {` |
| 51 | `binding.clearCacheButton.setOnClickListener(view -> confirmClearCache());` |

### SearchActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/SearchActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/SearchActivity.java)

**Hàm/callback được khai báo:** `onUserAuthorized()` (dòng 38), `createIntent()` (dòng 42), `onCreate()` (dòng 49), `onQueryChanged()` (dòng 98), `performSearch()` (dòng 111), `showHistory()` (dòng 138), `showSearchLoading()` (dòng 158), `showMessage()` (dòng 166), `clearHistory()` (dòng 171), `onSearch()` (dòng 183), `onDelete()` (dòng 190), `onOpenBook()` (dòng 202), `onToggleFavorite()` (dòng 211), `cancelPendingSearch()` (dòng 219), `normalizeCurrentQuery()` (dòng 224), `normalize()` (dòng 229), `hideKeyboard()` (dòng 233), `onDestroy()` (dòng 239).

**Lời gọi Repository từ file này:** `clearSearchHistory()`, `deleteSearchHistory()`, `listSearchHistory()`, `saveSearchHistory()`, `searchPublished()`, `toggleFavorite()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 63 | `binding.backButton.setOnClickListener(view -> finish());` |
| 66 | `binding.clearHistoryButton.setOnClickListener(view -> clearHistory());` |
| 67 | `binding.searchInput.setOnEditorActionListener((view, actionId, event) -> {` |
| 75 | `binding.searchInput.addTextChangedListener(new TextWatcher() {` |

### SearchHistoryAdapter

[Mở app/src/main/java/com/example/librarymanagement/ui/user/SearchHistoryAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/SearchHistoryAdapter.java)

**Hàm package-private (nếu có):** `onSearch()` (dòng 18), `onDelete()` (dòng 19), `submit()` (dòng 29), `bind()` (dòng 60).

**Hàm/callback được khai báo:** `onCreateViewHolder()` (dòng 37), `onBindViewHolder()` (dòng 43), `getItemCount()` (dòng 48).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 62 | `binding.getRoot().setOnClickListener(view -> listener.onSearch(item));` |
| 63 | `binding.deleteButton.setOnClickListener(view -> listener.onDelete(item));` |

### SecurityActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/SecurityActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/SecurityActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 17).

**Lời gọi Repository từ file này:** `findUserById()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 24 | `binding.rememberSwitch.setOnCheckedChangeListener((button, checked) -> {` |
| 34 | `binding.backButton.setOnClickListener(view -> finish());` |
| 35 | `binding.changePasswordButton.setOnClickListener(view -> {` |

### UserHomeActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/UserHomeActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/UserHomeActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 25), `handleOnBackPressed()` (dòng 60), `onUserAuthorized()` (dòng 72), `onSaveInstanceState()` (dòng 77), `currentUser()` (dòng 82), `openDiscover()` (dòng 86), `openSettings()` (dòng 96), `openBookDetails()` (dòng 100), `openMyLibrary()` (dòng 106), `openSearch()` (dòng 110), `showFragment()` (dòng 114).

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 32 | `binding.bottomNavigation.setOnItemSelectedListener(item -> {// ghi nhận tab mà người dùng vừa chọn` |

### UserHomeFragment

[Mở app/src/main/java/com/example/librarymanagement/ui/user/UserHomeFragment.java](../../app/src/main/java/com/example/librarymanagement/ui/user/UserHomeFragment.java)

**Hàm/callback được khai báo:** `onCreateView()` (dòng 30), `onOpenBook()` (dòng 36), `onToggleFavorite()` (dòng 41), `onResume()` (dòng 73), `loadHome()` (dòng 78), `toggleFavorite()` (dòng 103), `showLoading()` (dòng 116), `application()` (dòng 124), `host()` (dòng 128), `onDestroyView()` (dòng 133).

**Lời gọi Repository từ file này:** `getHome()`, `toggleFavorite()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 63 | `binding.searchButton.setOnClickListener(view -> host().openSearch(""));` |
| 64 | `binding.myLibraryCard.setOnClickListener(view -> host().openMyLibrary());` |
| 65 | `binding.viewLibraryButton.setOnClickListener(view -> host().openMyLibrary());` |
| 66 | `binding.retryButton.setOnClickListener(view -> loadHome());` |
| 67 | `binding.viewAllRecent.setOnClickListener(view -> host().openDiscover("", null));` |
| 68 | `binding.viewAllExplore.setOnClickListener(view -> host().openDiscover("", null));` |

### UserProtectedActivity

[Mở app/src/main/java/com/example/librarymanagement/ui/user/UserProtectedActivity.java](../../app/src/main/java/com/example/librarymanagement/ui/user/UserProtectedActivity.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 21), `onStart()` (dòng 28), `application()` (dòng 44), `onUserAuthorized()` (dòng 48).

### UserSettingsFragment

[Mở app/src/main/java/com/example/librarymanagement/ui/user/UserSettingsFragment.java](../../app/src/main/java/com/example/librarymanagement/ui/user/UserSettingsFragment.java)

**Hàm/callback được khai báo:** `onCreateView()` (dòng 26), `onResume()` (dòng 51), `addMenu()` (dòng 56), `populateProfile()` (dòng 67), `open()` (dòng 82), `confirmLogout()` (dòng 86), `onDestroyView()` (dòng 99).

**Lời gọi Repository từ file này:** `findUserById()`.

| Dòng | Chỗ gắn sự kiện (dòng đầu, mở code để xem callback đầy đủ) |
|---|---|
| 30 | `binding.profileButton.setOnClickListener(view -> open(PersonalInfoActivity.class));` |
| 63 | `row.getRoot().setOnClickListener(listener);` |

### AuthRepository

[Mở app/src/main/java/com/example/librarymanagement/data/repository/AuthRepository.java](../../app/src/main/java/com/example/librarymanagement/data/repository/AuthRepository.java)

**Hàm/callback được khai báo:** `registerUser()` (dòng 37), `seedDefaultAdmin()` (dòng 65), `login()` (dòng 103), `changePassword()` (dòng 125), `resetUserPassword()` (dòng 156), `findUserById()` (dòng 189), `updateUserProfile()` (dòng 198), `execute()` (dòng 214), `validateAccount()` (dòng 228), `validatePassword()` (dòng 237), `normalizeEmail()` (dòng 250), `normalizeName()` (dòng 254), `copyPassword()` (dòng 258).

### BookRepository

[Mở app/src/main/java/com/example/librarymanagement/data/repository/BookRepository.java](../../app/src/main/java/com/example/librarymanagement/data/repository/BookRepository.java)

**Hàm/callback được khai báo:** `getDashboard()` (dòng 51), `listAdminBooks()` (dòng 57), `getBookEditorData()` (dòng 61), `saveManualBook()` (dòng 72), `setPublished()` (dòng 129), `deleteBook()` (dòng 142), `listCategories()` (dòng 155), `saveCategory()` (dòng 159), `deleteCategory()` (dòng 200), `executeAdmin()` (dòng 218), `normalize()` (dòng 238), `validateBook()` (dòng 264), `normalizeSpaces()` (dòng 294), `emptyToNull()` (dòng 298), `mimeTypeForFormat()` (dòng 302).

### GutendexRecommendationCache

[Mở app/src/main/java/com/example/librarymanagement/data/repository/GutendexRecommendationCache.java](../../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRecommendationCache.java)

**Hàm package-private (nếu có):** `load()` (dòng 38), `save()` (dòng 49).

**Hàm/callback được khai báo:** `lightweightCopy()` (dòng 69), `copyPeople()` (dòng 84).

### GutendexRepository

[Mở app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java](../../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java)

**Hàm/callback được khai báo:** `loadRecommendations()` (dòng 66), `refreshRecommendations()` (dòng 82), `search()` (dòng 108), `onResult()` (dòng 174), `getPreview()` (dòng 181), `importDraft()` (dòng 224), `selectReadableSource()` (dòng 275), `hasEpub()` (dòng 287), `coverUrl()` (dòng 296), `joinAuthors()` (dòng 305), `joinValues()` (dòng 317), `isUsableUrl()` (dòng 329), `isTrustedGutenbergUrl()` (dòng 333), `normalizedMime()` (dòng 346), `importedIdsFor()` (dòng 350), `nextPageNumber()` (dòng 360), `migrateLegacySourceIfEligible()` (dòng 378), `requireAdmin()` (dòng 391), `deliver()` (dòng 402), `firstSummary()` (dòng 407), `firstValue()` (dòng 414), `normalize()` (dòng 423), `closeErrorBody()` (dòng 427), `classifyHttpError()` (dòng 431), `classifyNetworkFailure()` (dòng 437), `hasCause()` (dòng 451), `logFailure()` (dòng 462), `cancel()` (dòng 472), `isCancelled()` (dòng 478), `attach()` (dòng 482), `clear()` (dòng 494).

### LibraryRepository

[Mở app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java](../../app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java)

**Hàm/callback được khai báo:** `getHome()` (dòng 61), `discover()` (dòng 71), `searchPublished()` (dòng 79), `listSearchHistory()` (dòng 87), `saveSearchHistory()` (dòng 92), `deleteSearchHistory()` (dòng 102), `clearSearchHistory()` (dòng 111), `listFavorites()` (dòng 118), `getBookDetails()` (dòng 128), `toggleFavorite()` (dòng 153), `toggleLibrary()` (dòng 181), `listLibrary()` (dòng 209), `setReadingStatus()` (dòng 216), `getReaderSession()` (dòng 229), `saveReadingProgress()` (dòng 240), `isValidLocator()` (dòng 261), `executeUser()` (dòng 273), `normalizeQuery()` (dòng 293), `continueReading()` (dòng 297), `isValidStatus()` (dòng 310), `immutableList()` (dòng 403), `immutableSet()` (dòng 407).

### ReaderContentRepository

[Mở app/src/main/java/com/example/librarymanagement/data/repository/ReaderContentRepository.java](../../app/src/main/java/com/example/librarymanagement/data/repository/ReaderContentRepository.java)

**Hàm/callback được khai báo:** `load()` (dòng 66), `loadEpub()` (dòng 98), `isOnWifi()` (dòng 146), `download()` (dòng 156), `copyBody()` (dòng 231), `validateEpub()` (dòng 253), `parseEpub()` (dòng 298), `isRedirect()` (dòng 313), `resolveRedirect()` (dòng 318), `isTrustedRedirectHost()` (dòng 335), `isGutenbergHost()` (dòng 341), `hasGutenbergHost()` (dòng 347), `validateResolvedHost()` (dòng 355), `isEpubMime()` (dòng 368), `isBinaryMime()` (dòng 373), `httpError()` (dòng 379), `logFailure()` (dòng 386), `chapterCount()` (dòng 405), `chapter()` (dòng 409), `resource()` (dòng 423), `toc()` (dòng 439), `appendToc()` (dòng 446).

### BookCategoryDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/BookCategoryDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/BookCategoryDao.java)

**Hàm/callback được khai báo:** `replaceCategories()` (dòng 20), `listCategoryIds()` (dòng 37), `listCategories()` (dòng 47).

### BookDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/BookDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/BookDao.java)

**Hàm/callback được khai báo:** `insertDraft()` (dòng 21), `insertGutendexDraft()` (dòng 27), `saveWithCategories()` (dòng 33), `updateBook()` (dòng 68), `updateLegacyGutendexEpubSource()` (dòng 74), `deleteBook()` (dòng 92), `findById()` (dòng 97), `findPublishedById()` (dòng 101), `findByGutendexId()` (dòng 105), `findByOpenLibraryWorkId()` (dòng 109), `listAdminBooks()` (dòng 113), `listPublishedBooks()` (dòng 117), `listRecentlyUpdated()` (dòng 122), `listExplore()` (dòng 128), `hasDuplicateManualBook()` (dòng 134), `countAll()` (dòng 144), `countPublished()` (dòng 148), `countDrafts()` (dòng 152), `countUserReferences()` (dòng 156), `searchPublishedBooks()` (dòng 162), `searchPublishedBooks()` (dòng 166), `setPublished()` (dòng 188), `findOne()` (dòng 196), `query()` (dòng 201), `rawQuery()` (dòng 213), `count()` (dòng 223), `replaceCategories()` (dòng 230), `valuesFor()` (dòng 241).

### CategoryDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/CategoryDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/CategoryDao.java)

**Hàm/callback được khai báo:** `insert()` (dòng 19), `update()` (dòng 24), `delete()` (dòng 30), `findById()` (dòng 35), `findByName()` (dòng 43), `countAll()` (dòng 51), `isReferenced()` (dòng 59), `listAll()` (dòng 67), `valuesFor()` (dòng 78), `fromCursor()` (dòng 85).

### DaoMappers

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/DaoMappers.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/DaoMappers.java)

### FavoriteDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/FavoriteDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/FavoriteDao.java)

**Hàm/callback được khai báo:** `add()` (dòng 21), `remove()` (dòng 29), `exists()` (dòng 35), `listForUser()` (dòng 43), `listBookIdsForUser()` (dòng 54), `ids()` (dòng 64).

### ReadingProgressDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/ReadingProgressDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/ReadingProgressDao.java)

**Hàm/callback được khai báo:** `upsert()` (dòng 22), `upsertAndSetLibraryStatus()` (dòng 26), `upsertInTransaction()` (dòng 30), `get()` (dòng 74), `listContinueReading()` (dòng 82), `map()` (dòng 98), `ids()` (dòng 107).

### SearchHistoryDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/SearchHistoryDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/SearchHistoryDao.java)

**Hàm/callback được khai báo:** `listForUser()` (dòng 21), `save()` (dòng 37), `delete()` (dòng 59), `clear()` (dòng 65).

### UserDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/UserDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/UserDao.java)

**Hàm/callback được khai báo:** `insertUser()` (dòng 17), `seedDefaultAdmin()` (dòng 21), `hasAdmin()` (dòng 58), `findAdmin()` (dòng 62), `insertUser()` (dòng 66), `findByEmail()` (dòng 79), `findById()` (dòng 83), `updatePassword()` (dòng 87), `updateProfile()` (dòng 98), `findOne()` (dòng 107), `countByRole()` (dòng 115), `findFirstByRole()` (dòng 123), `findByEmail()` (dòng 130).

### UserLibraryDao

[Mở app/src/main/java/com/example/librarymanagement/data/local/dao/UserLibraryDao.java](../../app/src/main/java/com/example/librarymanagement/data/local/dao/UserLibraryDao.java)

**Hàm/callback được khai báo:** `add()` (dòng 21), `remove()` (dòng 31), `setStatus()` (dòng 36), `exists()` (dòng 45), `listForUser()` (dòng 53), `listEntriesForUser()` (dòng 64), `findEntry()` (dòng 79), `mapEntry()` (dòng 92), `ids()` (dòng 104).

### AppPreferences

[Mở app/src/main/java/com/example/librarymanagement/domain/AppPreferences.java](../../app/src/main/java/com/example/librarymanagement/domain/AppPreferences.java)

**Hàm/callback được khai báo:** `wifiOnly()` (dòng 23), `setWifiOnly()` (dòng 27), `appearance()` (dòng 31), `setAppearance()` (dòng 35), `applySavedAppearance()` (dòng 40), `applyAppearance()` (dòng 44).

### AuthorizationGuard

[Mở app/src/main/java/com/example/librarymanagement/domain/AuthorizationGuard.java](../../app/src/main/java/com/example/librarymanagement/domain/AuthorizationGuard.java)

**Hàm/callback được khai báo:** `validateSession()` (dòng 17), `requireRole()` (dòng 35).

### PasswordHasher

[Mở app/src/main/java/com/example/librarymanagement/domain/PasswordHasher.java](../../app/src/main/java/com/example/librarymanagement/domain/PasswordHasher.java)

**Hàm/callback được khai báo:** `hash()` (dòng 29), `verify()` (dòng 46), `derive()` (dòng 57).

### ReaderEligibility

[Mở app/src/main/java/com/example/librarymanagement/domain/ReaderEligibility.java](../../app/src/main/java/com/example/librarymanagement/domain/ReaderEligibility.java)

**Hàm/callback được khai báo:** `check()` (dòng 14), `isEligible()` (dòng 24), `isSupportedFormat()` (dòng 28), `isSafeHttpsUrl()` (dòng 34), `isSupportedMimeType()` (dòng 58), `isPrivateAddress()` (dòng 63).

### ReaderPreferences

[Mở app/src/main/java/com/example/librarymanagement/domain/ReaderPreferences.java](../../app/src/main/java/com/example/librarymanagement/domain/ReaderPreferences.java)

**Hàm/callback được khai báo:** `fontSize()` (dòng 21), `setFontSize()` (dòng 26), `darkMode()` (dòng 31), `setDarkMode()` (dòng 35).

### RememberLoginPreferences

[Mở app/src/main/java/com/example/librarymanagement/domain/RememberLoginPreferences.java](../../app/src/main/java/com/example/librarymanagement/domain/RememberLoginPreferences.java)

**Hàm/callback được khai báo:** `isRemembered()` (dòng 18), `getRememberedEmail()` (dòng 22), `save()` (dòng 26), `clear()` (dòng 33).

### SessionManager

[Mở app/src/main/java/com/example/librarymanagement/domain/SessionManager.java](../../app/src/main/java/com/example/librarymanagement/domain/SessionManager.java)

**Hàm/callback được khai báo:** `saveUserId()` (dòng 19), `saveUserId()` (dòng 23), `getUserId()` (dòng 32), `hasSession()` (dòng 37), `prepareForAppLaunch()` (dòng 41), `clear()` (dòng 45).

### WelcomePreferences

[Mở app/src/main/java/com/example/librarymanagement/domain/WelcomePreferences.java](../../app/src/main/java/com/example/librarymanagement/domain/WelcomePreferences.java)

**Hàm/callback được khai báo:** `hasSeenWelcome()` (dòng 17), `markWelcomeSeen()` (dòng 21).

### DatabaseHelper

[Mở app/src/main/java/com/example/librarymanagement/data/local/DatabaseHelper.java](../../app/src/main/java/com/example/librarymanagement/data/local/DatabaseHelper.java)

**Hàm/callback được khai báo:** `onConfigure()` (dòng 111), `onCreate()` (dòng 117), `onUpgrade()` (dòng 124), `onDowngrade()` (dòng 167).

### GutendexApi

[Mở app/src/main/java/com/example/librarymanagement/data/remote/GutendexApi.java](../../app/src/main/java/com/example/librarymanagement/data/remote/GutendexApi.java)

### BookNestApplication

[Mở app/src/main/java/com/example/librarymanagement/BookNestApplication.java](../../app/src/main/java/com/example/librarymanagement/BookNestApplication.java)

**Hàm/callback được khai báo:** `onCreate()` (dòng 48), `authRepository()` (dòng 89), `sessionManager()` (dòng 93), `authorizationGuard()` (dòng 97), `bookRepository()` (dòng 101), `gutendexRepository()` (dòng 105), `libraryRepository()` (dòng 109), `readerContentRepository()` (dòng 113), `ensureDemoAdmin()` (dòng 117).

### AppExecutors

[Mở app/src/main/java/com/example/librarymanagement/util/AppExecutors.java](../../app/src/main/java/com/example/librarymanagement/util/AppExecutors.java)

**Hàm/callback được khai báo:** `getInstance()` (dòng 21), `diskIo()` (dòng 32), `networkIo()` (dòng 36), `mainThread()` (dòng 40).

### DemoCatalogSeedReceiver

[Mở app/src/debug/java/com/example/librarymanagement/debug/DemoCatalogSeedReceiver.java](../../app/src/debug/java/com/example/librarymanagement/debug/DemoCatalogSeedReceiver.java)

**Hàm/callback được khai báo:** `onReceive()` (dòng 23).
