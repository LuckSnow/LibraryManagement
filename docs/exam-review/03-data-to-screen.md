# Remote và SQLite được đưa lên giao diện như thế nào?

## 1. Nhớ hai luồng tổng quát

```text
SQLite:
Fragment/Activity yêu cầu
 → Repository kiểm tra quyền và điều phối
 → DAO lấy SQLiteDatabase và truy vấn
 → Cursor được ánh xạ thành model Book
 → Repository đóng gói kết quả, chuyển về main thread
 → Fragment/Activity cấp danh sách cho Adapter
 → Adapter bind dữ liệu vào các View của item

Remote ở màn tìm Gutendex của Admin:
Activity yêu cầu → GutendexRepository → GutendexApi / Retrofit
 → HTTP response JSON → Gson ánh xạ thành DTO
 → Repository kiểm tra response, ghép trạng thái đã nhập từ SQLite
 → callback về Activity trên main thread
 → GutendexBookAdapter nhận List<GutendexBookDto>
 → holder bind chữ/ảnh/nút vào View
```

DTO không tự truyền dữ liệu. Retrofit/Gson tạo dữ liệu; Repository/callback và các lời gọi hàm đưa dữ liệu đến nơi dùng.

## 2. SQLite lên lưới Khám phá — từng thành phần, từng bước

### Bước 1 — Fragment dựng UI

`DiscoverFragment.onCreateView()` inflate `FragmentDiscoverBinding`, tạo `BookGridAdapter`, gắn GridLayoutManager và setAdapter. Fragment gọi `search()` lúc dựng View và khi chọn thể loại/retry.

### Bước 2 — Fragment phát yêu cầu

```java
application().libraryRepository().discover(
        text(binding.searchInput), selectedCategoryId, result -> { /* ... */ });
```

Đây là lời gọi hàm Java vào Repository dùng chung trong `BookNestApplication`, không phải một HTTP request.

### Bước 3 — Repository kiểm tra và gom dữ liệu

`LibraryRepository.discover()` chuẩn hóa query và đi qua `executeUser()`:

1. Guard xác minh session và role USER.
2. `executors.diskIo().execute(...)` thực hiện công việc SQLite ngoài main thread.
3. `books.searchPublishedBooks(...)` lấy các sách phù hợp.
4. `favorites.listBookIdsForUser(user.id)` lấy trạng thái cá nhân.
5. `categories.listAll()` lấy bộ lọc thể loại.
6. Kết quả gom thành `BookListData`: `books`, `favoriteIds`, `categories`.

`BookListData` là object gom kết quả nghiệp vụ; nó không phải DTO response Gutendex, không phải View hay tài khoản User.

### Bước 4 — DAO tạo truy vấn

`BookDao.searchPublishedBooks(query, categoryId)`:

- Escape `%`, `_` và backslash để tìm chữ người dùng nhập thay vì vô tình coi là wildcard.
- Dùng `is_published = 1` để loại nháp.
- Tìm trong `title` hoặc `author` bằng `LIKE ?`.
- Có category thì `JOIN book_categories`, lọc `bc.category_id = ?`.
- Các giá trị đầu vào đặt trong mảng tham số, không ghép thẳng thành cú pháp SQL.

Hàm phụ `rawQuery(sql,args)` gọi `databaseHelper.getReadableDatabase().rawQuery(sql,args)`.

### Bước 5 — Cursor trở thành Book

DAO dùng try-with-resources cho Cursor, lặp `while (cursor.moveToNext())` rồi `DaoMappers.book(cursor)` tạo model và đưa vào `List<Book>`. `getColumnIndexOrThrow(...)` tìm cột; `getString/getLong/getInt` đọc giá trị.

Cursor không được gửi lên Adapter. Adapter nhận model đã ánh xạ. Cursor được đóng khi rời khối try.

### Bước 6 — Repository trả kết quả về main thread

`executeUser()` dùng `executors.mainThread().execute(() -> callback.onResult(delivered))`. Main executor thực hiện qua `Handler(Looper.getMainLooper()).post(...)`.

Việc đọc SQLite diễn ra ở worker; thao tác cập nhật View nằm trên main thread. Callback thành công không có nghĩa vẫn được phép dùng View cũ: Fragment tiếp tục kiểm tra vòng đời.

### Bước 7 — Fragment xử lý callback

