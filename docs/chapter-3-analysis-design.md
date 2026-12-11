# CHƯƠNG 3. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG

Chương 2 đã giới thiệu các công nghệ được sử dụng. Chương này chuyển từ câu hỏi “ứng dụng dùng công nghệ gì?” sang “BookNest tổ chức nghiệp vụ và dữ liệu như thế nào?”. Nội dung gồm luồng thao tác của hai vai trò, kiến trúc các lớp, thiết kế cơ sở dữ liệu và các quy tắc bảo vệ dữ liệu. Các ví dụ được đối chiếu với mã nguồn hiện tại; phần giao diện XML và xử lý chi tiết của từng màn hình sẽ trình bày ở Chương 4.

BookNest là một ứng dụng Android cài trên một thiết bị, có một cơ sở dữ liệu SQLite cục bộ `booknest.db`. Admin và User đăng nhập vào cùng bản cài đặt nhưng có quyền khác nhau. Danh mục sách, thể loại là dữ liệu dùng chung; yêu thích, thư viện cá nhân, lịch sử tìm kiếm và tiến độ đọc gắn với từng tài khoản. Gutendex là nguồn dữ liệu bên ngoài cho luồng nhập sách của Admin, không phải danh mục mà User duyệt trực tiếp.

## 3.1. Phân tích luồng nghiệp vụ

### 3.1.1. Đăng nhập và phân vai

Người dùng bắt đầu từ màn hình chào/đăng nhập. Khi nhập email và mật khẩu, `LoginActivity` chuyển yêu cầu cho `AuthRepository`. Repository tra tài khoản trong SQLite, xác thực mật khẩu và trả về bản ghi User tương ứng. Vai trò không do người đăng nhập chọn trên giao diện mà được đọc từ trường `role` của tài khoản đã lưu. Sau khi đăng nhập thành công, `SessionManager` giữ mã tài khoản cho phiên hiện tại; tùy lựa chọn ghi nhớ đăng nhập, mã này có thể được lưu trong SharedPreferences. `Navigation` mở giao diện Admin hoặc User theo vai trò và xóa ngăn xếp màn hình cũ khi chuyển khu vực.

Khi mở lại ứng dụng, `SplashActivity` kiểm tra phiên đã lưu. `AuthorizationGuard` không chỉ nhìn vào mã tài khoản trong SharedPreferences mà tra lại bản ghi trong cơ sở dữ liệu để xác nhận tài khoản còn tồn tại và lấy vai trò hiện tại. Đăng xuất chỉ kết thúc phiên; danh mục, tài khoản và dữ liệu cá nhân trong SQLite vẫn được giữ. Đăng ký công khai tạo tài khoản User, không có chức năng chọn hoặc tạo vai trò Admin từ màn hình đăng ký.

> **Gợi ý hình 3.1 — Luồng đăng nhập và phân vai:** vẽ `LoginActivity → AuthRepository → users → SessionManager → Navigation`, sau đó tách hai nhánh Admin/User. Hình này là *tùy chọn* nếu Chương 1 đã có sơ đồ ca sử dụng và bạn muốn tiết kiệm số hình. Không cần chụp toàn bộ code đăng nhập ở Chương 3.

### 3.1.2. Admin tạo, nhập và xuất bản sách

Admin có thể tạo một bản ghi sách cục bộ trong màn hình biên tập hoặc tìm sách trên Gutendex. Với luồng Gutendex, Admin nhập từ khóa, ứng dụng gọi API để lấy kết quả và mở phần xem trước sách được chọn. Dữ liệu trả về ở dạng JSON được chuyển thành DTO Java; mã sách Gutenberg được dùng để nhận diện bản ghi nguồn, còn tiêu đề, tác giả, ngôn ngữ, mô tả, bìa và các URL định dạng được dùng để điền thông tin tương ứng. Trước khi lưu, repository kiểm tra sách đã có `gutendex_id` này chưa để tránh nhập trùng.

