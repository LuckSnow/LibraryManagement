# CHƯƠNG 2. CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ SỬ DỤNG

Chương này trình bày các khái niệm Android cần thiết để hiểu cách BookNest được xây dựng. Nội dung tập trung vào vai trò của từng thành phần, cách thành phần đó xuất hiện trong mã nguồn hiện tại và lý do lựa chọn. Phần phân tích quy trình nghiệp vụ, thiết kế cơ sở dữ liệu chi tiết và các đoạn mã xử lý từng màn hình sẽ được trình bày ở Chương 3 và Chương 4.

BookNest là ứng dụng Android viết bằng Java, sử dụng giao diện XML Views. Ứng dụng có hai vai trò Admin và User trên cùng một bản cài đặt, lưu danh mục và dữ liệu cá nhân trong cơ sở dữ liệu SQLite cục bộ. Dữ liệu từ Gutendex chỉ được dùng làm nguồn để Admin xem xét và nhập sách; người dùng thông thường khám phá danh mục đã lưu trong ứng dụng. Các thuật ngữ kỹ thuật như `Activity`, `Fragment` và `SQLiteOpenHelper` được giữ nguyên để thống nhất với tài liệu Android và tên lớp trong dự án.

## 2.1. Tổng quan về nền tảng Android

Android là nền tảng dành cho thiết bị di động, cung cấp hệ điều hành, bộ thư viện và môi trường chạy ứng dụng. Một ứng dụng Android không nhất thiết bắt đầu từ một hàm `main()` như chương trình Java thông thường. Hệ thống có thể tạo và điều khiển các thành phần ứng dụng theo thao tác của người dùng, trạng thái thiết bị và vòng đời của tiến trình. Bốn loại thành phần ứng dụng cơ bản là `Activity`, `Service`, `BroadcastReceiver` và `ContentProvider`; `Fragment` là thành phần giao diện được quản lý bên trong Activity, không phải một trong bốn thành phần ứng dụng độc lập đó [1].

Trong BookNest, phần giao diện được xây dựng bằng Activity, Fragment, các View và tệp XML trong `app/src/main/res/layout`. `AndroidManifest.xml` khai báo Activity khởi chạy cùng các quyền `INTERNET` và `ACCESS_NETWORK_STATE`. Các thư viện bổ trợ được sử dụng theo nhu cầu cụ thể: Material Components cho thành phần giao diện, RecyclerView cho danh sách, ViewBinding để liên kết XML với Java, SQLite cho dữ liệu cục bộ, Retrofit/Gson cho dữ liệu JSON từ Gutendex và thư viện đọc EPUB cho nội dung sách. Cách lựa chọn này phù hợp với phạm vi ứng dụng chạy trên một thiết bị, không có máy chủ đồng bộ riêng.

## 2.2. Các thành phần cơ bản của ứng dụng Android

### 2.2.1. Activity

`Activity` đại diện cho một màn hình hoặc một luồng tương tác của người dùng. Activity nhận các sự kiện như mở màn hình, nhấn nút, quay lại hoặc chuyển sang màn hình khác; đồng thời quản lý giao diện theo vòng đời do Android điều khiển [1], [2]. Trong BookNest, các Activity được viết bằng Java và phần lớn kế thừa `AppCompatActivity` trực tiếp hoặc thông qua lớp cơ sở có kiểm tra vai trò. Ví dụ, `LoginActivity` hiển thị và xử lý thao tác đăng nhập; `BookDetailActivity` hiển thị chi tiết sách; `ReaderActivity` quản lý màn hình đọc.

Giao diện của một Activity thường được mô tả trong một tệp XML, sau đó được nạp khi Activity được tạo. Tuy nhiên, không nên hiểu rằng mỗi Activity bắt buộc tương ứng đúng một tệp XML: một Activity có thể chứa các Fragment, hộp thoại hoặc các bố cục con. `UserHomeActivity` là ví dụ điển hình vì Activity này giữ phần điều hướng chung, còn nội dung của từng tab nằm trong Fragment. Activity chủ yếu điều phối giao diện và chuyển thao tác tới repository; các truy vấn SQLite và lời gọi mạng không được thực hiện trực tiếp trên luồng giao diện.

### 2.2.2. Fragment

