# BookNest — Ứng dụng Quản lý Thư viện và Đọc sách EPUB

**BookNest** là ứng dụng Android được phát triển bằng **Java + XML**, sử dụng **SQLite** để quản lý dữ liệu cục bộ và **Gutendex API** để khai thác nguồn sách điện tử từ Project Gutenberg.

Ứng dụng hỗ trợ hai vai trò **User** và **Admin**, cho phép quản lý danh mục sách, khám phá, tìm kiếm, lưu sách yêu thích và đọc sách EPUB trực tiếp trên thiết bị Android.

## 1. Công nghệ và kiến trúc hệ thống

| Công nghệ | Vai trò |
|---|---|
| Java | Xử lý logic và chức năng ứng dụng |
| XML | Thiết kế giao diện Android |
| SQLite | Lưu trữ dữ liệu cục bộ |
| SQLiteOpenHelper / DAO | Quản lý và truy vấn cơ sở dữ liệu |
| SharedPreferences | Lưu phiên đăng nhập và tùy chọn ứng dụng |
| Gutendex REST API | Cung cấp thông tin và tài nguyên sách |
| EPUB | Định dạng sách điện tử được hỗ trợ |
| Android Studio / Gradle | Phát triển và xây dựng ứng dụng |

**Kiến trúc tổng quan:**

```text
Android UI (Activity / Fragment)
              |
       Business Logic
              |
       Data Access Layer
          /       \
       SQLite    Gutendex API
```

Hệ thống phân tách giao diện, xử lý nghiệp vụ và truy cập dữ liệu nhằm thuận tiện cho việc quản lý và mở rộng.

## 2. Chức năng dành cho User và Admin

### User — Người dùng

- Đăng ký, đăng nhập và ghi nhớ đăng nhập.
- Khám phá sách nổi bật, gợi ý và thể loại.
- Tìm kiếm sách và quản lý lịch sử tìm kiếm.
- Xem thông tin chi tiết sách.
- Thêm hoặc xóa sách khỏi danh sách yêu thích.
- Quản lý thư viện cá nhân.
- Đọc sách EPUB trực tiếp trong ứng dụng.
- Điều chỉnh kích thước chữ và chế độ đọc sáng/tối.
- Lưu tiến độ và tiếp tục đọc sách.
- Quản lý thông tin tài khoản và các tùy chọn trong Cài đặt.

### Admin — Quản trị viên

- Dashboard thống kê tổng số sách, sách đã xuất bản, bản nháp và thể loại.
- Thêm, sửa, xóa và quản lý sách.
- Quản lý danh mục thể loại.
- Tìm kiếm và nhập sách từ Gutendex.
- Duyệt và xuất bản sách.
- Quản lý trạng thái bản nháp.
- Đăng xuất khỏi hệ thống quản trị.

**Phân quyền:** Chỉ Admin được quản lý danh mục sách chung. User chỉ có thể khám phá, đọc và lưu sách vào thư viện cá nhân.

## 3. Cơ sở dữ liệu SQLite và API Gutendex

### SQLite

Dữ liệu được lưu cục bộ trên thiết bị, bao gồm:

- **Users:** Tài khoản và vai trò.
- **Books:** Thông tin sách và trạng thái xuất bản.
- **Categories:** Danh mục thể loại.
- **Favorites:** Danh sách sách yêu thích.
- **Personal Library:** Thư viện cá nhân.
- **Reading Progress:** Tiến độ đọc.
- **Search History:** Lịch sử tìm kiếm.

Các nhóm dữ liệu trên mô tả chức năng lưu trữ; tên bảng thực tế được định nghĩa trong mã nguồn.

### Gutendex API

**Endpoint:** https://gutendex.com/books/

Gutendex cung cấp metadata sách như tên, tác giả, ảnh bìa, ngôn ngữ và liên kết EPUB.

Admin có thể nhập sách từ API vào SQLite, sau đó quản lý và xuất bản để User truy cập.

Ứng dụng ưu tiên tài nguyên EPUB hợp lệ, không sử dụng Gutendex làm cơ sở dữ liệu tài khoản.

## 4. Luồng hoạt động và quản lý dữ liệu

### Luồng User

```text
Splash → Welcome (lần đầu) / Login
                     |
                 User Home
                     |
          Khám phá / Tìm kiếm
                     |
                Chi tiết sách
                     |
           Yêu thích / Thư viện
                     |
                EPUB Reader
                     |
              Lưu tiến độ đọc
```