Khi Admin bấm nhập, bản ghi mới được lưu vào bảng `books` với `is_published = 0`, tức **bản nháp**. Nếu nguồn trả về có URL EPUB phù hợp với kiểm tra của ứng dụng, bản nháp có thể mang thông tin đọc sách; nếu không, bản nháp vẫn có thể chỉ chứa metadata. Hai trạng thái “đã xuất bản” và “có thể đọc” là khác nhau: một cuốn sách có thể xuất hiện trong danh mục User nhưng chưa được mở Reader. Admin xem xét bản nháp và quyết định xuất bản hoặc tiếp tục chỉnh sửa. Các thay đổi về sách và thể loại được thực hiện qua `BookRepository` và DAO; việc lưu sách cùng các liên kết thể loại được đặt trong transaction.

Theo mã nguồn hiện tại, màn hình xem trước Gutendex hiển thị tình trạng EPUB và ngăn nhập lại sách đã có; luồng nhập **chưa có một thao tác xác nhận quyền sử dụng tách biệt** ngay tại nút nhập. Nếu chọn được nguồn EPUB phù hợp, mã hiện tại gán trạng thái quyền `APPROVED` khi tạo bản nháp. Vì vậy, trong bản báo cáo hiện tại chỉ nên mô tả bước xem trước/nhập và các kiểm tra thực sự có trong code. Quy trình xác nhận quyền sử dụng chặt hơn là yêu cầu thiết kế cần đối chiếu ở mục giới hạn, không nên trình bày như kết quả đã kiểm thử thành công.

> **Gợi ý hình 3.2 — Luồng Admin nhập và xuất bản:** dùng flowchart có hai nhánh `Tạo thủ công` và `Tìm Gutendex`. Với nhánh Gutendex: `Tìm → Xem trước → Đã nhập? → Lưu bản nháp → Admin biên tập → Xuất bản`. Gắn nhãn rõ “Nhập ≠ xuất bản”; nhánh không có EPUB phù hợp dẫn đến “bản nháp metadata-only”, không vẽ như tự động đọc được. Đặt hình ngay sau mục này.

### 3.1.3. User khám phá, lưu sách và tiếp tục đọc

Sau khi đăng nhập, User thấy giao diện gồm đúng bốn tab: **Trang chủ**, **Khám phá**, **Yêu thích**, **Cài đặt**. Các truy vấn hiển thị danh mục cho User chỉ lấy sách có `is_published = 1`. User có thể tìm kiếm theo từ khóa, lọc theo thể loại, mở chi tiết sách và thao tác trên dữ liệu cá nhân. `Favorites` lưu dấu yêu thích; `user_library` lưu việc thêm sách vào thư viện. Hai thao tác này độc lập: yêu thích không tự thêm vào thư viện và thêm vào thư viện không tự đánh dấu yêu thích.

Tại màn hình chi tiết, nút đọc chỉ được bật khi sách thỏa điều kiện về trạng thái xuất bản, nguồn EPUB và trạng thái quyền đọc, đồng thời User đã thêm sách vào thư viện. Khi mở Reader, repository kiểm tra lại các điều kiện trên bằng dữ liệu của tài khoản đang đăng nhập; không chỉ dựa vào việc nút từng được hiển thị. Reader tải hoặc dùng lại EPUB hợp lệ trong cache riêng của ứng dụng, hiển thị nội dung theo chương và lưu vị trí đọc. Tiến độ được gắn với cặp `(user_id, book_id)`, vì vậy cùng một sách có thể có vị trí đọc khác nhau đối với hai User trên cùng thiết bị.

Nếu sách bị ẩn sau khi User đã thêm vào thư viện, sách không còn xuất hiện trong các truy vấn danh mục đang công bố và không được mở Reader cho đến khi được xuất bản lại. Các tham chiếu cá nhân có thể vẫn còn trong SQLite để khôi phục khi trạng thái sách thay đổi. Tệp EPUB cache có thể bị hệ thống xóa; khi đó metadata và tiến độ vẫn còn, nhưng muốn đọc nội dung có thể cần kết nối mạng để tải lại.

> **Gợi ý hình 3.3 — Luồng User thêm sách và đọc tiếp:** vẽ `Đăng nhập → Khám phá sách đã xuất bản → Xem chi tiết → Thêm vào thư viện → Kiểm tra điều kiện đọc`. Từ nút quyết định, nhánh “Đủ điều kiện” tới `Reader → lưu tiến độ → mở lại/tiếp tục`, nhánh còn lại tới `Thông báo không thể đọc`. Có thể đặt nhánh “Yêu thích” tách khỏi “Thêm vào thư viện” để thể hiện hai dữ liệu độc lập. Đặt hình sau mục này.