`Fragment` là thành phần giao diện hoạt động trong phạm vi một Activity. Fragment có vòng đời riêng và vòng đời của phần View riêng; `FragmentManager` chịu trách nhiệm gắn, thay thế và quản lý trạng thái của Fragment [3]. Nhờ đó, ứng dụng có thể thay đổi một vùng nội dung mà vẫn giữ nguyên khung màn hình. Khi View của Fragment bị hủy, các tham chiếu tới View cần được giải phóng để tránh giữ lại giao diện cũ không còn hợp lệ.

BookNest sử dụng bốn Fragment trong `UserHomeActivity`: `UserHomeFragment`, `DiscoverFragment`, `FavoritesFragment` và `UserSettingsFragment`. Chúng tương ứng với bốn tab **Trang chủ**, **Khám phá**, **Yêu thích** và **Cài đặt**. Khi chọn một tab, Activity gọi `FragmentManager`, bắt đầu `FragmentTransaction`, dùng `replace()` để thay Fragment trong vùng `user_content`, sau đó gọi `commit()` [4]. Chẳng hạn, `DiscoverFragment` tạo giao diện từ `fragment_discover.xml`, hiển thị sách và thể loại bằng RecyclerView, gọi repository để lấy dữ liệu, rồi cập nhật trạng thái tải, rỗng hoặc lỗi. Fragment này đặt tham chiếu ViewBinding về `null` trong `onDestroyView()` vì vòng đời View có thể kết thúc trước vòng đời của chính Fragment.

### 2.2.3. Service

`Service` là thành phần Android dùng cho công việc có thể tiếp tục khi người dùng không còn tương tác trực tiếp với màn hình; nó không cung cấp giao diện người dùng. Cần phân biệt **Service** với **luồng chạy nền**: một Service không tự tạo luồng riêng và mặc định vẫn chạy trong tiến trình, trên luồng chính của ứng dụng. Công việc nặng trong Service vẫn phải được chuyển khỏi luồng chính [5].

Phiên bản BookNest hiện tại **không khai báo Service riêng**. Các thao tác truy vấn SQLite, gọi Gutendex và xử lý nội dung sách được điều phối bằng `ExecutorService` trong `AppExecutors`, phù hợp với những tác vụ phát sinh khi người dùng đang sử dụng ứng dụng. Vì vậy, báo cáo không nên viết rằng BookNest tải sách bằng một Service chạy nền liên tục.

### 2.2.4. ContentProvider

`ContentProvider` cung cấp giao diện chuẩn để quản lý hoặc chia sẻ dữ liệu giữa các ứng dụng thông qua `ContentResolver` và URI nội dung. Nó hữu ích khi một ứng dụng cần cho ứng dụng khác truy cập dữ liệu có kiểm soát [6]. Tuy nhiên, việc sử dụng SQLite **không đồng nghĩa** với việc ứng dụng phải có ContentProvider.

BookNest không khai báo ContentProvider để công khai danh mục hay dữ liệu người dùng. Các màn hình của cùng ứng dụng truy cập cơ sở dữ liệu thông qua repository và DAO. Dữ liệu sách yêu thích, thư viện cá nhân và tiến độ đọc được giữ trong phạm vi ứng dụng, thay vì được cung cấp như một nguồn dữ liệu chung cho ứng dụng bên ngoài.

### 2.2.5. BroadcastReceiver

`BroadcastReceiver` nhận các thông điệp dạng broadcast từ hệ thống hoặc ứng dụng khác. Receiver thích hợp để phản ứng với một sự kiện, nhưng không nên dùng `onReceive()` để thực hiện tác vụ kéo dài hoặc coi broadcast là cơ chế giữ ứng dụng chạy nền [7].

Trong BookNest, mã nguồn chính của bản phát hành **không dùng BroadcastReceiver cho nghiệp vụ đọc hay quản lý sách**. Dự án có `DemoCatalogSeedReceiver` trong `app/src/debug`, phục vụ lệnh phát triển để nạp danh mục demo vào bản Debug đang cài trên thiết bị. Thành phần này được khai báo trong manifest của biến thể Debug, không phải chức năng dành cho người dùng cuối và không có trong manifest chính của bản Release. Khi viết báo cáo, chỉ nên nhắc đến nó như một công cụ hỗ trợ thử nghiệm, không đưa vào sơ đồ chức năng chính của sản phẩm.

## 2.3. Intent và Context

### 2.3.1. Intent

