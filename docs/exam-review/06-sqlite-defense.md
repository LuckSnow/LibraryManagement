# Trình bày SQLite ngắn gọn, đúng code và bài giảng

## Bài nói 90 giây

> “Dạ, BookNest dùng SQLite để lưu dữ liệu quan hệ cục bộ, không cần server riêng. Nhóm tạo DatabaseHelper kế thừa SQLiteOpenHelper, tên file booknest.db, version 6. onCreate dùng execSQL tạo bảng; onConfigure bật khóa ngoại; onUpgrade nâng cấu trúc từng phiên bản để giữ dữ liệu.
>
> Database có tám bảng: users, books, categories, book_categories, favorites, user_library, reading_progress và search_history. Danh mục dùng chung trong một bản cài đặt; dữ liệu cá nhân gắn user_id. Sách và thể loại có quan hệ nhiều–nhiều qua bảng nối; tiến độ gắn với mục thư viện của đúng người dùng.
>
> DAO lấy SQLiteDatabase từ helper. Thêm/sửa dùng ContentValues và insert/update, đọc bằng query/rawQuery rồi ánh xạ Cursor thành model, xóa bằng delete. Các giá trị điều kiện được truyền bằng dấu hỏi và mảng tham số. Repository kiểm tra nghiệp vụ/quyền rồi gọi DAO ở worker, sau đó trả kết quả về main thread. Những thao tác nhiều bước cần đồng bộ, như lưu sách và thể loại, dùng transaction để cùng thành công hoặc rollback.”

## 1. Từng bước khởi tạo database

1. `BookNestApplication` tạo `DatabaseHelper`, truyền vào các DAO dùng chung.
2. Constructor helper gọi `super(applicationContext, DATABASE_NAME, null, DATABASE_VERSION)`.
3. Tạo helper chưa đồng nghĩa lập tức mở/tạo file. `getReadableDatabase()`/`getWritableDatabase()` kích hoạt mở, tạo hoặc nâng cấp khi cần.
4. `onConfigure()` gọi `db.setForeignKeyConstraintsEnabled(true)` để áp dụng FK.
5. Database mới: `onCreate(db)` lặp `CURRENT_SCHEMA`, `execSQL(statement)` tạo bảng và index.
6. Database cũ có version thấp hơn: `onUpgrade()` thực hiện từng bước, ví dụ version 5 thêm search_history, version 6 thêm avatar_uri cho users.
7. Không hỗ trợ downgrade: `onDowngrade()` ném SQLiteException.

SQLiteOpenHelper quản lý vòng đời DB/schema; SQLiteDatabase thực thi đọc/ghi; hai lớp phối hợp, không phải hai lựa chọn thay thế bắt buộc loại trừ nhau. `onCreate` DB khác `onCreate` Activity.

## 2. Bảng và khóa phải giải thích được

| Bảng | Chức năng | Khóa/điểm đáng nhớ |
|---|---|---|
| users | Tài khoản, role, hash/salt/iterations, profile | ID; email UNIQUE NOCASE; role CHECK |
| books | Metadata, nguồn đọc và trạng thái sách | ID nội bộ; gutendex_id UNIQUE, có thể null |
| categories | Danh mục thể loại | ID; tên UNIQUE NOCASE |
| book_categories | Nối sách–thể loại nhiều–nhiều | PK(book_id,category_id); book cascade; category restrict |
| favorites | User đánh dấu quan tâm | PK(user_id,book_id) |
| user_library | Sách trong tủ cá nhân, reading_status | PK(user_id,book_id) |
| reading_progress | Locator, percent và thời điểm đọc | PK và FK ghép đến user_library; cascade khi gỡ library |
| search_history | Từ khóa và thời điểm tìm theo user | PK(user_id,keyword), so sánh NOCASE |

Khóa ghép duy nhất trên **cả cặp**; không làm từng user_id hoặc từng book_id riêng lẻ thành duy nhất. Bảng favorites độc lập thư viện; gỡ library không tự xóa favorites. `reading_progress` của một mục thư viện có thể chưa tồn tại, nên quan hệ là 1 tới 0 hoặc 1.

Kiểu cần nhớ theo slide: SQLite có NULL, INTEGER, REAL, TEXT, BLOB. Boolean thường dùng INTEGER 0/1; thời điểm trong project dùng INTEGER; progress_percent REAL có CHECK 0–100. Không có storage class Boolean riêng.

## 3. CRUD — ghép tên hàm với công dụng

| Việc | API/cách làm |
|---|---|
| Thêm | `ContentValues.put(...)` → `insertOrThrow(table,null,values)`; trả row ID, ném lỗi khi thất bại |
| Sửa | `ContentValues` → `update(table,values,"id = ?",args)`; trả số dòng thay đổi |
| Đọc | `query(...)` hoặc `rawQuery(sql,args)` → Cursor → move/get cột → model |
| Xóa | `delete(table,where,args)`; không cần ContentValues; trả số dòng xóa |
| Lệnh không lấy result set | `execSQL(...)`, ví dụ CREATE/ALTER hoặc một số thao tác dọn dữ liệu |