### 3.1.4. Các trường hợp ngoại lệ cần xét trong thiết kế

Thiết kế không chỉ mô tả luồng thành công. Khi Gutendex không phản hồi hoặc mạng mất kết nối, ứng dụng cần hiển thị trạng thái lỗi và cho phép thử lại, nhưng không được xóa danh mục đã lưu trong SQLite. Khi nhập trùng `gutendex_id`, hệ thống từ chối tạo thêm bản ghi. Khi sách chỉ có metadata hoặc nguồn EPUB không đáp ứng điều kiện, User vẫn có thể xem thông tin sách đã xuất bản nhưng không thể đọc nội dung trong ứng dụng. Khi User đăng xuất, dữ liệu sách và dữ liệu cá nhân không bị xóa; khi User khác đăng nhập, các truy vấn yêu thích, thư viện và tiến độ phải dùng mã của User mới.

Các trường hợp này sẽ trở thành ca kiểm thử ở Chương 5. Chương 3 chỉ cần xác định điều kiện và kết quả mong đợi, không ghi “Đạt” khi chưa có kết quả chạy thật.

## 3.2. Thiết kế kiến trúc ứng dụng

### 3.2.1. Cấu trúc các lớp theo trách nhiệm

BookNest tách mã theo nhóm trách nhiệm thay vì dồn toàn bộ nghiệp vụ vào Activity. Tầng giao diện nằm trong `ui/auth`, `ui/admin`, `ui/user` và `ui/reader`; nó nhận thao tác, hiển thị trạng thái và điều hướng. Tầng repository gồm `AuthRepository`, `BookRepository`, `GutendexRepository`, `LibraryRepository` và `ReaderContentRepository`; đây là nơi phối hợp dữ liệu và kiểm tra các quy tắc liên quan đến từng chức năng. Các lớp `AuthorizationGuard` và `ReaderEligibility` hỗ trợ kiểm tra phiên, vai trò và điều kiện đọc.

Tầng dữ liệu cục bộ gồm `DatabaseHelper`, các DAO và model. `DatabaseHelper` quản lý việc mở, tạo và nâng cấp `booknest.db`; DAO thực hiện câu lệnh SQL và ánh xạ kết quả thành đối tượng Java. Tầng dữ liệu từ xa gồm `GutendexApi` và các DTO, dùng Retrofit/Gson để nhận dữ liệu Gutendex. `BookNestApplication` khởi tạo các thành phần dùng chung và truyền các phụ thuộc cần thiết cho repository. Với cách tách này, một màn hình không cần biết chi tiết câu SQL hoặc cấu trúc JSON của API.

| Tầng/nhóm | Lớp tiêu biểu trong dự án | Trách nhiệm chính |
|---|---|---|
| Giao diện | `LoginActivity`, `GutendexImportActivity`, `DiscoverFragment`, `BookDetailActivity`, `ReaderActivity` | Nhận sự kiện, hiển thị dữ liệu và trạng thái màn hình. |
| Nghiệp vụ và điều phối | `AuthRepository`, `BookRepository`, `GutendexRepository`, `LibraryRepository`, `AuthorizationGuard`, `ReaderEligibility` | Kiểm tra vai trò/điều kiện, kết hợp các nguồn dữ liệu, trả kết quả. |
| Dữ liệu cục bộ | `DatabaseHelper`, `BookDao`, `FavoriteDao`, `UserLibraryDao`, `ReadingProgressDao` | Mở SQLite, thực hiện truy vấn và cập nhật bản ghi. |
| Dữ liệu bên ngoài/nội dung | `GutendexApi`, DTO, `ReaderContentRepository` | Nhận JSON từ Gutendex; tải, kiểm tra và đọc tệp EPUB. |
| Điều phối luồng | `AppExecutors` | Chạy I/O ngoài luồng giao diện và chuyển kết quả về luồng chính. |