`Intent` là đối tượng mô tả yêu cầu thực hiện một hành động, phổ biến nhất trong BookNest là mở một Activity khác. Intent có thể chỉ rõ lớp đích (explicit Intent) và mang theo dữ liệu bổ sung qua `extras` [8]. Chẳng hạn, khi User chọn một cuốn sách, `UserHomeActivity` tạo Intent để mở `BookDetailActivity` và truyền `book_id`. Màn hình chi tiết đọc mã sách đó để lấy đúng bản ghi từ repository. Khi User nhấn **Đọc sách**, một Intent khác mở `ReaderActivity` với cùng mã sách.

Trong luồng này, Intent chỉ chuyển **định danh** sách, không chứa toàn bộ đối tượng sách hay dữ liệu EPUB. Màn hình đích đọc lại dữ liệu từ tầng dữ liệu và kiểm tra điều kiện truy cập. Cách làm đó giúp giảm phụ thuộc giữa các màn hình và tránh coi dữ liệu truyền qua Intent là nguồn tin cậy duy nhất. `SplashActivity` được khai báo với cặp `MAIN`/`LAUNCHER` trong manifest để Android biết màn hình nào được mở khi người dùng chạm biểu tượng ứng dụng.

### 2.3.2. Context

`Context` cung cấp quyền truy cập tới tài nguyên và các dịch vụ của môi trường ứng dụng, ví dụ lấy chuỗi trong `strings.xml`, mở SharedPreferences, lấy thư mục cache hoặc tạo đối tượng truy cập cơ sở dữ liệu. Activity là một loại Context gắn với màn hình; `Application` cung cấp Context gắn với vòng đời ứng dụng [9].

BookNest dùng `BookNestApplication` để khởi tạo các repository, `DatabaseHelper`, bộ thực thi tác vụ và cấu hình Retrofit dùng chung. Các đối tượng tồn tại lâu như `SessionManager`, `AppPreferences` và `DatabaseHelper` lấy application context để tránh giữ tham chiếu tới một Activity đã bị hủy. Ngược lại, những thao tác cần giao diện cụ thể như hiển thị hộp thoại hoặc điều hướng màn hình được thực hiện trong Activity/Fragment. Phân biệt hai phạm vi Context này giúp hạn chế rò rỉ bộ nhớ và làm rõ trách nhiệm của từng lớp.

## 2.4. Vòng đời của Activity

Android có thể tạo, tạm dừng, tiếp tục hoặc hủy một Activity khi người dùng di chuyển giữa các màn hình, xoay thiết bị hoặc khi hệ thống cần thu hồi tài nguyên. Sáu callback cơ bản là `onCreate()`, `onStart()`, `onResume()`, `onPause()`, `onStop()` và `onDestroy()` [2]. Không phải Activity nào cũng cần ghi đè cả sáu phương thức; chỉ những callback phục vụ nhu cầu cụ thể mới cần được triển khai.

| Callback | Ý nghĩa chính | Liên hệ với BookNest |
|---|---|---|
| `onCreate()` | Khởi tạo Activity và dựng giao diện khi được tạo. | `LoginActivity` nạp ViewBinding, gắn các sự kiện cho nút đăng nhập và đăng ký. |
| `onStart()` | Activity trở nên nhìn thấy được. | Có thể được Android gọi khi màn hình xuất hiện lại; BookNest không cần ghi đè ở mọi màn hình. |
| `onResume()` | Activity ở tiền cảnh và sẵn sàng nhận tương tác. | `BookDetailActivity` tải lại thông tin khi quay về từ màn hình khác để phản ánh trạng thái mới. |
| `onPause()` | Activity mất quyền tương tác ở tiền cảnh. | Không nên đặt công việc ghi dữ liệu lớn hoặc gọi mạng đồng bộ tại đây. |
| `onStop()` | Activity không còn hiển thị. | `ReaderActivity` xử lý lưu vị trí đọc khi rời màn hình. |
| `onDestroy()` | Activity đang được hủy. | `ReaderActivity` giải phóng `WebView` và các tài nguyên liên quan. |

