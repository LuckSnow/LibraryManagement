# Đề cương báo cáo đồ án BookNest

Tài liệu này là khung nội dung để chuyển vào `report.docx`. Báo cáo tập trung vào cách BookNest giải quyết các nghiệp vụ quản lý sách và đọc EPUB trên một thiết bị Android. Mỗi hình, đoạn mã và kết quả kiểm thử cần có lời giải thích gắn với một yêu cầu cụ thể; các chỗ `[CHÈN ...]` là vị trí để bổ sung minh chứng thực tế.

## Nguyên tắc trình bày chung

- Dùng năm chương dưới đây. Chương 4 là trọng tâm, nhưng Chương 3 phải giải thích thiết kế trước khi Chương 4 trình bày mã nguồn.
- Viết về chức năng thực sự có trong phiên bản đem báo cáo. Đối chiếu từng mô tả với màn hình và mã nguồn hiện tại; không trình bày tính năng dự kiến như kết quả đã hoàn thành.
- Với code, chọn một đoạn XML và một đoạn Java ngắn cho ý cần giải thích, kèm tên file và chú thích. Không chép nguyên Activity hoặc layout nhiều trang. Có thể đưa mã dài vào phụ lục hoặc dẫn đến repository.
- Mỗi hình có số, tên, nguồn và một câu trong nội dung dẫn đến hình. Ảnh chụp từ ứng dụng ghi “Nguồn: nhóm thực hiện”; sơ đồ tự vẽ ghi tương tự. Nếu dùng hình lý thuyết của bên khác, ghi nguồn và trích dẫn.
- Không đưa mật khẩu, dữ liệu cá nhân thật, khóa cấu hình hoặc thông tin nhạy cảm vào ảnh màn hình và log.

## Chương 1 Tổng quan và yêu cầu

### 1.1 Bối cảnh và lý do chọn đề tài

Nêu nhu cầu tra cứu danh mục, lưu sách yêu thích, quản lý thư viện cá nhân và tiếp tục đọc trên điện thoại. Trình bày bài toán cụ thể của nhóm, tránh mô tả BookNest như trình quản lý mọi tệp EPUB trên thiết bị.

`[CHÈN HÌNH 1.1: Sơ đồ bối cảnh — Admin quản lý danh mục, User khám phá và đọc sách, Gutendex cung cấp metadata/EPUB]`

Bản vẽ chỉnh sửa: [Hình 1.1 — Bối cảnh BookNest](figures/figure-1-1-booknest-context.excalidraw).

### 1.2 Mục tiêu và phạm vi

Giải thích một app và một SQLite database trên cùng thiết bị, hai vai trò Admin/User, dữ liệu cá nhân theo từng tài khoản. Nêu rõ phạm vi đọc EPUB đủ điều kiện và giới hạn không đồng bộ giữa thiết bị.

### 1.3 Yêu cầu chức năng và phi chức năng

Lập bảng ngắn: mã yêu cầu, chức năng, vai trò, kết quả mong đợi. Nhóm yêu cầu theo xác thực, quản trị danh mục, khám phá sách, thư viện cá nhân và đọc sách. Yêu cầu phi chức năng gồm dữ liệu bền vững, phân quyền, thao tác nền, giao diện tiếng Việt.

`[CHÈN HÌNH 1.2: Sơ đồ ca sử dụng tổng quan Admin và User; chỉ vẽ những chức năng đã triển khai]`

Bản vẽ chỉnh sửa: [Hình 1.2 — Ca sử dụng tổng quan](figures/figure-1-2-booknest-use-cases.excalidraw).

## Chương 2 Kiến thức và công nghệ sử dụng

Mỗi mục trả lời ba ý: khái niệm ngắn gọn, BookNest dùng ở đâu, lý do phù hợp. Không cần liệt kê toàn bộ thành phần Android không có trong ứng dụng.

### 2.1 Activity Fragment và XML Views

