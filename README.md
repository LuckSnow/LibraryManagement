# BookNest

Ứng dụng Android quản lý thư viện và đọc EPUB, xây dựng bằng Java, XML Views và SQLite.

## Thiết lập cục bộ

1. Mở dự án bằng Android Studio để IDE tạo `local.properties` với đường dẫn Android SDK.
2. Thêm mật khẩu phát triển cho tài khoản Admin demo vào `local.properties`:

```properties
booknest.demoAdminPassword=YOUR_LOCAL_DEMO_PASSWORD
```

Có thể tham khảo `local.properties.example`. Không commit `local.properties`, mật khẩu,
keystore hoặc token lên Git. Sau khi Gradle sync hoàn tất, chạy cấu hình `app` như một
dự án Android thông thường.

Gutendex là API công khai và không yêu cầu API key.