Một điểm quan trọng là `onDestroy()` không phải nơi duy nhất để bảo đảm dữ liệu bền vững: hệ thống có thể kết thúc tiến trình mà không cho ứng dụng cơ hội chạy đầy đủ mọi callback. Vì vậy, tiến độ đọc cần được lưu trong quá trình sử dụng hoặc khi rời màn hình, thay vì chỉ chờ đến lúc Activity bị hủy. Với trạng thái giao diện tạm thời, `UserHomeActivity` ghi tab đang chọn vào `onSaveInstanceState()` để khôi phục khi Activity được tạo lại; thao tác này khác với lưu dữ liệu sách lâu dài trong SQLite. Phần mô tả cách lưu tiến độ cụ thể sẽ được phân tích tại Chương 4.

## 2.5. Layout và các widget cơ bản

### 2.5.1. Các loại Layout

Trong hệ giao diện Android Views, một màn hình được tổ chức thành cây `View` và `ViewGroup`. `View` là thành phần hiển thị hoặc nhận thao tác; `ViewGroup` sắp xếp các View con theo quy tắc bố cục. Tệp XML trong `res/layout` mô tả cây giao diện, trong khi Java xử lý sự kiện và dữ liệu động [10].

BookNest dùng `ConstraintLayout` cho nhiều màn hình để ràng buộc vị trí của các thành phần tương đối với nhau, đặc biệt ở màn hình khám phá và đọc sách. `LinearLayout` được dùng cho các nhóm nội dung theo một chiều như thanh công cụ hoặc nhóm nút. `ScrollView`/vùng cuộn giúp form và nội dung dài vẫn sử dụng được trên màn hình nhỏ. Các layout không tự quyết định nghiệp vụ; chúng chỉ xác định cách nội dung được trình bày. Trong báo cáo, không cần liệt kê mọi thuộc tính XML, mà nên chỉ ra vì sao bố cục được chọn phù hợp với màn hình cụ thể.

### 2.5.2. Các widget cơ bản

BookNest sử dụng `TextView` để hiển thị tiêu đề, tác giả và thông báo; `TextInputEditText` cho các trường nhập liệu; `MaterialButton` cho hành động; `ImageView` cho bìa sách và biểu tượng; `RecyclerView` cho danh sách sách hoặc thể loại. `BottomNavigationView` tổ chức đúng bốn tab của User. Màn hình đọc dùng `WebView` để hiển thị nội dung XHTML lấy từ tệp EPUB; WebView ở đây là một thành phần hiển thị của Reader, không biến BookNest thành trình duyệt web thông thường.

`RecyclerView` phù hợp với danh sách có nhiều mục vì nó sử dụng Adapter và ViewHolder để tái sử dụng View khi cuộn. Ví dụ, `DiscoverFragment` có một danh sách thể loại và một lưới sách; dữ liệu được cung cấp bởi các Adapter tương ứng. Material Components bổ sung các thành phần giao diện nhất quán như nút, ô nhập, thẻ và chỉ báo đang tải. Chuỗi hiển thị cho người dùng được đặt trong `res/values/strings.xml` để dễ quản lý và bảo đảm giao diện tiếng Việt.

### 2.5.3. ViewBinding

ViewBinding sinh ra một lớp liên kết cho mỗi tệp layout XML được sử dụng, cung cấp tham chiếu có kiểu rõ ràng tới các View mang `id` [11]. Dự án bật `viewBinding = true` trong cấu hình Gradle. Nhờ đó, `LoginActivity` có thể dùng `ActivityLoginBinding`, còn `DiscoverFragment` dùng `FragmentDiscoverBinding` để truy cập các thành phần trên giao diện. ViewBinding giảm việc tìm View thủ công bằng `findViewById()` và giúp phát hiện một số sai lệch kiểu dữ liệu ngay khi biên dịch. Tuy nhiên, ViewBinding chỉ giải quyết việc liên kết View; nó không thay thế repository, DAO hoặc quy tắc nghiệp vụ.

## 2.6. Lưu trữ dữ liệu và kết nối mạng

### 2.6.1. Internal Storage

Internal Storage là vùng lưu trữ riêng của ứng dụng. Android cung cấp nơi lưu tệp bền vững và vùng cache tạm thời; dữ liệu trong cache có thể bị hệ thống xóa khi cần dung lượng [12]. BookNest lưu tệp EPUB tải về trong thư mục con của `getCacheDir()` để có thể dùng lại khi còn tồn tại. Dự án cũng có cache nhẹ cho một phần metadata gợi ý từ Gutendex. Những tệp cache này **không phải** nguồn dữ liệu duy nhất của danh mục hay tiến độ đọc. Nếu cache EPUB bị xóa, ứng dụng cần tải lại nội dung khi có kết nối phù hợp; không nên khẳng định mọi sách đã nhập đều đọc ngoại tuyến vĩnh viễn.