Ví dụ rút gọn từ cách làm BookDao:

```java
ContentValues values = new ContentValues();
values.put("title", book.title);
int updated = db.update("books", values, "id = ?",
        new String[]{String.valueOf(book.id)});
```

`?` giữ chỗ cho **giá trị**, `selectionArgs` cung cấp giá trị tương ứng theo thứ tự. Không dùng để bind tùy ý tên bảng/cột. Query không có đầu vào động có thể không cần `?`. Dùng LIKE thì còn phải xử lý `%`/`_` nếu muốn tìm literal.

Đọc rút gọn:

```java
try (Cursor c = db.rawQuery("SELECT * FROM books WHERE id = ?", args)) {
    if (c.moveToFirst()) return DaoMappers.book(c);
}
```

`Cursor` ban đầu chưa đứng trên dòng dữ liệu; moveToFirst/moveToNext trả boolean có dòng hay không. `DaoMappers` đọc theo tên cột để tạo Book. Try-with-resources tự close Cursor; không cần gửi Cursor lên UI.

Không diễn giải `getReadableDatabase()` là luôn cấp một connection chỉ đọc riêng biệt: trong điều kiện bình thường helper có thể trả cùng đối tượng DB đọc/ghi. Tên hàm thể hiện nhu cầu truy cập, không phải mỗi DAO tạo file mới.

## 4. Transaction cụ thể trong BookDao

`saveWithCategories()`:

1. Lấy `SQLiteDatabase db` bằng writable helper.
2. `beginTransaction()`.
3. ID 0 thì thêm Book; ID khác 0 thì update đúng ID.
4. `replaceCategories()` xóa liên kết cũ rồi thêm liên kết mới theo categoryIds.
5. Khi đủ bước mới `setTransactionSuccessful()`.
6. `finally { endTransaction(); }`; chưa đánh dấu thành công thì rollback.

Ví dụ lỗi: sách đã insert nhưng một categoryId không tồn tại. Khóa ngoại gây lỗi; transaction hoàn tác để không giữ sách và quan hệ nửa chừng.

ACID: Atomicity — trọn vẹn; Consistency — giữ ràng buộc; Isolation — cô lập giao dịch; Durability — bền sau commit theo cơ chế DB. Transaction không thay cho validate quyền/input.

Ví dụ thứ hai: ReadingProgressDao ghi progress và cập nhật reading_status trong một transaction. Kiểm tra library/published trong transaction, lưu theo user-book; xóa mục library thì FK cascade progress.

## 5. Những câu thường bị hỏi tiếp

- **Vì sao không SharedPreferences cho tất cả?** Dữ liệu nhiều bảng, quan hệ, filter, ràng buộc và transaction phù hợp SQLite; preferences cho thiết lập nhỏ.
- **Vì sao không tạo DB riêng mỗi User?** Thiết kế một catalog chung, các quan hệ cá nhân lọc theo ID tài khoản được xác thực.
- **SQLite có tự phân quyền ADMIN/USER không?** Không theo cơ chế server account/GRANT; app tự xây users/role và Guard/Repository kiểm soát.
- **Xóa category đang dùng?** FK RESTRICT và Repository kiểm tra trước để báo lỗi có nghĩa.
- **Schema CASCADE sách thì sao còn chặn xóa?** Repository có chính sách giữ dữ liệu User và từ chối trước; khả năng FK không tự quyết định toàn bộ nghiệp vụ.
- **onUpgrade phải drop bảng như slide?** Không. Ví dụ dạy cách tạo lại; app cần giữ dữ liệu nên migration là phù hợp. Không gọi “thầy dạy sai”, giải thích mục đích ví dụ khác nhu cầu app.
- **Logout?** Chỉ clear session; DB còn. Gỡ app/xóa dữ liệu có thể mất DB. Hai máy không tự đồng bộ.
- **Index có giúp mọi LIKE nhanh không?** Không khẳng định. Index hỗ trợ mẫu truy vấn phù hợp; LIKE chứa `%từ khóa%` không mặc nhiên tận dụng index thông thường như tra bằng equality/prefix.
- **Mọi DAO method đều cần đủ CRUD?** Không. Mỗi hàm chỉ làm phần việc cần; có thể dùng hàm phụ chung, query không cần tham số, có execSQL và transaction riêng.

Mở code: [DatabaseHelper](../../app/src/main/java/com/example/librarymanagement/data/local/DatabaseHelper.java), [BookDao](../../app/src/main/java/com/example/librarymanagement/data/local/dao/BookDao.java), [CategoryDao](../../app/src/main/java/com/example/librarymanagement/data/local/dao/CategoryDao.java), [ReadingProgressDao](../../app/src/main/java/com/example/librarymanagement/data/local/dao/ReadingProgressDao.java).

Nguồn: [slide SQLite](../07Chuong06_SQLite.pdf), trang PDF 5–16 cho khái niệm/helper, 19–24 cho CRUD, 25–32 cho liên hệ danh sách; [Android SQLite](https://developer.android.com/training/data-storage/sqlite), [SQLiteOpenHelper](https://developer.android.com/reference/android/database/sqlite/SQLiteOpenHelper).