> **Gợi ý hình 3.4 — Sơ đồ kiến trúc lớp:** vẽ ba hoặc bốn tầng, ghi **tên lớp thực tế** như bảng trên. Hai nhánh dữ liệu nên tách rõ: `Repository → DAO → DatabaseHelper → booknest.db` và `GutendexRepository → GutendexApi → Gutendex`. `ReaderContentRepository → cache EPUB` là nhánh riêng, không nối cache thành cơ sở dữ liệu. Đặt hình sau mục 3.2.1; không cần chụp cây thư mục IDE.

### 3.2.2. Đường đi của dữ liệu và xử lý bất đồng bộ

Một thao tác điển hình bắt đầu ở Activity hoặc Fragment. Màn hình gọi phương thức repository và truyền callback nhận kết quả. Repository xác thực phiên và vai trò khi cần, sau đó chạy truy vấn SQLite trên `diskIo` hoặc tác vụ mạng trên `networkIo` của `AppExecutors`. Khi tác vụ hoàn tất, kết quả được chuyển về `mainThread` để màn hình cập nhật View. Điều này giúp tránh truy vấn cơ sở dữ liệu hay tải mạng trên luồng giao diện, đồng thời cho phép màn hình hiển thị trạng thái đang tải, rỗng hoặc lỗi.

Ví dụ, `DiscoverFragment` gọi `LibraryRepository.discover()`. Repository kiểm tra vai trò User, dùng `BookDao` lấy sách đã xuất bản, `FavoriteDao` lấy các mã sách đã yêu thích theo User hiện tại và trả về dữ liệu để Adapter hiển thị. Với nhập Gutendex, `GutendexImportActivity` gọi `GutendexRepository`, lớp này dùng `GutendexApi` lấy JSON, chuyển thành DTO và chỉ ghi SQLite khi Admin thực hiện lệnh nhập. Hai ví dụ cho thấy tầng giao diện có cùng cách nhận callback nhưng nguồn dữ liệu và điều kiện xử lý khác nhau.

### 3.2.3. Ranh giới giữa dữ liệu cục bộ và dữ liệu bên ngoài

Danh mục sách được User duyệt là bản ghi cục bộ trong `booknest.db`. Gutendex không thay thế danh mục đó: kết quả API chỉ được đưa vào ứng dụng qua thao tác quản trị. Sau khi nhập, metadata tồn tại trong SQLite nên vẫn có thể được hiển thị khi không có mạng, miễn là sách đã được xuất bản. Riêng nội dung EPUB có thể phải tải theo yêu cầu và được giữ trong cache, không phải lúc nào cũng sẵn sàng ngoại tuyến.

Ranh giới này quan trọng khi trình bày kiến trúc: không vẽ mũi tên User → Gutendex như một chức năng khám phá trực tiếp. Cũng không vẽ toàn bộ sách/tiến độ vào SharedPreferences hoặc cache. SQLite là nguồn dữ liệu bền vững của catalog và trạng thái cá nhân; SharedPreferences giữ phiên và tùy chọn; cache chỉ giúp tái sử dụng nội dung tạm thời.

## 3.3. Thiết kế cơ sở dữ liệu

### 3.3.1. Nguyên tắc tổ chức dữ liệu

`DatabaseHelper` quản lý cơ sở dữ liệu `booknest.db`, hiện ở phiên bản schema **6**. Thiết kế tách dữ liệu chung (`books`, `categories`) khỏi dữ liệu theo người dùng (`favorites`, `user_library`, `reading_progress`, `search_history`). Một ứng dụng và một cơ sở dữ liệu không có nghĩa mọi User nhìn thấy cùng dữ liệu cá nhân; các bảng cá nhân dùng khóa `user_id` để xác định chủ sở hữu.

Bảng sau chỉ trình bày vai trò và các khóa chính của từng bảng. Danh sách toàn bộ cột cùng câu lệnh tạo bảng nằm trong `DatabaseHelper.java`; không cần chép nguyên các lệnh SQL dài vào phần thân báo cáo.