### 2.6.2. External Storage

External Storage là vùng lưu trữ có thể dùng cho tệp ứng dụng hoặc tệp chia sẻ với ứng dụng khác, tùy vị trí và cơ chế truy cập của Android [12]. Đây là kiến thức nền cần phân biệt với Internal Storage, nhưng BookNest hiện **không** dùng External Storage làm nơi lưu danh mục SQLite hay thư viện EPUB của User. Ứng dụng cũng không được thiết kế như trình quản lý mọi tệp EPUB bên ngoài trên điện thoại. Vì vậy, phần này chỉ nên giới thiệu ngắn để làm rõ lựa chọn lưu trữ nội bộ của dự án.

### 2.6.3. SharedPreferences

`SharedPreferences` lưu các cặp khóa–giá trị nhỏ, phù hợp với trạng thái phiên và tùy chọn ứng dụng, không phù hợp để thay thế cơ sở dữ liệu quan hệ [13]. BookNest dùng `SessionManager` để ghi `user_id` khi người dùng chọn ghi nhớ phiên đăng nhập; nếu không ghi nhớ, phiên hiện tại chỉ được giữ trong bộ nhớ. Khi đăng xuất, SessionManager xóa trạng thái phiên, **không** xóa cơ sở dữ liệu SQLite. Các lớp như `AppPreferences` và `ReaderPreferences` lưu tùy chọn giao diện, điều kiện tải sách hoặc cỡ chữ và chế độ sáng/tối của Reader.

SharedPreferences không chứa danh mục sách, danh sách yêu thích, thư viện cá nhân, tiến độ đọc hoặc mật khẩu dạng rõ. Những dữ liệu đó có cấu trúc, quan hệ và yêu cầu kiểm soát truy cập theo tài khoản nên được lưu trong SQLite hoặc xử lý bằng lớp xác thực tương ứng. Việc lưu một `user_id` trong preferences cũng không tự chứng minh người dùng còn hợp lệ; khi mở lại ứng dụng, hệ thống cần kiểm tra tài khoản và vai trò từ dữ liệu tin cậy.

### 2.6.4. SQLite Database

SQLite là cơ sở dữ liệu quan hệ nhúng trong thiết bị. Với Android, `SQLiteOpenHelper` hỗ trợ mở cơ sở dữ liệu đã có, tạo mới khi chưa tồn tại và quản lý nâng cấp phiên bản schema [14]. BookNest dùng `DatabaseHelper` để quản lý tệp `booknest.db`. Các DAO chịu trách nhiệm thao tác từng nhóm bảng; repository tập hợp các lời gọi DAO và áp dụng quy tắc nghiệp vụ trước khi trả kết quả về giao diện. Việc khởi tạo một đối tượng `DatabaseHelper` không đồng nghĩa với tạo một cơ sở dữ liệu mới mỗi lần mở màn hình.

Danh mục sách và thể loại là dữ liệu dùng chung giữa Admin và User trong cùng một bản cài đặt. Các bảng `favorites`, `user_library` và `reading_progress` gắn dữ liệu với `user_id` và `book_id`, nhờ đó mỗi User có trạng thái cá nhân riêng. `DatabaseHelper` bật ràng buộc khóa ngoại; các truy vấn cần tham số hóa, đóng `Cursor` sau khi sử dụng và dùng transaction cho thao tác ghi nhiều bước. Khi nâng cấp schema, dự án sử dụng migration theo phiên bản để giữ dữ liệu cũ thay vì xóa toàn bộ bảng. Chương 3 sẽ trình bày bảng, khóa và quan hệ cụ thể; Chương 4 sẽ phân tích các thao tác đọc/ghi tiêu biểu.

SQLite giúp dữ liệu tồn tại sau khi người dùng đăng xuất hoặc đóng ứng dụng, miễn là bản cài đặt và dữ liệu của ứng dụng còn trên thiết bị. Nó **không** đồng bộ dữ liệu giữa hai điện thoại. Việc gỡ cài đặt ứng dụng hoặc xóa dữ liệu ứng dụng vẫn có thể làm mất cơ sở dữ liệu cục bộ; đây là giới hạn cần nêu rõ khi đánh giá sản phẩm.

