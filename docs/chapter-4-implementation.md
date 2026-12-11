# CHƯƠNG 4. CÀI ĐẶT CÁC CHỨC NĂNG CỦA ỨNG DỤNG BOOKNEST

> Bản thảo để chuyển sang Word. Nội dung và vị trí mã được đối chiếu với mã nguồn hiện tại; số dòng có thể thay đổi sau khi sửa chương trình. Các khung **[CHÈN HÌNH]** là gợi ý ảnh cần tự chụp, không phải kết quả kiểm thử đã xác nhận. Khi đưa mã vào báo cáo, chỉ giữ đoạn tiêu biểu và ghi nguồn ngay dưới đoạn mã.

## 4.1. Tổ chức cài đặt và phạm vi trình bày

BookNest được cài đặt bằng Java và giao diện XML. Activity/Fragment nhận thao tác từ người dùng, repository xử lý quy tắc nghiệp vụ và điều phối công việc nền, DAO truy xuất cơ sở dữ liệu SQLite. Dữ liệu sách mà User duyệt là danh mục cục bộ; Gutendex chỉ phục vụ việc Admin tìm và nhập thông tin sách. Chương này trình bày bốn nhóm chức năng tiêu biểu: xác thực; quản trị danh mục và nhập Gutendex; khám phá, yêu thích và thư viện cá nhân; đọc EPUB và lưu tiến độ. Thiết kế bảng, quan hệ dữ liệu và phân quyền đã trình bày ở Chương 3 nên ở đây chỉ nhắc lại khi cần giải thích mã.

Nên dùng cùng một khuôn cho mỗi chức năng khi chuyển sang Word: mục đích → ảnh giao diện → cấu trúc XML tiêu biểu → luồng xử lý Java → dữ liệu/quy tắc nghiệp vụ → nhận xét. Không nên chụp toàn bộ file XML hoặc dán cả Activity dài nhiều trang; ảnh màn hình ứng dụng và 5–12 dòng mã trọng tâm sẽ dễ theo dõi hơn.

## 4.2. Xác thực và điều hướng theo vai trò

### 4.2.1. Giao diện đăng nhập và đăng ký

