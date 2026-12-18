# Khi thầy chỉ một chức năng hoặc một nút

Quy tắc trả lời: **View/sự kiện → hàm màn hình → Repository/quy tắc → nguồn dữ liệu → callback/UI → lỗi.** Tên trong dấu code là từ source, không cần nhớ mọi dòng.

## 1. Admin bấm Thêm sách, chọn thể loại và Lưu

1. **Mở form:** `AdminBooksActivity.onCreate()` gắn `addBookButton.setOnClickListener` → `openEditor(0L)`.
2. **Điều hướng:** `new Intent(..., BookEditorActivity.class)` + `putExtra(EXTRA_BOOK_ID, 0L)` + `startActivity()`. ID 0 biểu thị thêm; sửa dùng ID sách thật.
3. **Dựng form:** `BookEditorActivity.onCreate()` inflate binding, `getLongExtra()` lấy ID; `onAdminAuthorized()` gọi `loadEditor()` để lấy sách hiện có nếu sửa và danh sách thể loại.
4. **Chọn thể loại:** `selectCategories()` dùng `MaterialAlertDialogBuilder.setMultiChoiceItems()`; xác nhận cập nhật `selectedCategoryIds` và chữ tóm tắt. Chưa lưu DB chỉ vì vừa tick hộp thoại.
5. **Nhấn Lưu:** `saveButton.setOnClickListener` → `save()`. Đọc text, `Switch.isChecked()` và danh sách category để tạo `BookInput`.
6. **Nghiệp vụ:** `BookRepository.saveManualBook()` qua `executeAdmin()`, chuẩn hóa, validate, kiểm tra tên+tác giả trùng và các thể loại hợp lệ.
7. **Ghi:** `BookDao.saveWithCategories()` mở writable DB, begin transaction; thêm khi ID 0 hoặc update theo ID; thay liên kết `book_categories`; set successful và end transaction.
8. **Kết quả:** callback về main, kiểm tra Activity còn sống; lỗi hiện thông báo; thành công `Toast...show()` và `finish()`. Danh sách cần tải lại để thể hiện thay đổi; luồng bảo vệ Activity gọi tải sau kiểm tra quyền khi màn hình quay lại.
9. **User thấy khi nào?** Sách cần được xuất bản. Editor có switch xuất bản, vì vậy sách thêm thủ công có thể được lưu theo lựa chọn đó; sách nhập Gutendex luôn bắt đầu ở nháp. User tải danh mục theo `is_published=1`.

**Bài nói:** “Admin nhập form, listener gọi save để gom BookInput. Repository kiểm tra quyền, hợp lệ và trùng; DAO ghi sách cùng thể loại trong transaction. Kết quả về editor để báo lỗi hoặc đóng form. User đọc lại SQLite và chỉ thấy các sách đã xuất bản.”

## 2. Sửa, xuất bản/ẩn, xóa sách trong danh sách Admin

1. `AdminBookAdapter.BookViewHolder.bind()` gắn sự kiện vào item/moreButton.
2. Item hoặc popup chọn sửa → `listener.onEdit(book)` → `openEditor(book.id)` → form tải dữ liệu và điền bằng `setText/setChecked`.
3. Popup là `PopupMenu`, `inflate(menu_admin_book_actions)` và `setOnMenuItemClickListener()`; `item.getItemId()` phân biệt thao tác.
4. Xuất bản/ẩn → `onTogglePublished()` → `BookRepository.setPublished(book.id, !book.published, callback)` → DAO update cờ và thời điểm → `loadBooks()` → `adapter.submit()`.
5. Xóa → `onDelete()` hiện `MaterialAlertDialogBuilder`; xác nhận mới `deleteBook()` → Repository kiểm tra tham chiếu dữ liệu cá nhân → DAO `delete()` nếu được phép → tải danh sách lại.

**Nếu hỏi:** Ẩn không xóa bản ghi. Xóa có thể bị nghiệp vụ từ chối dù FK của một số bảng có CASCADE. Adapter không tự quyết định quyền xóa.

## 3. Thêm/sửa/xóa thể loại

1. `AdminCategoriesActivity` cấu hình RecyclerView và `AdminCategoryAdapter`.
2. Nút thêm hoặc item edit mở form `dialog_category.xml` bằng dialog.
3. Thu tên/mô tả → `saveCategory()` của màn hình → `BookRepository.saveCategory()`.
4. Kiểm tra quyền, tên rỗng/độ dài/trùng → `CategoryDao` thêm/sửa.
5. Xóa có xác nhận → `deleteCategory()` kiểm tra `isReferenced()`; còn sách sử dụng thì báo `CATEGORY_IN_USE`.
6. Callback tải lại categories và submit cho Adapter.