### 2.6.5. Network Connection, Retrofit và Gson

Kết nối mạng trong BookNest phục vụ hai nhu cầu chính: Admin tìm kiếm/nhập thông tin sách từ Gutendex và Reader tải tệp EPUB hợp lệ theo yêu cầu. Manifest khai báo quyền `INTERNET` và `ACCESS_NETWORK_STATE`. Gọi mạng có thể chậm, thất bại hoặc không có dữ liệu, vì vậy màn hình cần có trạng thái đang tải, lỗi và thử lại. Android không cho phép thực hiện thao tác mạng chặn luồng trên luồng giao diện; dự án dùng `ExecutorService` để chạy tác vụ I/O nền và chuyển kết quả về luồng chính trước khi cập nhật View [15].

Đối với Gutendex, `GutendexApi` khai báo các endpoint tìm kiếm và xem sách; Retrofit chuyển khai báo đó thành lời gọi HTTP, còn Gson chuyển JSON phản hồi thành các DTO Java [16], [17]. `GutendexRepository` xử lý dữ liệu nhận được và phối hợp với tầng lưu trữ khi Admin nhập sách. Gutendex là **nguồn dữ liệu bên ngoài cho Admin**, không phải danh mục trực tuyến để User duyệt trực tiếp. Việc API cung cấp một URL hoặc cờ bản quyền cũng không đủ để tự động cho phép đọc: ứng dụng cần kiểm tra URL EPUB hỗ trợ và Admin xác nhận quyền sử dụng trước khi nhập. Metadata đã nhập được lưu trong SQLite; mất mạng không có nghĩa là phải xóa sách cục bộ. Ảnh bìa được nạp bằng Glide, tách khỏi luồng lưu dữ liệu sách chính.

## 2.7. Định dạng EPUB và cách BookNest đọc sách

EPUB là định dạng xuất bản điện tử có cấu trúc. Một tệp EPUB gồm thông tin gói, danh sách tài nguyên và `spine` mô tả thứ tự đọc mặc định; nội dung có thể bao gồm XHTML, CSS và hình ảnh [18]. Nhờ cấu trúc đó, Reader có thể hiển thị lần lượt các phần nội dung và hỗ trợ chuyển chương, thay đổi cỡ chữ hoặc giao diện sáng/tối.

BookNest chỉ hỗ trợ đọc trong ứng dụng đối với nguồn EPUB đáp ứng điều kiện. `ReaderContentRepository` tải tệp vào cache riêng, kiểm tra và phân tích nội dung bằng thư viện EPUB; `ReaderActivity` dùng WebView để hiển thị phần XHTML cùng tài nguyên đóng gói, đồng thời lưu vị trí đọc theo từng cặp User–sách. Trước khi mở Reader, ứng dụng phải bảo đảm sách đã được xuất bản, thuộc thư viện cá nhân của User, có trạng thái quyền sử dụng phù hợp và có nguồn EPUB/URL được hỗ trợ. Một sách đã xuất bản vẫn có thể chỉ có metadata và không đọc được trong ứng dụng.

Tiến độ đọc được lưu trong SQLite, còn tệp EPUB tải về nằm trong cache. Sự tách biệt này giúp ứng dụng nhớ vị trí đọc sau khi đóng màn hình, nhưng không bảo đảm tệp nội dung luôn có sẵn khi ngoại tuyến. Khi cache đã bị xóa và thiết bị không thể tải lại, ứng dụng phải thông báo rằng nội dung chưa sẵn sàng, thay vì hiển thị như thể sách đang được lưu vĩnh viễn trên thiết bị.

## 2.8. Tiểu kết chương

Các thành phần giao diện Android giúp BookNest tổ chức màn hình và điều hướng; ViewBinding nối XML với Java; SQLite giữ dữ liệu quan hệ dùng chung và dữ liệu theo tài khoản; SharedPreferences lưu phiên cùng tùy chọn nhỏ; Retrofit/Gson và kết nối mạng đưa dữ liệu Gutendex vào quy trình quản trị; còn bộ đọc EPUB xử lý nội dung của những sách đủ điều kiện. `Service`, `ContentProvider` và External Storage là các khái niệm Android cần phân biệt nhưng không phải trụ cột triển khai của phiên bản hiện tại. Trên cơ sở đó, Chương 3 sẽ đi vào luồng nghiệp vụ, kiến trúc và thiết kế dữ liệu của BookNest.