| Bảng | Khóa/quan hệ đáng chú ý | Dữ liệu lưu trữ |
|---|---|---|
| `users` | Khóa chính `id`; `email` duy nhất; `role` là `ADMIN` hoặc `USER` | Tài khoản, thông tin định danh, thông tin xác thực đã băm và vai trò. |
| `books` | Khóa chính `id`; `gutendex_id` duy nhất khi có; chỉ mục duy nhất cho `open_library_work_id` | Metadata sách, nguồn nhập, trạng thái xuất bản, định dạng/URL đọc và trạng thái quyền. |
| `categories` | Khóa chính `id`; tên thể loại duy nhất | Danh mục thể loại dùng chung. |
| `book_categories` | Khóa chính ghép `(book_id, category_id)` | Quan hệ nhiều–nhiều giữa sách và thể loại. |
| `favorites` | Khóa chính ghép `(user_id, book_id)` | Sách yêu thích của từng User. |
| `user_library` | Khóa chính ghép `(user_id, book_id)` | Sách User đã thêm và trạng thái `WANT_TO_READ`, `READING` hoặc `FINISHED`. |
| `reading_progress` | Khóa chính ghép `(user_id, book_id)`; khóa ngoại ghép tới `user_library` | Vị trí và tỷ lệ đọc của một User đối với một sách trong thư viện. |
| `search_history` | Khóa chính ghép `(user_id, keyword)` | Từ khóa tìm kiếm của từng User và thời điểm tìm gần nhất. |

`books` còn có các trường `is_published`, `is_readable`, `rights_status`, `read_format`, `read_url` và `read_mime_type`. Trong đó, `is_published` quyết định sách có xuất hiện trong catalog User; `is_readable` và các trường nguồn đọc phục vụ kiểm tra Reader. Hai cờ không đồng nhất: sách đã xuất bản có thể chưa có nội dung đọc hợp lệ. `has_ebook` và `has_physical` mô tả loại ấn bản đã được ghi nhận, không tự động cấp quyền mở Reader.

> **Gợi ý hình 3.5 — ERD của `booknest.db`:** đây là hình **nên có**. Vẽ đủ tám bảng trong bảng trên, ghi PK/FK và các đường quan hệ. Có thể giản lược các cột mô tả dài, nhưng phải thể hiện `books`–`categories` qua `book_categories`, cũng như khóa ghép `(user_id, book_id)` của các bảng cá nhân. Đặt hình ngay sau mục 3.3.1. Nên tự vẽ từ `DatabaseHelper.java`, không chụp giao diện DB rồi gọi đó là ERD.

### 3.3.2. Các quan hệ và lực lượng kết hợp

Một sách có thể thuộc nhiều thể loại và một thể loại có thể gắn với nhiều sách. Bảng `book_categories` giải quyết quan hệ nhiều–nhiều đó; khóa ghép ngăn cùng một cặp sách–thể loại được thêm hai lần. Một User có thể yêu thích nhiều sách, còn một sách có thể được nhiều User yêu thích; bảng `favorites` lưu từng cặp duy nhất. Tương tự, `user_library` thể hiện việc một User thêm một sách vào thư viện của mình, không phải thao tác chuyển quyền sở hữu hoặc xóa sách khỏi danh mục chung.

`reading_progress` gắn với cặp User–sách đã tồn tại trong `user_library`. Như vậy, mỗi mục thư viện có tối đa một bản ghi tiến độ hiện tại. Khi một User bỏ sách khỏi thư viện, ràng buộc khóa ngoại có thể xóa tiến độ tương ứng nhưng không xóa bản ghi `books` và không tự xóa dấu yêu thích. Các quan hệ này giải thích vì sao không thể chỉ lưu một cột “đã đọc” hoặc “đã yêu thích” trực tiếp trong bảng `books`: mỗi User có trạng thái khác nhau đối với cùng một sách.

### 3.3.3. Truy vấn, ràng buộc và chỉ mục

Các DAO dùng tham số truy vấn thay cho việc ghép trực tiếp dữ liệu người dùng vào câu SQL. Khi User khám phá sách, `BookDao` lọc `is_published = 1`; khi lấy yêu thích hoặc thư viện, `FavoriteDao` và `UserLibraryDao` còn lọc `user_id = ?`. `DatabaseHelper.onConfigure()` bật ràng buộc khóa ngoại để các quan hệ giữa bảng được kiểm tra ở tầng SQLite. Các câu truy vấn trả về `Cursor` phải đóng sau khi đọc xong.