### Luồng Admin

```text
Login → Admin Dashboard
               |
       Quản lý sách / Thể loại
               |
         Nhập từ Gutendex
               |
        Duyệt / Xuất bản
               |
        Cập nhật SQLite
               |
      Hiển thị cho User
```

**Quản lý dữ liệu:**

- SQLite lưu tài khoản, sách, yêu thích và tiến độ đọc.
- SharedPreferences lưu các tùy chọn và trạng thái ứng dụng.
- Gutendex cung cấp dữ liệu sách từ nguồn bên ngoài.
- Dữ liệu Admin và User được chia sẻ trong cùng cơ sở dữ liệu cục bộ trên thiết bị.

## 5. Hướng dẫn cài đặt và chạy ứng dụng

**Yêu cầu:** Android Studio, Android SDK, JDK tương thích với dự án và thiết bị Android hoặc Emulator.

**Bước 1 — Clone repository**

```bash
git clone https://github.com/LuckSnow/LibraryManagement.git
```

**Bước 2 — Mở dự án**

Mở Android Studio → **Open** → chọn thư mục `LibraryManagement`.

**Bước 3 — Đồng bộ Gradle**

Chờ Android Studio hoàn tất quá trình Gradle Sync và tải dependencies cần thiết.

**Bước 4 — Chạy ứng dụng**

Chọn thiết bị Android hoặc Emulator → nhấn **Run**.

**Bước 5 — Sử dụng**

- **User:** Đăng ký hoặc đăng nhập để khám phá và đọc sách.
- **Admin:** Đăng nhập bằng tài khoản quản trị đã cấu hình để quản lý và xuất bản sách.

Cần có Internet khi truy xuất Gutendex hoặc tải nội dung EPUB.

## 6. Cấu trúc thư mục và lưu ý kỹ thuật

Cấu trúc Android Studio tổng quát:

```text
LibraryManagement/
├── app/
│   ├── src/main/
│   │   ├── java/          # Java source code
│   │   ├── res/
│   │   │   ├── layout/    # XML layouts
│   │   │   ├── drawable/  # Icons, backgrounds
│   │   │   ├── values/    # Colors, strings, themes
│   │   │   └── ...
│   │   └── AndroidManifest.xml
│   └── build.gradle(.kts)
├── gradle/
├── settings.gradle(.kts)
└── README.md
```

*Tên package, các thư mục con và định dạng file Gradle phụ thuộc vào cấu trúc thực tế của repository.*

**Lưu ý kỹ thuật:**

- Ứng dụng được phát triển bằng Java và XML Views.
- SQLite lưu dữ liệu cục bộ, không tự động đồng bộ giữa nhiều thiết bị.
- Chỉ sách đã xuất bản mới được hiển thị cho User.
- EPUB Reader phụ thuộc vào tài nguyên EPUB hợp lệ.
- Giao diện được thiết kế thích ứng với nhiều kích thước màn hình Android.
- Không công khai thông tin đăng nhập Admin hoặc dữ liệu nhạy cảm.

## 7. Hạn chế, định hướng phát triển và thông tin dự án

### Hạn chế

- Chưa hỗ trợ đồng bộ dữ liệu giữa nhiều thiết bị.
- Phụ thuộc vào khả năng truy cập Gutendex và tài nguyên EPUB.
- Chưa có hệ thống backend quản trị tập trung.
- Chưa hỗ trợ audiobook hoặc nhiều định dạng đọc khác.

### Định hướng phát triển

- Tích hợp backend và đồng bộ dữ liệu trực tuyến.
- Bổ sung khôi phục mật khẩu qua email an toàn.
- Phát triển hệ thống gợi ý sách cá nhân hóa.
- Nâng cao khả năng đọc sách offline.
- Bổ sung thống kê và mục tiêu đọc sách.

### Thông tin dự án

| Thông tin | Chi tiết |
|---|---|
| Tên ứng dụng | BookNest |
| Nền tảng | Android |
| Công nghệ | Java, XML, SQLite |
| API | Gutendex |
| Repository | [LuckSnow/LibraryManagement](https://github.com/LuckSnow/LibraryManagement) |
| Mục đích | Đồ án phát triển ứng dụng Android |