**Hàm Android cần nhớ:** `inflate`, `setText`, `setPositiveButton`, `show`, `setOnClickListener`, `setAdapter`.

## 4. Trang chủ User có nhiều hàng sách ngang

1. `UserHomeFragment.onCreateView()` tạo `HomeBookAdapter` cho sách mới/khám phá, `CategoryChipAdapter`, `ContinueReadingAdapter`.
2. Mỗi RecyclerView gắn `LinearLayoutManager(..., HORIZONTAL, false)` và Adapter riêng.
3. `onResume()` gọi `loadHome()` để làm mới khi quay lại.
4. `LibraryRepository.getHome()` xác thực User và gom sách local, thể loại, yêu thích và mục tiếp tục đọc qua DAO.
5. Callback cấp từng collection cho đúng Adapter; ẩn section tiếp tục đọc nếu rỗng; hiện empty/error phù hợp.
6. Item sách → `host().openBookDetails(id)`; thể loại → `openDiscover("", categoryId)`; mục tiếp tục đọc mở Reader bằng Intent.

**Nếu hỏi:** Nhiều hàng trên một màn hình không buộc phải có một Adapter duy nhất. Trang chủ này không trực tiếp lấy danh mục User từ Gutendex.

## 5. Chọn thể loại và tìm kiếm User

1. Ở `DiscoverFragment`, `CategoryChipAdapter` trả `categoryId` qua listener → gán `selectedCategoryId` → `search()`.
2. `LibraryRepository.discover()` → `BookDao.searchPublishedBooks(query, categoryId)` → JOIN/lọc sách local → callback → bookAdapter/categoryAdapter submit.
3. Chạm ô tìm ở Discover mở `SearchActivity`. Bộ lọc category đang chọn không được truyền sang màn search này.
4. Search dùng `TextWatcher.onTextChanged()` → `onQueryChanged()` → hủy Runnable cũ → `postDelayed(...,400)` → `performSearch()`.
5. `searchGeneration` tăng để callback cũ không ghi đè kết quả mới. `searchPublished()` tìm local title/author, chỉ published.
6. Nút Search bàn phím qua `setOnEditorActionListener()` + `IME_ACTION_SEARCH`; lượt đó gọi tìm với lưu history. Tự động debounce không phải mọi lần đều lưu history.
7. History là RecyclerView khác; `listSearchHistory`, `saveSearchHistory`, `deleteSearchHistory`, `clearSearchHistory` thao tác qua Repository/DAO theo user.

**Bài nói:** “Em nghe thay đổi chữ bằng TextWatcher, chờ 400ms để giảm truy vấn. Repository tìm sách published trong SQLite ở worker, trả về main; màn hình submit danh sách và hiển thị rỗng nếu không có. Generation giúp loại kết quả cũ.”

## 6. Bấm trái tim hoặc mở chi tiết

1. `BookGridAdapter.BookHolder.bind()` gắn root click và favoriteButton click qua interface.
2. Root → `DiscoverFragment.onOpenBook()` → `UserHomeActivity.openBookDetails(id)` → Intent có `book_id`.
3. `BookDetailActivity` nhận ID rồi `loadBook()` → `LibraryRepository.getBookDetails()`. Lấy sách published, thể loại và trạng thái cá nhân.
4. Callback `populate()` dùng `setText`, Glide và cập nhật nút; đây là màn chi tiết nên không dùng Adapter để điền một sách.
5. Trái tim ở lưới → `onToggleFavorite()` → Repository xác thực User và sách published → `FavoriteDao.exists()`; đã có thì remove, chưa có thì add.
6. Callback thành công trả boolean mới; lưới `setFavorite()` → `notifyItemChanged()`; chi tiết `updateFavoriteButton()` đổi nhãn/icon trực tiếp.

**Nếu hỏi:** Bỏ yêu thích xóa liên kết `(user_id,book_id)`, không xóa sách. UI đổi sau kết quả thành công; không chỉ đổi icon rồi coi như DB đã lưu.

## 7. Thêm/gỡ thư viện, đổi trạng thái đọc

1. Chi tiết `libraryButton` → `toggleLibrary()`; nếu gỡ thì hỏi xác nhận.
2. `LibraryRepository.toggleLibrary()` lấy đúng User từ phiên, kiểm tra sách published và mục thư viện đã có chưa.
3. Chưa có thì `UserLibraryDao.add()` với `WANT_TO_READ`; có thì remove đúng cặp user-book.
4. Callback tải/cập nhật trạng thái nút và quyền bấm đọc.
5. `MyLibraryActivity` tải bằng `listLibrary()`, dùng `LibraryBookAdapter` và `ContinueReadingAdapter`.
6. Chọn đổi trạng thái qua dialog → `setReadingStatus()` kiểm tra trạng thái hợp lệ và membership → DAO update → reload danh sách.