Schema có các chỉ mục cho sách đã xuất bản, tiêu đề/tác giả, liên kết thể loại, khóa sách trong bảng cá nhân và thời gian lịch sử tìm kiếm. Chỉ mục giúp các truy vấn lặp lại như tìm sách đã xuất bản hoặc lấy danh sách của một User hiệu quả hơn. Ràng buộc `UNIQUE` trên mã nguồn Gutendex và Open Library giúp giảm trùng lặp theo mã định danh nguồn. Với sách tạo thủ công, `BookRepository` còn kiểm tra trùng theo tiêu đề/tác giả trước khi lưu; đây là kiểm tra nghiệp vụ bổ sung, không thay thế các ràng buộc của cơ sở dữ liệu.

### 3.3.4. Nâng cấp schema và bảo toàn dữ liệu

`DatabaseHelper.onUpgrade()` áp dụng các bước nâng cấp theo phiên bản: bổ sung cột nguồn Open Library, cờ loại ấn bản, MIME type đọc, bảng lịch sử tìm kiếm và ảnh đại diện người dùng. Các bước này dùng `ALTER TABLE` hoặc tạo bảng/chỉ mục mới, không có thao tác xóa toàn bộ bảng để dựng lại cơ sở dữ liệu. Cách thiết kế đó nhằm giữ sách, tài khoản và dữ liệu cá nhân khi ứng dụng được nâng cấp. Nếu không có đường nâng cấp phù hợp, helper báo lỗi thay vì âm thầm reset dữ liệu.

Giới hạn cần phân biệt: việc nâng cấp schema không đồng nghĩa bảo đảm dữ liệu còn sau khi người dùng **gỡ cài đặt ứng dụng** hoặc chọn **xóa dữ liệu ứng dụng** trên thiết bị. Đây là dữ liệu cục bộ của một bản cài đặt, không có cơ chế đồng bộ lên máy chủ. Phần kiểm thử bảo toàn dữ liệu sau đăng xuất, khởi động lại ứng dụng và nâng cấp sẽ được trình bày ở Chương 5 bằng kết quả thực tế.

## 3.4. Phân quyền, điều kiện đọc và tính toàn vẹn

### 3.4.1. Phân quyền theo vai trò

BookNest có hai vai trò `ADMIN` và `USER`. Giao diện Admin và User được tách khi điều hướng, nhưng **ẩn nút trên giao diện chưa đủ để bảo vệ dữ liệu**. `BookRepository` và `GutendexRepository` yêu cầu vai trò Admin trước các thao tác quản trị; `LibraryRepository` yêu cầu vai trò User trước các thao tác cá nhân. `AuthorizationGuard` lấy mã phiên hiện tại, tra lại tài khoản trong SQLite và so sánh vai trò với vai trò được yêu cầu. Nhờ đó, quy tắc được kiểm tra ở tầng nghiệp vụ thay vì chỉ dựa trên cách bố trí màn hình.

| Hành động | Admin | User | Điểm kiểm soát chính |
|---|---:|---:|---|
| Tạo, sửa, ẩn/xuất bản sách; quản lý thể loại | Có | Không | `BookRepository` và `AuthorizationGuard`. |
| Xem trước/nhập từ Gutendex | Có | Không | `GutendexRepository` và `AuthorizationGuard`. |
| Xem catalog đã xuất bản | Không phải luồng User | Có | `LibraryRepository` và truy vấn `BookDao` lọc `is_published = 1`. |
| Thêm yêu thích, thêm thư viện, lưu tiến độ | Không phải luồng Admin | Có, trên dữ liệu của mình | `LibraryRepository` và DAO dùng `user.id`. |

### 3.4.2. Cách ly dữ liệu cá nhân

Mỗi lần User thao tác với yêu thích, thư viện hoặc tiến độ, repository lấy `user.id` từ phiên đã được xác thực. Giao diện không được tự truyền một mã User tùy ý để đọc hoặc ghi dữ liệu của người khác. DAO tiếp tục ràng buộc `user_id` trong điều kiện truy vấn; khóa ghép `(user_id, book_id)` bảo đảm một User không có hai bản ghi yêu thích hoặc hai mục thư viện giống nhau cho cùng sách. Khi đăng xuất và tài khoản khác đăng nhập trên cùng thiết bị, dữ liệu catalog vẫn dùng chung nhưng trạng thái cá nhân hiển thị theo User mới.

