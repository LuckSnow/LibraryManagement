# Bản đồ thành phần: ai làm việc gì?

## 1. Tách trách nhiệm trước khi kể luồng

| Thành phần trong BookNest | Câu hỏi nó giải quyết | Ví dụ |
|---|---|---|
| Activity/Fragment | Người dùng nhập/bấm gì? Màn hình hiện gì? | `DiscoverFragment`, `BookEditorActivity` |
| Layout XML | Có View nào, bố trí thế nào? | `fragment_discover.xml`, `item_book_grid.xml` |
| ViewBinding | Java truy cập View của layout bằng cách nào? | `FragmentDiscoverBinding`, `ItemBookGridBinding` |
| Adapter | Danh sách có bao nhiêu item? Bind item vào View thế nào? | `BookGridAdapter`, `GutendexBookAdapter` |
| ViewHolder | Giữ View của một item để tái sử dụng | `BookGridAdapter.BookHolder` |
| LayoutManager | Sắp các item thành hàng dọc, ngang hay lưới? | `LinearLayoutManager`, `GridLayoutManager` |
| Repository | Yêu cầu có hợp lệ/được phép? Phối hợp nguồn nào? | `BookRepository`, `LibraryRepository` |
| DAO | Truy vấn/ghi bảng bằng câu lệnh và API nào? | `BookDao`, `FavoriteDao` |
| DatabaseHelper | Tạo/mở/nâng schema database như thế nào? | `SQLiteOpenHelper`, `booknest.db` version 6 |
| Local model | Dữ liệu ứng dụng được biểu diễn bằng đối tượng nào? | `Book`, `User`, `LibraryBook` |
| API interface | Gọi endpoint, query/path nào? | `GutendexApi` với `@GET`, `@Query`, `@Path` |
| DTO | JSON của dịch vụ được ánh xạ thành dữ liệu Java nào? | `GutendexBookDto`, `GutendexSearchResponse` |
| Domain | Quy tắc/trạng thái dùng chung nằm ở đâu? | `AuthorizationGuard`, `ReaderEligibility`, preferences |
| AppExecutors | Công việc chạy ở worker hay main thread? | `diskIo()`, `networkIo()`, `mainThread()` |
| BookNestApplication | Khởi tạo và cung cấp đối tượng dùng chung | helper, DAO, repository, Retrofit, session |

`domain` trong project còn có phụ thuộc Android/SharedPreferences, không phải tầng domain thuần độc lập với Android. Code phân tầng theo trách nhiệm; không cần tự gọi là MVVM hoàn chỉnh.

## 2. Hai chiều luôn phải kể riêng

```text
Chiều yêu cầu:
User bấm/gõ → Activity/Fragment → Repository → DAO hoặc API

Chiều kết quả:
SQLite → Cursor → model ──────────────┐
HTTP JSON → Gson → DTO ───────────────┤
                                     ▼
                              Repository callback
                                     ▼
                         Activity/Fragment (main thread)
                                     ▼
                       Adapter nhận danh sách và bind View
```

Không phải mọi màn hình đều cần Adapter. Chi tiết một sách dùng `setText()`/Glide trực tiếp; danh sách nhiều sách mới cần Adapter/RecyclerView.

## 3. Repository phối hợp cụ thể thế nào?

Ví dụ `BookRepository.saveManualBook()`:

1. Nhận `BookInput` từ màn hình editor.
2. Qua `executeAdmin()` để kiểm tra quyền với Guard.
3. Chuẩn hóa, validate dữ liệu; nhờ DAO kiểm tra trùng.
4. Gọi `BookDao.saveWithCategories()` để lưu sách và thể loại trong transaction.
5. Chuyển kết quả về main thread qua callback để Activity hiển thị thành công/lỗi.

Repository chịu trách nhiệm quy tắc và điều phối; DAO thực hiện thao tác dữ liệu cụ thể. Adapter không được giao việc xác thực hay tự ghi SQLite.

## 4. Callback không phải DTO

Ví dụ rút gọn:

```java
repository.listAdminBooks(result -> {
    if (result.isSuccess()) adapter.submit(result.value);
});
```

- `result -> { ... }` là lambda thực hiện callback, chạy khi có kết quả.
- `result.value` chứa dữ liệu trả về, ở đây là danh sách `Book`.
- DTO chỉ là object có trường dữ liệu. Nó không “tự gửi sang User.java”.
- `submit()` là hàm project tự viết. Nó thay collection rồi thông báo RecyclerView; không phải API bắt buộc của `RecyclerView.Adapter`.

## 5. Ba ý dễ nhầm cần bỏ

1. “Gọi Repository là tự chạy nền”: không đúng về khái niệm. Trong project, code Repository chủ động đưa việc qua `AppExecutors`.
2. “SQLite thay đổi là RecyclerView tự cập nhật”: không có observer tự động ở các Adapter này. UI cần tải/cấp lại dữ liệu hoặc cập nhật item và gọi notify phù hợp.
3. “Remote bắt buộc qua SQLite trước mới hiển thị”: màn search Admin có thể bind DTO nhận từ API trực tiếp. Chỉ lúc nhập mới chuyển thành `Book` để lưu danh mục.

Mở code: [BookRepository](../../app/src/main/java/com/example/librarymanagement/data/repository/BookRepository.java), [AppExecutors](../../app/src/main/java/com/example/librarymanagement/util/AppExecutors.java), [BookNestApplication](../../app/src/main/java/com/example/librarymanagement/BookNestApplication.java).