**Nếu hỏi:** favorites độc lập user_library. Gỡ library cascade reading_progress nhờ FK ghép, giữ danh mục và favorites. Trạng thái đọc và phần trăm là hai dữ liệu khác nhau.

## 8. Tìm, xem trước và nhập từ API

1. `GutendexImportActivity` nhận query qua TextWatcher, debounce và loại response cũ.
2. `GutendexRepository.search()` → Retrofit/Gson → `SearchPage` → Adapter `replace/append` DTO. Xem chi tiết [03](03-data-to-screen.md).
3. Click item → `onPreview()`; nút nhập → `onImport()`; màn hình lấy preview qua `getPreview()` và hiện dialog.
4. Xác nhận → `importDraft()` kiểm tra Admin, input, mã trùng; chuyển DTO thành Book và ghi bằng DAO.
5. Callback cập nhật `markImported(id)`, đóng preview/thông báo; sách mới chưa được xuất bản.
6. Swipe refresh làm mới gợi ý; scroll gần cuối tải trang tiếp ở search hoặc hé lộ lô gợi ý tiếp theo. Đừng nhầm mọi cuộn đều phát HTTP request mới.

**Nếu hỏi:** Retrofit `execute()` chạy đồng bộ trên worker, không phải code đang dùng enqueue. MIME/URL hợp lệ chưa chứng minh nội dung và quyền sử dụng đã được kiểm tra độc lập.

## 9. Đăng nhập, đăng ký và đăng xuất

1. Login binding gắn `loginButton` → `login()`; đọc email/password rồi gọi `AuthRepository.login()`.
2. Repository chuẩn hóa email, tra `UserDao`, dùng `PasswordHasher.verify()` kiểm tra mật khẩu qua hash/salt/iterations.
3. Callback kiểm tra màn hình còn sống, xóa mảng password; sai thì thông báo; đúng thì lưu session và `Navigation.routeAuthenticated()`.
4. Ghi nhớ có hai phần: `RememberLoginPreferences` giữ email/checkbox để điền lại; `SessionManager` có thể giữ userId qua các lần khởi động. Không ghi nhớ mật khẩu rõ.
5. Register kiểm tra xác nhận password → `registerUser()` → validate/chống email trùng → hash và insert User với role USER → route.
6. Logout từ Settings có dialog; xác nhận `SessionManager.clear()` và `Navigation.openLogin()`. Navigation clear task để Back không mở màn hình cũ.

**Hàm Android:** `onCreate`, `getText`, `isChecked`, `setOnClickListener`, `getSharedPreferences`, `putLong/getLong`, `apply`, `Intent.addFlags`, `startActivity`, `finish`.

## 10. Bốn tab User và vòng đời

1. `UserHomeActivity` chứa `FragmentContainerView` và `BottomNavigationView`.
2. `setOnItemSelectedListener()` nhận `item.getItemId()` và chọn Fragment.
3. `showFragment()` → `getSupportFragmentManager().beginTransaction().replace(...).commit()`.
4. `onSaveInstanceState()` ghi tab; tạo lại đọc Bundle và chọn đúng trạng thái menu.
5. Back ở tab khác đưa về Home; ở Home chuyển xử lý Back theo dispatcher.
6. MyLibrary, Search, Detail, Reader mở Activity riêng, không phải bốn tab bổ sung.

**Nếu hỏi:** Fragment View có thể bị hủy trong khi object Fragment vẫn tồn tại. Dọn binding ở `onDestroyView`; không dùng binding của View cũ trong callback.

## 11. Nút Đọc sách → EPUB → WebView

1. Detail chỉ bật nút khi sách eligible và nằm trong library; bấm mở `ReaderActivity.createIntent()` với bookId.
2. Sau xác thực, `loadSession()` → `LibraryRepository.getReaderSession()` kiểm tra lại User, membership, publication, hasEbook/readable, rights, EPUB/MIME/URL.
3. `loadContent()` → `ReaderContentRepository.load()` trên worker; tìm cache `getCacheDir()/epub/book-<id>.epub`.
4. Cache hợp lệ thì parse dùng lại; thiếu/hỏng thì tải qua HTTP vào `.part`, kiểm tra rồi đổi thành file EPUB hoàn chỉnh. Stream dùng try-with-resources và `write()`.
5. epub4j `new EpubReader().readEpub(...)` phân tích; spine cung cấp thứ tự đọc, `EpubDocument` cung cấp chapter.
6. Reader `parseLocator()` chọn chapter/ratio; `renderCurrentChapter()` gọi `loadDataWithBaseURL()` với XHTML đã áp style.
7. `WebViewClient.shouldInterceptRequest()` phục vụ tài nguyên đóng gói từ document theo host nội bộ và chặn truy cập không phù hợp; `onPageFinished()` hỗ trợ khôi phục vị trí sau tải trang.