Giải thích Activity quản lý màn hình, Fragment tổ chức nội dung bốn tab của User, XML mô tả bố cục, ViewBinding liên kết View với Java. Dùng một màn hình thật làm ví dụ.

`[CHÈN HÌNH 2.1: Sơ đồ Activity chứa bốn Fragment Trang chủ, Khám phá, Yêu thích, Cài đặt — tự vẽ theo ứng dụng]`

### 2.2 SQLite và SQLiteOpenHelper

Giới thiệu bảng, khóa chính/khóa ngoại, transaction; nêu `DatabaseHelper`, DAO và repository trong BookNest. Phân biệt catalog dùng chung với bảng cá nhân gắn `user_id`.

`[CHÈN HÌNH 2.2: Sơ đồ luồng Repository → DAO → SQLiteOpenHelper → booknest.db]`

### 2.3 SharedPreferences và phiên đăng nhập

Trình bày việc lưu `userId`/tùy chọn tối thiểu, tra lại vai trò từ SQLite, và đăng xuất chỉ xóa phiên. Không mô tả SharedPreferences như nơi lưu catalog hay mật khẩu.

### 2.4 Retrofit Gson và nguồn Gutendex

Giải thích lời gọi REST, chuyển JSON thành đối tượng Java, kiểm tra nguồn EPUB và quyền sử dụng trước khi nhập. Metadata từ Gutendex được lưu vào danh mục cục bộ qua thao tác của Admin.

`[CHÈN HÌNH 2.3: Luồng Gutendex API → DTO → Repository → bản nháp sách trong SQLite]`

### 2.5 EPUB và đọc sách

Giải thích ngắn cấu trúc EPUB, spine/chương và tài nguyên đóng gói. Nêu vì sao cần kiểm tra định dạng, URL, quyền sử dụng và tư cách thành viên thư viện trước khi mở Reader.

`[CHÈN HÌNH 2.4: Minh họa cấu trúc EPUB và luồng hiển thị từng chương — tự vẽ]`

## Chương 3 Phân tích và thiết kế hệ thống

### 3.1 Luồng nghiệp vụ

Trình bày hai luồng quan trọng: Admin đăng nhập → nhập/tạo bản nháp → duyệt → xuất bản; User đăng nhập → khám phá sách đã xuất bản → thêm vào thư viện → đọc EPUB → lưu tiến độ. Nêu rõ sách đã xuất bản vẫn có thể chỉ có metadata.

`[CHÈN HÌNH 3.1: Activity diagram hoặc flowchart cho luồng Admin nhập và xuất bản sách]`

`[CHÈN HÌNH 3.2: Activity diagram hoặc flowchart cho luồng User thêm sách và đọc tiếp]`

### 3.2 Kiến trúc ứng dụng

Diễn giải chiều đi của dữ liệu: giao diện Java/XML → repository kiểm tra nghiệp vụ và vai trò → DAO/SQLite hoặc Retrofit/Gutendex → kết quả trả về giao diện. Chỉ ra công việc database/network chạy trên executor và cập nhật UI trên main thread.

`[CHÈN HÌNH 3.3: Sơ đồ kiến trúc lớp; ghi tên lớp thực tế thay vì các hộp chung chung]`

### 3.3 Thiết kế cơ sở dữ liệu

Vẽ ERD cho `users`, `books`, `categories`, `book_categories`, `favorites`, `user_library`, `reading_progress`. Nếu báo cáo lịch sử tìm kiếm thì bổ sung `search_history`. Giải thích một vài quan hệ quan trọng và vì sao bảng cá nhân có cặp khóa `(user_id, book_id)`.

`[CHÈN HÌNH 3.4: ERD từ schema hiện tại trong DatabaseHelper.java]`

### 3.4 Quy tắc phân quyền và tính toàn vẹn