```java
if (!isAdded() || binding == null) return;
showLoading(false);
// Nếu thất bại: hiện error, ẩn danh sách.
categoryAdapter.submit(result.value.categories, selectedCategoryId);
bookAdapter.submit(result.value.books, result.value.favoriteIds);
```

Fragment hiện empty state nếu `books.isEmpty()`, hiện lưới khi có kết quả. Callback đưa dữ liệu về màn hình; màn hình chủ động gọi Adapter.

### Bước 8 — Adapter báo dataset đổi và bind

`submit()` thay collection rồi `notifyDataSetChanged()`. RecyclerView gọi `getItemCount()`, tạo holder khi cần và gọi `onBindViewHolder()`. Holder gọi `setText()`, `setVisibility()`, `setImageResource()` và Glide nạp ảnh.

**Metadata có trong SQLite nhưng ảnh URL vẫn có thể cần mạng/cache Glide.** Danh mục local không có nghĩa mọi tài nguyên ảnh đã offline.

### Bài nói ngắn

> “Dạ, Fragment gọi LibraryRepository để lấy sách. Repository kiểm tra User và chạy DAO ở luồng nền. DAO truy vấn sách đã xuất bản bằng SQLiteDatabase, duyệt Cursor rồi chuyển từng dòng thành Book. Repository trả danh sách cùng trạng thái yêu thích về main thread. Fragment cấp dữ liệu cho Adapter; Adapter cập nhật collection, notify và bind title, author, ảnh vào View của từng item.”

## 3. JSON remote lên danh sách Admin — từng thành phần, từng bước

### Bước 1 — Nhận nội dung tìm kiếm

`GutendexImportActivity` dùng `addTextChangedListener(new TextWatcher(...))`. `afterTextChanged()` gọi `scheduleForQuery()`; `Handler.postDelayed()` chờ 400 ms để giảm request khi gõ liên tục.

`removeCallbacks()` loại lượt chờ trước; `cancelActiveSearchRequest()` hủy Call cũ khi có thể; `requestGeneration` giúp bỏ kết quả trả muộn của lượt cũ. Debounce và loại response cũ là hai nhiệm vụ khác nhau.

### Bước 2 — Activity gọi Repository

`startSearch()` gọi `gutendexRepository().search(query, 1, callback)` và lưu `SearchRequest` để có thể cancel. Trước đó Activity đã cấu hình `resultList` với `LinearLayoutManager` và `GutendexBookAdapter`.

### Bước 3 — Guard và network worker

`GutendexRepository.search()` chuẩn hóa query, kiểm tra Admin, sau đó đưa việc sang `executors.networkIo().execute(...)`. Query toàn số được gửi qua tham số `ids`; query chữ dùng `search`.

### Bước 4 — Retrofit biết URL và tham số bằng interface

Trong `GutendexApi`:

```java
@GET("books/")
Call<GutendexSearchResponse> searchBooks(
        @Query("search") String query,
        @Query("ids") String ids,
        @Query("mime_type") String mimeType,
        @Query("page") int page);
```

`BookNestApplication` cấu hình base URL và `GsonConverterFactory`; `create(GutendexApi.class)` tạo implementation của interface. `@GET` là annotation Retrofit, không phải Java method do Android tự cung cấp.

### Bước 5 — Gửi request và chuyển JSON thành DTO

Repository tạo `Call` rồi gọi `call.execute()` **trên network worker**. Đây là gọi đồng bộ ở worker; không mô tả code hiện tại là `enqueue()`.

Response được kiểm tra HTTP thành công, body và `body.results` không null. Gson converter ánh xạ JSON thành `GutendexSearchResponse`; trường `results` chứa `List<GutendexBookDto>`. DTO có thể có cấu trúc/tên trường theo API khác model lưu SQLite.

Ví dụ cấu trúc minh họa, không phải phản hồi API đã chạy ở lần soạn này:

```text
JSON: {"results": [{"id": 12, "title": "Example", "download_count": 100}]}
 → GutendexSearchResponse.results
 → một GutendexBookDto có id, title và downloadCount
 → Adapter đọc dto.title để gọi TextView.setText(...)
```

Trong DTO, `@SerializedName("download_count")` ánh xạ tên JSON snake_case sang trường Java `downloadCount`. Gson không tự ghi các trường đó xuống SQLite.

### Bước 6 — Phối hợp với dữ liệu cục bộ