### 3.4.3. Điều kiện mở Reader

Không phải mọi sách có nhãn Ebook đều đọc được. `ReaderEligibility` kiểm tra sách đã xuất bản, bật trạng thái đọc, quyền ở trạng thái `APPROVED`, định dạng là EPUB, MIME type tương ứng và URL HTTPS đáp ứng quy tắc an toàn. `LibraryRepository.getReaderSession()` còn yêu cầu sách nằm trong thư viện của User hiện tại. Sau khi Reader mở, `LibraryRepository.saveReadingProgress()` lại kiểm tra tư cách thành viên và điều kiện đọc trước khi ghi tiến độ. Việc kiểm tra lặp ở tầng nghiệp vụ giúp tránh trường hợp màn hình cũ vẫn còn nút đọc sau khi trạng thái sách đã thay đổi.

Nguồn EPUB tải về nằm trong cache riêng. `ReaderContentRepository` kiểm tra tệp và URL trước khi đưa nội dung cho `ReaderActivity` hiển thị. Tiến độ đọc nằm trong `reading_progress`, không nằm trong file EPUB cache. Vì vậy, xóa cache có thể buộc tải lại sách nhưng không phải thao tác xóa tiến độ của User.

> **Gợi ý hình 3.6 — Cây quyết định quyền đọc (tùy chọn):** `Sách đã xuất bản? → thuộc thư viện User? → quyền APPROVED? → EPUB/MIME/URL hợp lệ? → mở Reader`. Mỗi nhánh “Không” dẫn tới thông báo không đọc được. Chỉ thêm hình nếu phần văn bản về điều kiện đọc khó theo dõi; nếu báo cáo đã nhiều hình, một bảng điều kiện ở mục này là đủ.

### 3.4.4. Giao dịch và xử lý trùng lặp

Thao tác ghi nhiều bước cần giữ tính nguyên vẹn. `BookDao.saveWithCategories()` đặt việc lưu sách và cập nhật liên kết thể loại trong cùng một transaction: nếu một bước thất bại, các bước trước trong giao dịch không được xác nhận. `ReadingProgressDao` cũng dùng transaction khi vừa cập nhật vị trí đọc vừa chuyển trạng thái mục thư viện sang `READING` hoặc `FINISHED`. Các khóa ngoại và ràng buộc `UNIQUE` bổ sung lớp kiểm tra trực tiếp tại SQLite.

Luồng nhập Gutendex kiểm tra `gutendex_id` trước khi ghi và bắt lỗi ràng buộc nếu có hai yêu cầu gần nhau cùng nhập một sách. Với sách thủ công, repository kiểm tra trùng theo tiêu đề/tác giả. Các điều kiện này hướng tới việc không tạo thêm bản ghi không mong muốn khi người dùng thao tác lặp lại. Phần Chương 5 cần kiểm thử thực tế trường hợp nhập lại cùng sách và ghi nhận thông báo ứng dụng hiển thị.

### 3.4.5. Ma trận quy tắc và ca kiểm thử đề xuất

| Quy tắc thiết kế | Lớp hoặc bảng thực hiện | Kiểm chứng nên đưa vào Chương 5 |
|---|---|---|
| Đăng xuất chỉ xóa phiên | `SessionManager`; `booknest.db` không bị xóa | Đăng nhập lại và kiểm tra catalog, yêu thích, thư viện vẫn còn. |
| User không sửa danh mục | `AuthorizationGuard`, `BookRepository`, `GutendexRepository` | Gọi thao tác quản trị bằng phiên User và kiểm tra bị từ chối. |
| Bản nháp không hiển thị cho User | `books.is_published`, các truy vấn trong `BookDao` | Admin nhập bản nháp; User không thấy; xuất bản rồi User mới thấy. |
| Dữ liệu cá nhân không lẫn tài khoản | `favorites`, `user_library`, `reading_progress`, `search_history` có `user_id` | Đăng nhập hai User trên cùng thiết bị và đối chiếu dữ liệu. |
| Chỉ sách đủ điều kiện mới mở Reader | `ReaderEligibility`, `LibraryRepository` | Thử sách metadata-only, sách chưa thêm thư viện và sách hợp lệ. |
| Ghi nhiều bước không để dữ liệu dở dang | Transaction trong DAO | Thử trường hợp lỗi ràng buộc khi lưu sách/thể loại hoặc tiến độ. |
| Nhập trùng nguồn không tạo bản ghi mới | `gutendex_id` duy nhất, `GutendexRepository` | Nhập lại cùng mã sách và so sánh số bản ghi. |