Nêu Admin mới được sửa danh mục; User chỉ thấy sách đã xuất bản; yêu thích, thư viện và tiến độ thuộc đúng User. Mô tả transaction, ràng buộc khóa ngoại và cách giữ dữ liệu khi đăng xuất. Có thể dùng bảng “quy tắc → lớp thực hiện → ca kiểm thử” thay cho đoạn văn dài.

## Chương 4 Cài đặt các chức năng

Chọn khoảng 1–2 màn hình đại diện cho mỗi nhóm chức năng. Các màn hình phụ tương tự chỉ cần ảnh và mô tả ngắn; tránh lặp lại cùng một cấu trúc XML/Java.

### Khuôn viết cho mỗi chức năng

1. **Mục tiêu và thao tác:** người dùng nào sử dụng, đầu vào, kết quả mong đợi.
2. **Giao diện:** ảnh màn hình thật và các thành phần XML chính; giải thích bố cục, không liệt kê từng thuộc tính trang trí.
3. **Xử lý:** đoạn Java nhận sự kiện, kiểm tra điều kiện, gọi repository/DAO và cập nhật UI. Khi cần, thêm sơ đồ tuần tự ngắn.
4. **Dữ liệu và ràng buộc:** bảng được đọc/ghi, phân quyền, trường hợp lỗi hoặc trùng lặp.
5. **Kết quả:** một ảnh trạng thái sau thao tác hoặc dẫn đến ca kiểm thử ở Chương 5.

Đoạn mẫu: “Hình 4.x cho thấy màn hình Khám phá. Bố cục `fragment_discover.xml` gồm vùng tìm kiếm, bộ lọc thể loại và RecyclerView. Khi người dùng thay đổi từ khóa, `DiscoverFragment` gọi tầng repository để lấy các sách đã xuất bản từ SQLite, sau đó cập nhật danh sách. Đoạn mã 4.x minh họa điểm gọi này.” Thay câu cuối bằng phân tích mã thực tế sau khi chọn đoạn trích.

### 4.1 Xác thực và phân vai

Màn hình gợi ý: đăng nhập, đăng ký. Phân tích XML form, kiểm tra dữ liệu nhập, `AuthRepository`, mật khẩu băm, `SessionManager` và điều hướng theo role trong SQLite.

`[CHÈN HÌNH 4.1: Màn hình đăng nhập]` `[CHÈN HÌNH 4.2: Màn hình đăng ký và thông báo kiểm tra dữ liệu]`

File tham chiếu: `activity_login.xml`, `LoginActivity.java`, `activity_register.xml`, `RegisterActivity.java`, `AuthRepository.java`, `SessionManager.java`.

### 4.2 Quản trị sách và nhập Gutendex

Màn hình gợi ý: dashboard Admin, danh sách sách, nhập Gutendex, biên tập bản nháp. Tập trung vào tìm kiếm API, kiểm tra EPUB/quyền sử dụng, tránh nhập trùng, lưu bản nháp và xuất bản theo thao tác Admin.

`[CHÈN HÌNH 4.3: Dashboard Admin]` `[CHÈN HÌNH 4.4: Kết quả tìm kiếm Gutendex và màn hình xác nhận nhập]` `[CHÈN HÌNH 4.5: Sách ở trạng thái bản nháp rồi được xuất bản]`

File tham chiếu: `activity_admin_dashboard.xml`, `activity_gutendex_import.xml`, `activity_book_editor.xml`, các Activity tương ứng, `GutendexRepository.java`, `BookRepository.java`, `BookDao.java`.

### 4.3 Khám phá yêu thích và thư viện cá nhân

Màn hình gợi ý: Trang chủ, Khám phá, chi tiết sách, Yêu thích, Thư viện của tôi. Giải thích bốn tab User, truy vấn sách đã xuất bản, thao tác yêu thích và thêm vào thư viện theo `user_id`.