Repository tra `BookDao.findByGutendexId()` để nhận biết sách đã nhập. `SearchPage` gom danh sách DTO, thông tin phân trang và tập `importedIds`.

Luồng search này có thể kèm xử lý cập nhật nguồn legacy của bản ghi đã có. Không nên phát biểu tuyệt đối rằng search không thể ghi bất cứ dữ liệu nào. Tuy nhiên **kết quả tìm kiếm không tự tạo toàn bộ sách mới trong danh mục**; việc nhập sách mới là nghiệp vụ `importDraft()` riêng.

### Bước 7 — Callback về Activity

Repository `deliver()` qua main executor. Activity kiểm tra `isFinishing()`, `isDestroyed()` và generation; hiện error khi thất bại; thành công gọi:

```java
adapter.replace(page.books, page.importedIds);
```

Dataset ở đây là DTO, không phải `List<Book>`. Nó phù hợp vì đây là màn xem dữ liệu nguồn trước khi nhập.

### Bước 8 — Adapter hiển thị

`replace()` thay danh sách, chống trùng ID qua `addUnique()`, cập nhật tập đã nhập và notify. Holder bind title, tác giả, nguồn EPUB và trạng thái nút nhập; ảnh đi qua Glide. `getItemViewType()` phân biệt dòng sách với footer tải thêm/thử lại.

### Bước 9 — Cuộn tải trang tiếp

`addOnScrollListener()` → `onScrolled()` → `findLastVisibleItemPosition()` → `loadMoreSearchResults()` khi gần cuối, còn trang và chưa có request đang chạy. Callback thành công gọi `append()` → `notifyItemRangeInserted()` cho mục mới. Footer có trạng thái loading/error/retry riêng.

## 4. Từ remote nhập vào SQLite rồi xuất hiện cho User

1. Click nút nhập trong holder → `listener.onImport(dto)`.
2. Activity xử lý preview và gọi `importDraft(preview, callback)` khi xác nhận nhập.
3. Repository kiểm tra Admin, input và mã Gutendex trùng.
4. Chuyển trường DTO thành model `Book`, trạng thái chưa xuất bản; `BookDao.insertGutendexDraft()` ghi SQLite.
5. Callback cập nhật trạng thái đã nhập bằng `markImported()`/notify, không tự gửi sang một màn User đang tồn tại.
6. Admin xuất bản bằng `setPublished()` khi muốn công bố.
7. User yêu cầu tải danh mục lại → luồng SQLite ở mục 2 → Adapter User hiển thị `Book`.

Hiện import tự gán APPROVED khi có nguồn EPUB phù hợp; đây không phải bước xác nhận bản quyền độc lập. Cần nói đúng hạn chế này.

## 5. Phương thức tự viết và phương thức thư viện

| Nhóm | Phương thức |
|---|---|
| Android/AndroidX | `setOnClickListener`, `addTextChangedListener`, `postDelayed`, `setVisibility`, `setAdapter`, `setLayoutManager`, `onBindViewHolder`, `notifyItemChanged` |
| Java concurrency | `ExecutorService.execute`, `Callable.call` |
| SQLite Android | `rawQuery`, `query`, `moveToNext`, `getColumnIndexOrThrow` |
| Retrofit/Gson | `Call.execute`, `Response.isSuccessful/body`, `GsonConverterFactory.create` |
| Tự viết trong project | `discover`, `searchPublishedBooks`, `search`, `deliver`, `submit`, `replace`, `append`, `markImported`, `DaoMappers.book` |

Đừng nói `submit()` hay `search()` là callback bắt buộc của RecyclerView.

Mở code: [LibraryRepository](../../app/src/main/java/com/example/librarymanagement/data/repository/LibraryRepository.java), [BookDao](../../app/src/main/java/com/example/librarymanagement/data/local/dao/BookDao.java), [DaoMappers](../../app/src/main/java/com/example/librarymanagement/data/local/dao/DaoMappers.java), [GutendexImportActivity](../../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexImportActivity.java), [GutendexRepository](../../app/src/main/java/com/example/librarymanagement/data/repository/GutendexRepository.java), [GutendexApi](../../app/src/main/java/com/example/librarymanagement/data/remote/GutendexApi.java), [GutendexBookAdapter](../../app/src/main/java/com/example/librarymanagement/ui/admin/GutendexBookAdapter.java).