Màn hình đăng nhập khai báo các ô email, mật khẩu, tùy chọn ghi nhớ phiên cùng nút đăng nhập/đăng ký trong [activity_login.xml](../app/src/main/res/layout/activity_login.xml#L41). Màn hình đăng ký bổ sung họ tên và xác nhận mật khẩu tại [activity_register.xml](../app/src/main/res/layout/activity_register.xml#L41). Mỗi layout có lớp ViewBinding tương ứng, nhờ đó Activity truy cập trực tiếp các View có `id` thay vì tìm bằng `findViewById()`.

Ví dụ, đoạn XML sau thể hiện cách bố trí ô email và phần nhập trong màn hình đăng nhập:

```xml
<com.google.android.material.textfield.TextInputLayout
    android:id="@+id/email_layout"
```

Nguồn: [activity_login.xml, dòng 41–42](../app/src/main/res/layout/activity_login.xml#L41); phần `TextInputEditText` nằm ngay bên trong ở dòng 49–56. Trong Word, có thể chụp layout ở chế độ **Design** và ảnh màn hình thiết bị, nhưng chỉ cần một ảnh giao diện thật làm minh chứng chính.

**[CHÈN HÌNH 4.1: Màn hình đăng nhập trên thiết bị]** Chụp đủ ô email, mật khẩu, nút đăng nhập và liên kết đăng ký. Không để lộ mật khẩu hoặc email cá nhân trong ảnh.

**[CHÈN HÌNH 4.2: Màn hình đăng ký]** Chụp sau khi nhập dữ liệu giả; nếu muốn minh họa kiểm tra đầu vào, thêm ảnh trạng thái báo lỗi ngay bên cạnh hoặc để sang Chương 5.

### 4.2.2. Xử lý tài khoản, mật khẩu và phiên đăng nhập

Trong [LoginActivity.java](../app/src/main/java/com/example/librarymanagement/ui/auth/LoginActivity.java#L64), thao tác đăng nhập lấy dữ liệu từ giao diện rồi gọi `AuthRepository.login()`. Repository chuẩn hóa email, tra tài khoản theo email và kiểm tra mật khẩu. Phần quyết định đăng nhập nằm ở [AuthRepository.java, dòng 103–116](../app/src/main/java/com/example/librarymanagement/data/repository/AuthRepository.java#L103):

```java
User user = userDao.findByEmail(normalizedEmail);
if (user == null || !passwordHasher.verify(passwordCopy, user)) {
    return Result.failure(AuthError.INVALID_CREDENTIALS);
}
return Result.success(user);
```

Tài khoản đăng ký công khai luôn nhận vai trò `USER`, không có lựa chọn tạo Admin từ giao diện. Xem [AuthRepository.java, dòng 37–54](../app/src/main/java/com/example/librarymanagement/data/repository/AuthRepository.java#L37), đặc biệt giá trị `ROLE_USER` ở dòng 52. Mật khẩu được băm bằng `PBKDF2WithHmacSHA256` và salt ngẫu nhiên; xem [PasswordHasher.java](../app/src/main/java/com/example/librarymanagement/domain/PasswordHasher.java#L17). Báo cáo không nên trình bày salt hay hash như mật khẩu có thể giải mã.

Sau khi đăng nhập thành công, [LoginActivity.java, dòng 82–84](../app/src/main/java/com/example/librarymanagement/ui/auth/LoginActivity.java#L82) lưu `userId` qua `SessionManager` rồi điều hướng theo vai trò bằng [Navigation.java](../app/src/main/java/com/example/librarymanagement/ui/Navigation.java#L35). `SessionManager` chỉ quản lý phiên, không chứa danh mục hay mật khẩu; khi đăng xuất, việc xóa phiên không đồng nghĩa xóa SQLite. Xem [SessionManager.java](../app/src/main/java/com/example/librarymanagement/domain/SessionManager.java#L19).

**[CHÈN HÌNH 4.3: Hai điểm đến sau đăng nhập]** Nếu cần minh họa phân quyền, đặt hai ảnh nhỏ cạnh nhau: trang Admin và trang User. Ghi rõ đó là hai tài khoản khác nhau trên **cùng một app và cùng thiết bị**, không phải hai ứng dụng.

## 4.3. Quản trị danh mục sách và nhập từ Gutendex

### 4.3.1. Quản lý sách và thể loại

Admin vào màn hình danh sách sách tại [AdminBooksActivity.java](../app/src/main/java/com/example/librarymanagement/ui/admin/AdminBooksActivity.java#L42), mở [BookEditorActivity.java](../app/src/main/java/com/example/librarymanagement/ui/admin/BookEditorActivity.java#L122) để thêm/sửa thông tin và chọn thể loại. `BookRepository.saveManualBook()` kiểm tra dữ liệu trước khi gọi `BookDao.saveWithCategories()`; việc lưu sách và liên kết thể loại được đặt trong một transaction tại [BookDao.java, dòng 33–53](../app/src/main/java/com/example/librarymanagement/data/local/dao/BookDao.java#L33). Vì vậy nếu một thao tác trong nhóm ghi thất bại, transaction không được đánh dấu thành công và SQLite rollback.

Việc hiện hoặc ẩn sách không chỉ đổi giao diện nút. [AdminBooksActivity.java, dòng 73–82](../app/src/main/java/com/example/librarymanagement/ui/admin/AdminBooksActivity.java#L73) gọi `BookRepository.setPublished()`, còn repository kiểm tra quyền Admin và cập nhật trạng thái bản ghi tại [BookRepository.java, dòng 129–140](../app/src/main/java/com/example/librarymanagement/data/repository/BookRepository.java#L129). Danh sách thể loại do [AdminCategoriesActivity.java](../app/src/main/java/com/example/librarymanagement/ui/admin/AdminCategoriesActivity.java#L42) quản lý. Xóa sách có hộp xác nhận tại `AdminBooksActivity`; không diễn đạt đây là xóa mềm nếu mã thực tế gọi `deleteBook()`.

**[CHÈN HÌNH 4.4: Danh sách sách của Admin]** Chụp một bản nháp và một sách đã xuất bản để làm rõ trạng thái. Nếu danh mục chưa có cả hai trạng thái, dùng ảnh màn hình biên tập thay vì dựng kết quả giả.

**[CHÈN HÌNH 4.5: Màn hình thêm/sửa sách hoặc quản lý thể loại]** Chỉ chọn một ảnh có nhiều thông tin nhất; mô tả liên kết giữa trường nhập và bản ghi SQLite ở chú thích.

### 4.3.2. Tìm và xem trước sách từ Gutendex

Màn hình [activity_gutendex_import.xml](../app/src/main/res/layout/activity_gutendex_import.xml#L39) có ô tìm kiếm, danh sách kết quả, trạng thái tải/lỗi và thao tác làm mới. [GutendexImportActivity.java](../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexImportActivity.java#L342) mở hộp xem trước metadata và khả năng đọc EPUB trước khi nhập. [GutendexRepository.java](../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java#L275) lựa chọn nguồn có MIME EPUB và URL phù hợp. Việc tìm qua mạng, chuyển DTO và xử lý kết quả nằm trong repository, không trực tiếp ghi danh mục khi User duyệt sách.

**[CHÈN HÌNH 4.6: Kết quả tìm kiếm Gutendex và hộp xem trước]** Nên dùng hai ảnh đặt cạnh nhau: bên trái danh sách kết quả, bên phải hộp xem trước một sách. Chú thích rõ metadata đến từ API; bản ghi SQLite chỉ được tạo sau thao tác nhập.

### 4.3.3. Lưu bản nháp và xuất bản

Khi Admin xác nhận nhập, `importDraft()` kiểm tra quyền Admin và trùng `gutendex_id`, tạo một `Book` có `published = false`, rồi gọi DAO lưu vào SQLite. Phần then chốt nằm ở [GutendexRepository.java, dòng 224–263](../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java#L224):

```java
EbookSource source = preview.ebookSource;
boolean readable = source != null;
Book draft = new Book(
        0L,
        preview.book.id,
```

Trong đối tượng `Book`, giá trị `published` được truyền là `false` ở [dòng 259](../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java#L259), sau đó DAO gọi `insertGutendexDraft()` ở dòng 262. Nếu không có EPUB phù hợp, sách vẫn có thể là bản nháp chỉ chứa metadata. Admin phải xuất bản bằng thao tác riêng thì sách mới xuất hiện trong danh mục User.

**Giới hạn cần ghi trung thực:** mã hiện tại tự đặt `rightsStatus = "APPROVED"` khi tìm được nguồn EPUB, xem [dòng 257](../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java#L257). Chưa có bước xác nhận quyền sử dụng độc lập trong giao diện nhập. Do đó không viết rằng Admin đã kiểm tra bản quyền trước khi nhập hoặc rằng mọi EPUB từ Gutendex đều được phép đọc. Đây là điểm cần hoàn thiện nếu ứng dụng được sử dụng ngoài phạm vi demo/học tập.

**[CHÈN HÌNH 4.7: Bản nháp sau khi nhập và trạng thái sau xuất bản]** Tốt nhất chụp cùng một sách ở danh sách Admin trước/sau thao tác xuất bản; nếu dùng hai ảnh thì đặt nhãn “Trước” và “Sau”.

## 4.4. Khám phá, yêu thích và thư viện cá nhân

### 4.4.1. Điều hướng bốn tab và tìm sách

Giao diện User có một `FragmentContainerView` và `BottomNavigationView` trong [activity_user_home.xml](../app/src/main/res/layout/activity_user_home.xml#L9). [UserHomeActivity.java, dòng 33–43](../app/src/main/java/com/example/librarymanagement/ui/user/UserHomeActivity.java#L33) thay Fragment tương ứng với bốn tab **Trang chủ – Khám phá – Yêu thích – Cài đặt**. Thư viện cá nhân là màn hình mở từ Home/Settings, không phải tab thứ năm; xem [UserHomeActivity.java, dòng 104–107](../app/src/main/java/com/example/librarymanagement/ui/user/UserHomeActivity.java#L104).

`DiscoverFragment` hiển thị danh sách thể loại và lưới sách bằng RecyclerView tại [fragment_discover.xml](../app/src/main/res/layout/fragment_discover.xml#L42). Khi người dùng tìm/lọc, Fragment gọi `LibraryRepository.discover()` tại [DiscoverFragment.java, dòng 76–95](../app/src/main/java/com/example/librarymanagement/ui/user/DiscoverFragment.java#L76). Repository lấy sách đã xuất bản qua DAO và trạng thái yêu thích theo tài khoản; không hiển thị trực tiếp kết quả Gutendex cho User. Xem [LibraryRepository.java, dòng 71–77](../app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java#L71) và [BookDao.java, dòng 149–173](../app/src/main/java/com/example/librarymanagement/data/local/dao/BookDao.java#L149).

**[CHÈN HÌNH 4.8: Bốn tab của User]** Chụp trang User sao cho thanh điều hướng dưới hiện rõ; khoanh/đánh số bốn tab trong Word nếu cần.

**[CHÈN HÌNH 4.9: Màn hình Khám phá với lọc thể loại hoặc kết quả tìm kiếm]** Chọn trường hợp có dữ liệu thực, thể hiện ít nhất một thẻ sách và vùng lọc.

### 4.4.2. Sách yêu thích và thư viện của từng tài khoản

Từ [BookDetailActivity.java, dòng 43–48](../app/src/main/java/com/example/librarymanagement/ui/user/BookDetailActivity.java#L43), User có thể đánh dấu yêu thích, thêm vào thư viện và mở Reader khi đủ điều kiện. Repository luôn lấy `user.id` của phiên đã xác thực. Ví dụ, thao tác yêu thích kiểm tra sách đã xuất bản, rồi thêm/xóa bản ghi gắn với cặp `(user.id, bookId)`:

```java
if (favorites.exists(user.id, bookId)) {
    favorites.remove(user.id, bookId);
    return Result.success(false);
}
```

Nguồn: [LibraryRepository.java, dòng 142–158](../app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java#L142). `toggleLibrary()` cũng dùng cùng phạm vi tài khoản tại [dòng 161–178](../app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java#L161). Dữ liệu yêu thích được tải tại [FavoritesFragment.java](../app/src/main/java/com/example/librarymanagement/ui/user/FavoritesFragment.java#L44); danh sách thư viện và đổi trạng thái đọc nằm ở [MyLibraryActivity.java](../app/src/main/java/com/example/librarymanagement/ui/user/MyLibraryActivity.java#L59). Việc loại sách khỏi thư viện có xác nhận ở Activity này; không nên mô tả thao tác ấy như xóa sách khỏi danh mục chung.

**[CHÈN HÌNH 4.10: Chi tiết sách với nút Yêu thích/Thêm vào thư viện/Đọc]** Chụp một sách đọc được và nếu cần thêm một sách metadata-only để minh họa nút Đọc bị vô hiệu. Ghi rõ trạng thái mỗi sách.

**[CHÈN HÌNH 4.11: Yêu thích và Thư viện cá nhân]** Có thể ghép hai ảnh cùng kích thước, chụp dưới cùng một tài khoản; tránh dùng dữ liệu cá nhân thật. Ở Chương 5 mới dùng ảnh/ca kiểm thử để chứng minh hai tài khoản không nhìn thấy dữ liệu của nhau.

## 4.5. Đọc EPUB và lưu tiến độ

### 4.5.1. Điều kiện mở sách và nạp nội dung

Không phải mọi sách đã xuất bản đều có thể đọc. [ReaderEligibility.java, dòng 14–26](../app/src/main/java/com/example/librarymanagement/domain/ReaderEligibility.java#L14) yêu cầu sách được xuất bản, có nguồn đọc, trạng thái quyền `APPROVED`, định dạng EPUB, MIME và URL phù hợp. [LibraryRepository.getReaderSession()](../app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java#L201) kiểm tra thêm rằng User đã đưa sách vào thư viện:

```java
LibraryBook entry = library.findEntry(user.id, bookId);
if (entry == null) return Result.failure(LibraryError.BOOK_NOT_IN_LIBRARY);
ReaderEligibility.DenialReason denial = ReaderEligibility.check(entry.book);
if (denial != null) return Result.failure(LibraryError.READER_NOT_AVAILABLE);
```

[ReaderActivity.java](../app/src/main/java/com/example/librarymanagement/ui/reader/ReaderActivity.java#L116) lấy phiên đọc rồi tải nội dung qua [ReaderContentRepository.java](../app/src/main/java/com/example/librarymanagement/data/repository/ReaderContentRepository.java#L66). Tệp EPUB được lưu ở thư mục con `epub` của `getCacheDir()` và được đọc lại khi cache còn hợp lệ; nếu cache mất, ứng dụng cần tải lại khi có mạng. Đây không phải cam kết đọc ngoại tuyến vĩnh viễn. Mã tạo cache ở [ReaderContentRepository.java, dòng 62](../app/src/main/java/com/example/librarymanagement/data/repository/ReaderContentRepository.java#L62), xử lý tệp cache/tệp tải dở ở dòng 108–134 và phân tích EPUB bằng epub4j ở dòng 298–309. Layout Reader chứa `WebView` cùng các nút chuyển chương, mục lục, cỡ chữ, chủ đề tại [activity_reader.xml](../app/src/main/res/layout/activity_reader.xml#L30).

**[CHÈN HÌNH 4.12: Màn hình đọc EPUB]** Chụp trang sách thực sự đã tải được, có thanh tiêu đề và điều khiển; không dùng ảnh bìa thay cho nội dung Reader. Có thể che nội dung dài nếu lo vấn đề bản quyền.

### 4.5.2. Tùy chỉnh hiển thị, tiến độ và đọc tiếp

[ReaderActivity.java, dòng 100–107](../app/src/main/java/com/example/librarymanagement/ui/reader/ReaderActivity.java#L100) gắn sự kiện cho tăng/giảm cỡ chữ, đổi chủ đề, chuyển chương và mở mục lục. Khi vị trí đọc thay đổi hoặc màn hình dừng, Activity tạo locator dạng `epub:<chương>:<vị trí>` và gọi repository lưu tiến độ; xem [ReaderActivity.java, dòng 279–320](../app/src/main/java/com/example/librarymanagement/ui/reader/ReaderActivity.java#L279) và [dòng 442–445](../app/src/main/java/com/example/librarymanagement/ui/reader/ReaderActivity.java#L442). Khi mở lại, `restorePosition()` dùng tiến độ đã lưu ở [dòng 300–309](../app/src/main/java/com/example/librarymanagement/ui/reader/ReaderActivity.java#L300).

Repository kiểm tra tính hợp lệ của locator/phần trăm, xác nhận quyền đọc rồi cập nhật `reading_progress` và trạng thái thư viện (`READING` hoặc `FINISHED`) tại [LibraryRepository.java, dòng 212–230](../app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java#L212). Hai thay đổi được DAO thực hiện trong transaction tại [ReadingProgressDao.java, dòng 30–71](../app/src/main/java/com/example/librarymanagement/data/local/dao/ReadingProgressDao.java#L30); vì vậy không mô tả tiến độ như dữ liệu chỉ giữ trong bộ nhớ giao diện.

**[CHÈN HÌNH 4.13: Reader sau khi đổi cỡ chữ/chủ đề]** Đặt hai ảnh trước/sau cạnh nhau nếu thay đổi nhìn rõ; không cần chụp riêng cả bốn nút.

**[CHÈN HÌNH 4.14: Đọc tiếp sau khi đóng và mở lại]** Chụp trang Thư viện có mục “Đọc tiếp” và Reader tại vị trí khôi phục. Chỉ đưa vào như minh chứng kết quả nếu đã thực sự chạy trên thiết bị; quy trình kiểm thử chi tiết để Chương 5.

## 4.6. Nhận xét về phần cài đặt

Các nhóm chức năng dùng chung một cơ sở dữ liệu SQLite và tách rõ quyền Admin/User tại tầng nghiệp vụ, không chỉ ẩn nút ở giao diện. Dữ liệu yêu thích, thư viện và tiến độ đọc được gắn với tài khoản đang đăng nhập. Mạng được dùng để lấy metadata từ Gutendex và tải EPUB đủ điều kiện; việc duyệt danh mục User dựa trên sách đã xuất bản trong SQLite. Cơ chế cache giúp tái sử dụng tệp EPUB khi còn tồn tại, nhưng không bảo đảm dữ liệu đọc ngoại tuyến lâu dài. Riêng việc xác nhận quyền sử dụng nội dung trước khi đánh dấu sách đọc được vẫn là giới hạn hiện tại, cần nêu lại ở Chương 5 cùng hướng hoàn thiện.

### Gợi ý chọn ảnh và trích mã khi chuyển sang Word

Nếu báo cáo bị dài, ưu tiên **Hình 4.1, 4.4, 4.6, 4.8, 4.10, 4.11, 4.12, 4.14**; các ảnh còn lại có thể gộp thành cặp hoặc bỏ. Mỗi ảnh nên có số hình, chú thích hành động/trạng thái, và thống nhất kích thước. Với đoạn mã, nên trích tối đa một đoạn XML và một đoạn Java/DAO cho một nhóm chức năng; đặt tên file và dòng dưới hình mã, không dùng ảnh chụp màn hình IDE làm nguồn chính vì chữ nhỏ. Trước khi nộp, chạy lại app và đối chiếu tên nút/chuỗi tiếng Việt trên máy với chú thích hình.
