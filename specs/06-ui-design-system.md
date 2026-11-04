# 06 — UI design system (Vietnamese interface)

## Visual direction
Modern, airy ebook-app style inspired by reference screenshots, not a pixel-for-pixel copy. White/light neutral surfaces, bright orange primary `#FF9800`, dark text, rounded cards/buttons, generous spacing and prominent book covers. Provide dark mode with accessible contrast. Use Material Components and XML Views.

## Design tokens
- Primary `#FF9800`; primary pressed/strong `#F57C00`; light background `#FFFFFF`; surface `#F7F7F7`; primary text `#202124`; secondary text `#666666`.
- Spacing: 4/8/12/16/24/32dp. Rounded corners: 12–20dp. Touch targets >=48dp.
- Typography: readable Android system font; screen title 18–20sp, section 17–18sp, book-card title 12–13sp, author 11–12sp, body 13–14sp and buttons 12–13sp; respect font scaling.
- Book cover aspect ratio around 2:3; placeholder for missing image; avoid layout shift.

## Vietnamese copy (examples)
- Auth: “Đăng nhập”, “Đăng ký”, “Email”, “Mật khẩu”, “Quên mật khẩu” must NOT be shown as a functional feature unless implemented.
- User tabs: “Trang chủ”, “Khám phá”, “Yêu thích”, “Cài đặt”.
- Actions: “Thêm vào thư viện”, “Đã thêm vào thư viện”, “Đọc sách”, “Tiếp tục đọc”, “Bỏ yêu thích”, “Đăng xuất”.
- Admin: “Quản lý sách”, “Nhập sách từ Gutendex”, “Bản nháp”, “Xuất bản”, “Ẩn sách”, “Quản lý thể loại”.
- States: “Đang tải...”, “Không tìm thấy sách”, “Không thể kết nối. Vui lòng thử lại.”, “Sách này chưa hỗ trợ đọc trong ứng dụng.”

## String policy
- All user-facing text, validation messages, snackbar/dialog copy, accessibility content descriptions must use `@string/...` or `getString(R.string...)`.
- English identifiers are for code only; do not translate titles/authors/ebook contents from Gutendex or preserved Open Library records.
- Provide distinct empty/loading/error/success states, confirmation dialogs for delete/logout as appropriate.
- Admin interface is separate from User's four-tab navigation; no fifth User tab.