## Gợi ý hình minh họa khi chuyển sang Word

Không cần chụp cây thư mục chứa các lớp Activity hay sao chép hình lý thuyết chỉ để lấp trang. Nếu muốn Chương 2 có hình, nên ưu tiên các hình **tự vẽ từ cấu trúc thực tế** sau đây:

1. **Hình 2.1 – Quan hệ giữa `UserHomeActivity` và bốn Fragment.** Ở giữa là Activity và vùng `user_content`, bên dưới là bốn Fragment tương ứng bốn tab. Đặt sau mục 2.2.2. Nguồn: nhóm thực hiện.
2. **Hình 2.2 – Vòng đời Activity và điểm xử lý trong BookNest.** Dùng các trạng thái `onCreate → onStart → onResume → onPause → onStop → onDestroy`, chú thích `LoginActivity`, `BookDetailActivity`, `ReaderActivity` ở callback thật sự liên quan. Đặt sau mục 2.4. Nếu phỏng theo sơ đồ của Android Developers, ghi rõ “Nhóm thực hiện, tham khảo [2]”.
3. **Hình 2.3 – Ba nơi lưu dữ liệu của BookNest.** So sánh `SharedPreferences` (phiên/tùy chọn), `booknest.db` (catalog, tài khoản, dữ liệu cá nhân) và cache riêng (EPUB/metadata tạm). Đặt sau mục 2.6.4. Nguồn: nhóm thực hiện.
4. **Hình 2.4 – Luồng dữ liệu Gutendex và EPUB.** Gutendex → Retrofit/Gson → Admin xem xét/nhập → SQLite; riêng khi User đọc sách đủ điều kiện thì Reader tải EPUB vào cache. Đặt sau mục 2.7. Nguồn: nhóm thực hiện.

Chỉ cần chọn khoảng **hai hoặc ba hình** phù hợp với dung lượng báo cáo. Ảnh màn hình ứng dụng, XML và trích đoạn Java nên dành cho Chương 4 để tránh lặp nội dung.

## Tài liệu tham khảo dùng cho chương này

Các số trong ngoặc vuông ở phần nội dung là gợi ý trích dẫn. Khi đưa vào Word, đổi số và định dạng theo quy định trích dẫn của khoa/trường.

[1] Android Developers, [Application fundamentals](https://developer.android.com/guide/components/fundamentals).

[2] Android Developers, [The activity lifecycle](https://developer.android.com/guide/components/activities/activity-lifecycle).

[3] Android Developers, [Fragment lifecycle](https://developer.android.com/guide/fragments/lifecycle).

[4] Android Developers, [Fragment transactions](https://developer.android.com/guide/fragments/transactions).

[5] Android Developers, [Services overview](https://developer.android.com/develop/background-work/services).

[6] Android Developers, [Content providers](https://developer.android.com/guide/topics/providers/content-providers).

[7] Android Developers, [Broadcasts overview](https://developer.android.com/develop/background-work/background-tasks/broadcasts).

[8] Android Developers, [Intents and intent filters](https://developer.android.com/guide/components/intents-filters).

[9] Android Developers, [Context API reference](https://developer.android.com/reference/android/content/Context).

[10] Android Developers, [Layouts in views](https://developer.android.com/develop/ui/views/layout/declaring-layout).

[11] Android Developers, [View binding](https://developer.android.com/topic/libraries/view-binding).

[12] Android Developers, [Access app-specific files](https://developer.android.com/training/data-storage/app-specific).

[13] Android Developers, [Save simple data with SharedPreferences](https://developer.android.com/training/data-storage/shared-preferences).

[14] Android Developers, [SQLiteOpenHelper API reference](https://developer.android.com/reference/android/database/sqlite/SQLiteOpenHelper).

[15] Android Developers, [Connect to the network](https://developer.android.com/develop/connectivity/network-ops/connecting).

[16] Square, [Retrofit documentation](https://square.github.io/retrofit/).

[17] Gutendex, [API documentation](https://gutendex.com/).

[18] W3C, [EPUB 3.3](https://www.w3.org/TR/epub-33/).