`[CHÈN HÌNH 4.6: Bốn tab User]` `[CHÈN HÌNH 4.7: Khám phá và lọc sách]` `[CHÈN HÌNH 4.8: Chi tiết sách và thao tác yêu thích/thêm thư viện]` `[CHÈN HÌNH 4.9: Thư viện cá nhân]`

File tham chiếu: `activity_user_home.xml`, `fragment_discover.xml`, `fragment_favorites.xml`, `activity_book_detail.xml`, `activity_my_library.xml`, các lớp UI tương ứng, `LibraryRepository.java`, `FavoriteDao.java`, `UserLibraryDao.java`.

### 4.4 Đọc EPUB và lưu tiến độ

Màn hình gợi ý: Reader, danh sách chương, điều chỉnh chữ/giao diện, trạng thái tiếp tục đọc. Diễn giải điều kiện được đọc, tải/kiểm tra EPUB, hiển thị nội dung và lưu locator theo User/sách. Tránh khẳng định sách đọc ngoại tuyến nếu chưa có tệp trong cache.

`[CHÈN HÌNH 4.10: Reader hiển thị chương EPUB]` `[CHÈN HÌNH 4.11: Điều chỉnh cỡ chữ/giao diện]` `[CHÈN HÌNH 4.12: Tiếp tục đọc tại vị trí đã lưu]`

File tham chiếu: `activity_reader.xml`, `ReaderActivity.java`, `ReaderContentRepository.java`, `ReaderEligibility.java`, `ReadingProgressDao.java`.

## Chương 5 Kiểm thử và kết luận

### 5.1 Môi trường và phương pháp kiểm thử

Ghi thiết bị/emulator, phiên bản Android, kiểu build, dữ liệu thử và cách chạy test. Tách rõ test tự động với thao tác kiểm thử thủ công trên điện thoại.

### 5.2 Kịch bản và kết quả

Lập bảng gồm: mã ca, thao tác, kết quả mong đợi, kết quả thực tế, đạt/chưa đạt. Ưu tiên kịch bản cùng thiết bị: Admin xuất bản → User thấy sách → User thêm yêu thích/thư viện → đăng xuất/đăng nhập lại vẫn còn → User khác không thấy dữ liệu cá nhân của User đầu. Bổ sung trường hợp bản nháp bị ẩn, sách metadata-only không mở Reader, nhập trùng và lỗi mạng.

`[CHÈN HÌNH 5.1: Ảnh hoặc sơ đồ chuỗi trạng thái bản nháp → xuất bản → hiển thị cho User]`

`[CHÈN HÌNH 5.2: Minh chứng thư viện/yêu thích và tiến độ vẫn còn sau khi mở lại app]`

`[CHÈN HÌNH 5.3: Kết quả test hoặc log build có thời điểm và lệnh chạy rõ ràng]`

Chỉ ghi “Đạt” cho trường hợp đã chạy thật. Nếu một trường hợp chưa thử được, ghi “Chưa kiểm chứng” cùng lý do.

### 5.3 Kết luận giới hạn và hướng phát triển

Đối chiếu kết quả với mục tiêu Chương 1, nêu giới hạn thực tế như dữ liệu chỉ nằm trên một thiết bị và nội dung EPUB phụ thuộc nguồn hợp lệ/kết nối mạng. Hướng phát triển để riêng, không mô tả như chức năng đã có.

## Việc cần làm trong bản Word hiện tại

1. Giữ trang bìa, lời cảm ơn và tóm tắt đã phù hợp; rà lại từng câu với chức năng hiện tại.
2. Thay các tiêu đề chương đang là ghi chú bằng năm chương trên.
3. Xóa hoặc thay nội dung, mục lục hình và phụ lục còn thuộc đề tài E-Learning cũ (học sinh, giáo viên, MySQL, PHP, thi cử, chat, video call).
4. Sau khi chèn nội dung và ảnh thật, cập nhật lại mục lục và danh sách hình/bảng trong Word để số trang và số hình khớp bản cuối.