**Nếu hỏi:** WebView hiển thị XHTML, không tự giải nén EPUB. epub4j phân tích nội dung, không phải widget hiển thị. URL base giúp phân giải ảnh/CSS tương đối.

## 12. Cuộn lưu tiến độ, chuyển chương, cỡ chữ và chủ đề

1. `setOnScrollChangeListener()` → `onReaderScrolled()` → remove Runnable cũ và `postDelayed(delayedSave,750)`.
2. `saveProgress()` tính vị trí, tạo `epub:chapter:ratio` rồi `LibraryRepository.saveReadingProgress()`.
3. Repository kiểm tra locator/percent/điều kiện đọc; `ReadingProgressDao.upsertAndSetLibraryStatus()` transaction lưu progress và trạng thái library. Từ 99,5% là FINISHED.
4. `onStop()` cũng gọi lưu; `onDestroy()` dọn callbacks/WebView. Không hứa onDestroy luôn chạy khi process bị kill.
5. Nút chương trước/sau → `changeChapter(-1/+1)`: kiểm tra giới hạn, lưu trước, đặt chapter mới rồi render.
6. Mục lục → `showTableOfContents()` và dialog chọn chương.
7. Nút chữ → `changeFontSize(-2f/+2f)` giới hạn 14–28sp trong ReaderPreferences; theme → `toggleTheme()`; ghi preferences, render lại và giữ tỷ lệ cuộn.

**Nếu thầy hỏi công thức:** `calculateProgress()` tính ratio từ cuộn trong chapter; tổng percent là `(currentChapter + currentChapterRatio) / chapterCount * 100`. Nó coi mỗi chương có cùng trọng số, không đo chính xác số chữ đã đọc.

## 13. Cài đặt, ảnh đại diện và các mục phụ

| Thao tác trên UI | Các bước và phương thức trụ cột |
|---|---|
| Đổi tên/avatar | `PersonalInfoActivity`: `chooseAvatarButton` → `imagePicker.launch()` với MIME ảnh → OpenDocument trả Uri → `takePersistableUriPermission()` thử giữ quyền đọc → Glide preview → `save()` → `AuthRepository.updateUserProfile()` → UserDao → callback/finish. Lưu URI, không tuyên bố đã upload ảnh lên server. |
| Chỉ tải qua Wi-Fi | `PreferencesActivity` gắn `setOnCheckedChangeListener` → `AppPreferences.setWifiOnly()` → SharedPreferences. Repository nội dung đọc tùy chọn khi chuẩn bị tải; bật setting không tạo Receiver. |
| Cỡ chữ mặc định | `SeekBar.setOnSeekBarChangeListener()` → `onProgressChanged()` → ReaderPreferences khi `fromUser` là true; không cần SQLite. |
| Theme toàn app | `AppearanceActivity` và `AppPreferences`; lưu lựa chọn, `AppCompatDelegate.setDefaultNightMode()` áp dụng; có thể làm Activity tái tạo theo cấu hình. |
| Xóa cache trong cài đặt | Dialog → disk worker xóa cache gợi ý Gutendex và `Glide.clearDiskCache()` → main `clearMemory()`/Toast. **Code nút này không xóa thư mục cache EPUB.** Xóa cache toàn app từ hệ điều hành là trường hợp khác. |
| Đổi mật khẩu | Mở ChangePasswordActivity; kiểm tra input/xác nhận; `AuthRepository.changePassword()` rồi DAO lưu hash/salt/iterations mới. Phải đối chiếu điều kiện xác thực trong hàm, không coi nhập email là đủ quyền. |
| Quên mật khẩu | ResetPasswordActivity có luồng khôi phục cục bộ; đọc `resetPassword()` và `resetUserPassword()` trước demo. Không có email/OTP/server chỉ vì nút ghi “quên mật khẩu”. |
| Ngôn ngữ/help | Mở LanguageActivity/HelpCenterActivity; đây là lựa chọn/nội dung UI cục bộ. Không suy diễn tự dịch nội dung sách hoặc có tổng đài chat từ xa. |

Các mục phụ có chỉ mục file, hàm và listener ở [08](08-source-index.md). Khi thầy chọn một mục chưa học, tìm listener của View đó trước rồi lần theo tên hàm — không đoán luồng từ nhãn nút.