Không nên đưa chữ “Đạt” vào bảng thiết kế này. Chỉ khi thực hiện và ghi nhận kết quả kiểm thử ở Chương 5 mới có thể kết luận đạt hay chưa đạt.

## 3.5. Tiểu kết chương

Thiết kế của BookNest xoay quanh một danh mục cục bộ dùng chung nhưng dữ liệu cá nhân được phân tách theo tài khoản. Luồng Admin đưa sách vào danh mục dưới dạng bản nháp rồi quyết định xuất bản; luồng User chỉ khai thác các sách đã xuất bản, quản lý yêu thích/thư viện và đọc những sách đáp ứng điều kiện. Kiến trúc giao diện → repository/quy tắc → DAO hoặc API giúp tách trách nhiệm, còn các khóa ngoại, khóa duy nhất và transaction hỗ trợ tính toàn vẹn của SQLite. Chương 4 sẽ chọn những màn hình đại diện để trình bày cách giao diện XML và mã Java hiện thực hóa các thiết kế trên.

## Ghi chú biên tập trước khi chuyển vào Word

- Đánh số hình trong file này là **gợi ý**. Nếu bỏ Hình 3.1 hoặc 3.6, hãy đánh lại hình liên tục trong Word. Hình nên có nhất là luồng Admin, luồng User, kiến trúc lớp và ERD; những hình khác chỉ thêm khi giúp người đọc hiểu hơn.
- Nguồn của sơ đồ tự vẽ: “Nhóm thực hiện”. Không chụp cây thư mục IDE thay cho sơ đồ kiến trúc, và không chụp bảng dữ liệu thô thay cho ERD.
- Mã nguồn hiện tại cho phép nhập Gutendex thành bản nháp metadata-only nếu không chọn được nguồn EPUB. Nếu có nguồn EPUB phù hợp, luồng nhập tự gán `rights_status = APPROVED` mà chưa có bước xác nhận quyền sử dụng riêng; đừng ghi rằng bước xác nhận này đã hoàn thiện hoặc đã kiểm thử. Nếu nhóm sửa luồng này trước khi nộp, cập nhật lại mục 3.1.2 và các ca kiểm thử tương ứng.
- `DatabaseHelper.java` hiện khai báo `DATABASE_VERSION = 6`. Nếu schema thay đổi trước ngày nộp, cần sửa phiên bản, bảng và ERD trong chương này cho khớp bản cuối.
- Đối chiếu mọi câu mô tả với bản APK và kết quả kiểm thử cuối cùng. Các bảng trong Chương 3 là **thiết kế và điểm kiểm soát**, không phải bằng chứng đã chạy test.

## Mã nguồn dùng để đối chiếu chương này

- `app/src/main/java/com/example/librarymanagement/BookNestApplication.java`
- `app/src/main/java/com/example/librarymanagement/ui/Navigation.java`
- `app/src/main/java/com/example/librarymanagement/domain/AuthorizationGuard.java`
- `app/src/main/java/com/example/librarymanagement/domain/ReaderEligibility.java`
- `app/src/main/java/com/example/librarymanagement/data/repository/{AuthRepository,BookRepository,GutendexRepository,LibraryRepository,ReaderContentRepository}.java`
- `app/src/main/java/com/example/librarymanagement/data/local/DatabaseHelper.java`
- `app/src/main/java/com/example/librarymanagement/data/local/dao/`
- `app/src/main/java/com/example/librarymanagement/util/AppExecutors.java`
