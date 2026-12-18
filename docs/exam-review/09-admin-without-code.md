# Ôn riêng phần Admin — trình bày khi không được xem code

Mục tiêu: nhìn chức năng trên app là kể được **đã thiết kế gì, xử lý theo thứ tự nào, dùng kiến thức/phương thức nào và tại sao**. Không cần thuộc tên mọi biến hoặc nguyên đoạn Java. Nội dung đối chiếu source ngày 16/12/2026; đây là tài liệu ôn, không phải xác nhận đã chạy kiểm thử app trong lần soạn này.

## 1. Nếu nhận phần Admin, phải học lý thuyết nào trước?

| Mức ưu tiên | Kiến thức cơ sở trong slide | Vì sao Admin cần? | Những ý phải nói được |
|---|---|---|---|
| 1 — bắt buộc | Chương 6: SQLite | Thêm/sửa/xóa sách, thể loại, thống kê và chống trùng | SQLiteOpenHelper, SQLiteDatabase, ContentValues, Cursor, CRUD, khóa/quan hệ, transaction |
| 1 — bắt buộc | Chương 3: layout, widget, ListView nâng cao | Form sách, danh sách quản trị, dialog và nút thao tác | XML, ViewBinding, EditText, Button/Switch, listener; liên hệ RecyclerView, Adapter, ViewHolder, LayoutManager |
| 1 — bắt buộc | Chương 2: Activity, Intent, Context, vòng đời | Mở màn quản lý/editor, truyền ID, tải lại khi quay về | onCreate/onStart/onResume; Intent tường minh, putExtra/getLongExtra; Activity khác model |
| 1 — bắt buộc | Chương 7: JSON, mạng và Volley | Tìm, xem trước, nhập sách Gutendex | JSON object/array, request/response, HTTP GET, lỗi mạng; app thực tế dùng Retrofit và Gson |
| 2 — cần hiểu | Chương 5: SharedPreferences và lưu trữ | Ghi nhớ phiên, đăng xuất và cache gợi ý | Key–value, get/put, apply, remove; đăng xuất không xóa SQLite |
| 2 — xuyên suốt code | Java: interface, callback, collection; worker/main thread | Adapter trả sự kiện; Repository trả kết quả không chặn UI | Listener khác DTO; ExecutorService khác Service; cập nhật View trên main |
| 3 — hiểu nền | Fragment | Hiểu tổng thể app và đối chiếu User | Admin chủ yếu dùng Activity; bốn tab Fragment thuộc khu vực User |

**Không cần ưu tiên học sâu parse EPUB/WebView để trình bày Admin.** Tuy nhiên phải hiểu sách được xuất bản chưa chắc đọc được và dữ liệu Admin thay đổi ảnh hưởng danh mục User thế nào. Nếu thầy hỏi lý thuyết toàn môn thì vẫn có thể hỏi ngoài phần phân công.

Tài liệu gốc: [chương 2](../03Chuong02_TPCoBanAndroid.pdf), [chương 3](../04Chuong03_Layout.pdf), [SQLite](../07Chuong06_SQLite.pdf), [Network](../08Chuong07_NetworkConnection.pdf), [Storage](../06Chuong05_Storage_Shared%20Preferences.pdf), [Fragment](../05Chuong04_1_Fragment.pdf). Các số trang dưới đây là thứ tự trang PDF, không phải số trang in báo cáo.

## 2. Một khung trả lời áp dụng cho mọi nút Admin

Ghi nhớ sáu từ: **Giao diện → Sự kiện → Kiểm tra → Dữ liệu → Kết quả → Lỗi.**

1. **Giao diện:** dùng màn hình/form/danh sách/dialog gì?
2. **Sự kiện:** khi nhấn/gõ/chọn thì nhận qua listener nào?
3. **Kiểm tra:** quyền Admin, input hợp lệ, trùng hoặc ràng buộc?
4. **Dữ liệu:** DAO/SQLite hay API/DTO? Có nhiều bước cần transaction không?
5. **Kết quả:** callback về main thread, đổi chữ/nút, cập nhật Adapter hoặc đóng form?
6. **Lỗi:** từ chối, thông báo, giữ dữ liệu và cho thử lại thế nào?

Lần trả lời đầu chỉ cần 30–60 giây. Tên 3–5 phương thức chủ chốt là đủ để chứng minh hiểu cơ chế; nếu thầy hỏi sâu mới triển khai thêm. Không phải mọi chức năng đều đi qua API, DTO hay Adapter.

## 3. Bài giới thiệu phần Admin — khoảng 45 giây

> “Dạ, phần quản trị gồm xem thống kê, quản lý sách và thể loại, tìm và nhập sách từ Gutendex, kiểm soát xuất bản và đăng xuất. Em thiết kế các màn hình bằng XML và xử lý tương tác bằng Activity, dùng RecyclerView cho danh sách. Khi có thao tác, màn hình gọi Repository để kiểm tra quyền và nghiệp vụ; DAO đọc ghi SQLite, còn dữ liệu Gutendex đi qua Retrofit và Gson. Công việc database và mạng được thực hiện ở luồng nền, kết quả trả về main thread để cập nhật giao diện. Sách nhập từ nguồn ngoài được giữ ở bản nháp trước khi Admin xuất bản.”

Chỉ dùng “em phụ trách” với phần bạn thực sự làm; nếu cùng làm thì nói rõ phần làm chính/hỗ trợ.

## 4. Chức năng 1 — đăng nhập vào đúng khu vực Admin

### Nhớ thứ tự

**Nhập email/password → kiểm tra thông tin → xác minh mật khẩu → thiết lập phiên → đọc role → mở Admin.**

1. Login dựng giao diện trong `onCreate()`, gắn sự kiện nút đăng nhập.
2. Đọc email/password, gọi `AuthRepository.login()`.
3. Repository tìm tài khoản qua UserDao, xác minh password bằng PasswordHasher. Mật khẩu lưu dưới dạng hash kèm salt và số vòng, không phải password rõ.
4. Thành công thiết lập userId của phiên bằng SessionManager; nếu chọn ghi nhớ thì lưu qua SharedPreferences. RememberLoginPreferences còn giữ email để điền lại, không giữ password.
5. Navigation lấy vai trò từ tài khoản để mở màn Admin hoặc User; nếu phải đổi password thì ưu tiên luồng đó.
6. Màn Admin kiểm tra lại phiên/role qua lớp bảo vệ; Repository cũng kiểm tra trước từng nghiệp vụ.

### Mẫu nói

> “Dạ, nút đăng nhập đọc dữ liệu form rồi gọi Repository để tìm tài khoản và xác minh mật khẩu. Nếu hợp lệ, app lưu phiên và điều hướng theo vai trò lấy từ database. Màn quản trị và các thao tác quản trị đều kiểm tra quyền, vì chỉ ẩn nút ở giao diện chưa đủ bảo vệ chức năng.”

**Hàm nhớ:** `onCreate`, `setOnClickListener`, `getText`, `startActivity`; `login`, `verify`, `saveUserId`, `requireRole` là hàm tự viết.

**Thầy hỏi:** SQLite có tài khoản Admin riêng à? → Không. Bảng users/role và quyền nghiệp vụ do app xây; không phải quyền server account do SQLite tự cấp.

## 5. Chức năng 2 — Dashboard và các nút mở màn hình

**Mở Admin → kiểm tra quyền → lấy số liệu SQLite → cập nhật TextView.**

1. AdminHomeActivity dựng XML bằng ViewBinding, gắn nút quản lý sách, thể loại, nhập nguồn và đăng xuất.
2. Sau xác thực Admin, gọi `BookRepository.getDashboard()`.
3. DAO đếm tổng sách, published, nháp và thể loại; trả dữ liệu thống kê về.
4. Callback dùng `setText()` điền số liệu. Không cần RecyclerView cho bốn con số này.
5. Các nút chức năng dùng Intent tường minh và `startActivity()` mở Activity tương ứng.
6. Trong lúc tải, hiện ProgressBar và vô hiệu một số nút; thất bại có thông báo và retry.

**Mẫu nói:** “Em lấy thống kê từ SQLite qua Repository và DAO rồi điền vào các TextView. Nút quản lý chỉ chuyển màn hình bằng Intent, không tự truy vấn hay ghi dữ liệu chỉ vì vừa mở màn.”

**Hàm nhớ:** `setText`, `setVisibility`, `setEnabled`, `new Intent`, `startActivity`.

## 6. Chức năng 3 — hiển thị danh sách sách Admin bằng RecyclerView

### Bảy bước để kể mà không cần nhìn code

1. Thiết kế **XML màn hình** có RecyclerView.
2. Thiết kế **XML của một dòng sách**, gồm bìa, tên, tác giả, trạng thái và nút menu.
3. Dùng **model Book** và collection chứa các sách cần hiển thị.
4. Tạo **Adapter kế thừa RecyclerView.Adapter**, ViewHolder giữ các View của dòng.
5. Activity gắn **LinearLayoutManager** cho danh sách dọc và `setAdapter()`.
6. Repository xác minh Admin, DAO lấy sách từ SQLite và ánh xạ Cursor thành `List<Book>`; callback trả về main.
7. Activity cấp list cho Adapter; Adapter thay dataset và notify; RecyclerView tạo/bind các dòng cần thiết.

### Ba hàm phải nhớ chính xác

| Hàm của RecyclerView.Adapter | Công dụng |
|---|---|
| `onCreateViewHolder()` | Inflate layout dòng khi cần holder mới |
| `onBindViewHolder()` | Lấy Book theo position, gắn chữ/ảnh/trạng thái và sự kiện vào holder |
| `getItemCount()` | Trả số item trong dataset |

`submit()` là hàm tự viết để thay list rồi `notifyDataSetChanged()`. RecyclerView gọi các callback Adapter theo nhu cầu, không phải mình tự gọi lần lượt cho mọi dòng. Glide tải/cache ảnh bìa từ URL; SQLite không lưu toàn bộ ảnh chỉ vì có cover_url.

### Mẫu nói 45 giây

> “Dạ, em tạo layout màn hình có RecyclerView và layout riêng cho một dòng sách. Adapter giữ danh sách Book, ViewHolder giữ các View. onCreateViewHolder tạo dòng, onBindViewHolder gắn dữ liệu bằng setText và Glide, getItemCount trả số sách. Activity gắn LinearLayoutManager và Adapter. Sau khi Repository lấy dữ liệu SQLite qua DAO, callback cấp danh sách cho Adapter và thông báo thay đổi. Click item hoặc menu được chuyển qua interface về Activity để xử lý.”

### Thầy hỏi tiếp

- **Khác ListView nâng cao?** Cùng model, collection, item XML và Adapter; RecyclerView tách tạo/bind holder, LayoutManager chọn cách bố trí. ListView vẫn có tái sử dụng convertView, không phải không tái sử dụng.
- **notify có tự đọc DB?** Không. Phải cập nhật dataset hoặc tải lại rồi notify.
- **position là ID sách?** Không. Là vị trí list; thao tác dữ liệu dùng book.id.
- **Adapter ghi vào XML?** Không. Nó đổi giá trị của các View đã tạo từ XML.

Đọc sâu: [02 — RecyclerView](02-recyclerview-step-by-step.md). Slide nền: chương 3, trang 54–67.

## 7. Chức năng 4 — thêm và sửa sách

### Nhớ thứ tự

**Mở editor với ID → nhập form → gom input → kiểm tra quyền/hợp lệ/trùng → transaction → báo kết quả.**

1. Nút Thêm mở BookEditorActivity bằng Intent, gửi ID 0. Sửa gửi ID sách thật.
2. Editor đọc ID bằng `getLongExtra()`. Thêm là form mới; sửa thì tải Book và điền `setText/setChecked`.
3. Form có tên, tác giả, mô tả, ảnh, ngôn ngữ, các cờ ấn bản/xuất bản/đọc và chọn thể loại.
4. Nút Lưu qua `setOnClickListener()` lấy giá trị text và `isChecked()`, gom thành BookInput.
5. BookRepository kiểm tra Admin, chuẩn hóa, validate, kiểm tra trùng tiêu đề+tác giả và các thể loại.
6. BookDao lấy writable DB. ID 0 thì insert, ID có sẵn thì update theo điều kiện ID.
7. Lưu sách và thay các liên kết book_categories trong **cùng transaction**.
8. Thành công trả kết quả để thông báo và đóng editor bằng `finish()`; màn danh sách tải lại khi quay về. Lỗi thì hiện thông báo.

### Mẫu nói 45 giây

> “Dạ, em dùng chung form thêm và sửa, phân biệt bằng mã sách truyền qua Intent. Khi lưu, màn hình đọc các trường và tạo input cho Repository. Repository kiểm tra quyền Admin, dữ liệu và trùng lặp; DAO dùng ContentValues để insert hoặc update. Sách và các liên kết thể loại được lưu trong một transaction để tránh dữ liệu nửa chừng. Kết quả về giao diện để báo lỗi hoặc đóng form.”

**Hàm nhớ:** `putExtra/getLongExtra`, `getText`, `isChecked`, `insertOrThrow/update`, `beginTransaction/setTransactionSuccessful/endTransaction`, `finish`.

### Thầy hỏi tiếp

- **Tại sao dùng chung form?** Cùng dữ liệu đầu vào; sửa tải sẵn thông tin và update theo ID, thêm tạo bản ghi mới.
- **Tại sao transaction?** Nếu ghi sách thành công nhưng ghi thể loại thất bại, rollback toàn bộ để giữ nhất quán.
- **Tại sao chỉ gửi ID?** Nhẹ, tải dữ liệu mới từ DB và kiểm tra quyền ở đích; không tin nguyên object cũ từ màn trước.
- **Sách thêm mới luôn nháp?** Không nói tuyệt đối. Editor thủ công có lựa chọn xuất bản; sách nhập Gutendex mới luôn lưu nháp.

## 8. Chức năng 5 — chọn và quản lý thể loại

### Chọn thể loại trong form sách

**Bấm chọn → dialog nhiều lựa chọn → giữ tập ID được chọn → bấm Lưu sách mới ghi quan hệ.**

`setMultiChoiceItems()` cho chọn nhiều thể loại. Bấm Áp dụng cập nhật lựa chọn và dòng tóm tắt trên form; chưa đồng nghĩa đã ghi SQLite. Vì sách–thể loại là nhiều–nhiều, bảng book_categories giữ từng cặp book_id/category_id.

### Thêm/sửa/xóa thể loại

1. Danh sách dùng RecyclerView và Adapter như sách.
2. Thêm/sửa mở dialog có tên/mô tả; sửa điền sẵn.
3. Màn hình kiểm tra rỗng để báo ngay; Repository kiểm tra lại tên hợp lệ/trùng và quyền Admin.
4. CategoryDao insert/update; callback tải lại list.
5. Xóa có xác nhận; nếu còn sách tham chiếu thì chặn và báo đang được sử dụng.

**Mẫu nói:** “Em tách thể loại thành bảng riêng và dùng bảng nối cho quan hệ nhiều–nhiều. Form sách chọn nhiều thể loại qua dialog. Quản lý thể loại có kiểm tra tên trùng và không cho xóa mục đang được sách sử dụng, tránh mất phân loại ngoài ý muốn.”

**Hàm nhớ:** `MaterialAlertDialogBuilder`, `setView`, `setMultiChoiceItems`, `setPositiveButton`, `show`, CRUD SQLite. Đây có cả API Material lẫn Android; không gọi tên thư viện thành tên hàm Android gốc.

## 9. Chức năng 6 — xuất bản, ẩn và xóa sách

### Xuất bản/ẩn

1. Mỗi dòng sách có PopupMenu.
2. `setOnMenuItemClickListener()` nhận lựa chọn theo ID menu.
3. Activity gọi Repository đổi trạng thái xuất bản; Repository kiểm tra Admin và sách tồn tại.
4. DAO update is_published và updated_at.
5. Callback tải lại danh sách để cập nhật nhãn/icon; phía User chỉ lấy published=1.

**Mẫu nói:** “Xuất bản và ẩn là thay cờ hiển thị trong SQLite, không xóa sách. Em xử lý lựa chọn menu, kiểm tra quyền rồi update cờ và tải lại danh sách. Danh mục User có điều kiện published nên chỉ thấy sách được công bố.”

### Xóa

1. Hiện dialog xác nhận.
2. Xác nhận mới gọi Repository.
3. Repository kiểm tra có dữ liệu cá nhân tham chiếu không; còn tham chiếu thì từ chối theo nghiệp vụ hiện tại.
4. Cho phép mới DAO delete theo ID; thành công tải lại list.

**Phân biệt phải nhớ:** Ẩn giữ dữ liệu, không hiển thị cho User. Xóa loại bản ghi và chịu quy tắc tham chiếu. Xuất bản chưa chắc đủ điều kiện đọc EPUB.

## 10. Chức năng 7 — tìm và hiển thị sách remote Gutendex

### Nhớ thứ tự

**Gõ → chờ 400 ms → quyền Admin → gọi HTTP ở worker → JSON thành DTO → callback main → Adapter.**

1. `TextWatcher` nghe input; `Handler.postDelayed()` chờ 400ms để giảm số request.
2. Có lượt mới thì hủy Runnable/Call cũ khi phù hợp; generation loại kết quả cũ trả muộn.
3. GutendexRepository kiểm tra quyền và query, chạy request trên network executor.
4. GutendexApi dùng `@GET`, `@Query` hoặc `@Path` mô tả endpoint/tham số. Query toàn số tìm theo mã; chữ dùng từ khóa.
5. Retrofit gọi API; Gson converter ánh xạ JSON thành GutendexSearchResponse/GutendexBookDto.
6. Repository kiểm tra HTTP/body, kết hợp trạng thái đã nhập bằng tra Gutendex ID trong SQLite.
7. Trả SearchPage về main; Activity cấp DTO list cho GutendexBookAdapter để bind title, author, bìa, trạng thái nguồn và nút nhập.
8. Cuộn gần cuối, nếu còn trang và chưa có request thì tải thêm; Adapter append và notify range. Loading/error/footer và retry xử lý riêng.

### Mẫu nói 60 giây

> “Dạ, màn tìm nguồn dùng TextWatcher nhận từ khóa và chờ 400ms sau khi ngừng gõ. Repository kiểm tra Admin rồi gọi Gutendex qua Retrofit trên luồng nền. Gson ánh xạ JSON thành DTO; Repository kiểm tra phản hồi và tra mã nguồn trong SQLite để biết đã nhập chưa. Callback về main thread, Activity đưa danh sách DTO vào Adapter để hiển thị. Khi gần cuối danh sách thì tải trang tiếp; lỗi mạng hoặc dữ liệu không hợp lệ được thông báo và có thử lại. Em còn dùng generation để kết quả từ khóa cũ không ghi đè kết quả mới.”

**Hàm nhớ:** `addTextChangedListener/afterTextChanged`, `postDelayed/removeCallbacks`, `@GET/@Query/@Path`, `Call.execute`, `Response.isSuccessful/body`, ba callback Adapter.

**Cực kỳ quan trọng:** Code hiện tại dùng Retrofit `execute()` đồng bộ **trên worker**, không phải `enqueue()`. `postDelayed()` không tự đưa tác vụ mạng sang worker; ExecutorService mới đảm nhiệm việc đó.

### Đúng kiến thức slide chương 7

- Object JSON dùng `{}`, Array dùng `[]`; key là chuỗi nháy kép; value có thể là số, boolean, chuỗi, object, array hoặc null.
- Slide dạy Volley: tạo RequestQueue → tạo request và listener → add request → onResponse/onErrorResponse → ánh xạ dữ liệu → cập nhật Adapter.
- Project vận dụng cùng nguyên lý request/response nhưng dùng Retrofit/Gson. Cần hiểu Volley khi thầy hỏi lý thuyết; không nói app đang dùng Volley.
- Manifest có INTERNET và ACCESS_NETWORK_STATE; không cần xin runtime permission cho hai quyền này.
- Có kết nối mạng không bảo đảm API trả thành công. Cần xử lý timeout, HTTP error, body thiếu/sai và cancel.

## 11. Chức năng 8 — preview, nhập nháp rồi công bố

1. Bấm item/nút nhập trong Adapter gửi sự kiện qua listener về Activity.
2. Repository lấy preview, nhận biết đã nhập và chọn nguồn EPUB phù hợp theo MIME/URL.
3. Activity hiện dialog xem trước metadata và nguồn; người dùng xác nhận mới nhập.
4. importDraft kiểm tra Admin, input và gutendex_id trùng.
5. Chuyển dữ liệu DTO thành model Book và dùng DAO ghi SQLite, is_published=0.
6. Callback đánh dấu đã nhập, cập nhật item, đóng dialog/thông báo.
7. Admin có thể sửa rồi xuất bản. User phải nạp danh mục local để thấy sách đã công bố.

### Mẫu nói 45 giây

> “Dạ, em tách tìm kiếm với nhập dữ liệu. Kết quả tìm hiển thị bằng DTO nguồn ngoài; sau khi xem trước và xác nhận, Repository kiểm tra mã Gutendex trùng, chuyển các trường sang Book và nhờ DAO lưu bản nháp. Nhập không tự xuất bản. Sau khi Admin kiểm tra và công bố, User mới lấy sách đó từ SQLite để hiển thị.”

### Các điều không được nói nhầm

- DTO không tự gửi sách sang User.java. User.java là model tài khoản; màn hình User yêu cầu dữ liệu từ Repository.
- Không có tự đồng bộ giữa hai điện thoại chỉ vì cùng tài khoản.
- Có URL/MIME EPUB chưa chứng minh tải được tệp hợp lệ; Reader kiểm tra tệp sau khi tải.
- APPROVED hiện được tự gán khi import có nguồn EPUB phù hợp. Chưa phải xác nhận quyền sử dụng nội dung độc lập. Khi thầy hỏi hạn chế thì nói đúng điểm này.
- Kết quả search không tự nhập toàn bộ sách mới vào danh mục. Một số bản ghi legacy đã có có thể được cập nhật nguồn trong quá trình tra; không biến điều đó thành “search chính là import”.

## 12. Chức năng 9 — đăng xuất

**Bấm đăng xuất → xác nhận → clear phiên → chuyển Login và dọn stack.**

SessionManager xóa userId của phiên trong RAM/preferences; Navigation chuyển màn hình với flags dọn task. Dữ liệu sách, thể loại, yêu thích và tiến độ trong SQLite vẫn còn.

**Mẫu nói:** “Em dùng dialog xác nhận, sau đó xóa phiên và chuyển về đăng nhập, đồng thời dọn lịch sử màn hình để Back không mở lại khu vực quản trị. Đăng xuất không xóa database.”

**Hàm nhớ:** `setPositiveButton`, `remove(...).apply()`, `Intent.addFlags`, `FLAG_ACTIVITY_NEW_TASK`, `FLAG_ACTIVITY_CLEAR_TASK`, `startActivity`, `finish`.

## 13. Bảng lý thuyết SQLite cần thuộc để bảo vệ Admin

| Thầy hỏi | Trả lời một hoặc hai câu |
|---|---|
| Vì sao chọn SQLite? | Dữ liệu local có cấu trúc và quan hệ, cần truy vấn, ràng buộc, transaction; không cần server riêng. |
| Helper làm gì? | DatabaseHelper kế thừa SQLiteOpenHelper để tạo/mở/nâng schema; DB tên booknest.db, version 6. |
| onCreate/onUpgrade? | onCreate tạo schema lần đầu; onUpgrade chạy migration khi tăng version. Không phải mở app là tạo lại DB. |
| Dùng lớp nào đọc ghi? | DAO lấy SQLiteDatabase qua getReadableDatabase/getWritableDatabase, rồi gọi các thao tác dữ liệu. |
| Thêm/sửa dùng gì? | ContentValues gom cột/giá trị; insertOrThrow hoặc update. |
| Đọc dùng gì? | query/rawQuery trả Cursor, duyệt và ánh xạ thành Book/Category. Cursor đóng bằng try-with-resources. |
| Xóa cần ContentValues không? | Không. delete nhận bảng và điều kiện/args; kiểm tra số dòng ảnh hưởng. |
| Tại sao dấu hỏi? | Bind giá trị điều kiện tách khỏi cú pháp SQL; không nối trực tiếp input vào câu lệnh. |
| Transaction để làm gì? | Sách và liên kết thể loại cùng thành công hoặc rollback, không lưu nửa chừng. |
| Vì sao có book_categories? | Biểu diễn nhiều–nhiều; khóa ghép book_id/category_id ngăn gán trùng cặp. |
| Sao không xóa thể loại đang dùng? | Quy tắc nghiệp vụ và FK RESTRICT bảo vệ liên kết phân loại. |
| Có những bảng nào? | users, books, categories, book_categories; favorites, user_library, reading_progress, search_history là dữ liệu cá nhân liên quan. |
| SQLite có BOOLEAN riêng? | Không có storage class BOOLEAN riêng; project dùng INTEGER 0/1. |
| Nâng version phải xóa bảng như ví dụ slide? | Không bắt buộc; project migration từng phiên bản để giữ dữ liệu. |

Đọc kỹ hơn ở [06 — SQLite](06-sqlite-defense.md). Slide nền: trang 5–16 và 19–24.

## 14. Bộ từ khóa tối thiểu — học theo nhóm, không đọc một dãy rời rạc

| Nhóm | Tên cần nhớ | Một câu để giải thích |
|---|---|---|
| Dựng màn hình | onCreate, inflate, getRoot, setContentView | Tạo cây View từ XML và gắn vào Activity |
| Input/sự kiện | setOnClickListener, getText, isChecked, setOnCheckedChangeListener | Nhận thao tác, đọc text và trạng thái lựa chọn |
| Điều hướng | Intent, putExtra, getLongExtra, startActivity, finish | Mở màn đích, truyền ID và kết thúc màn hiện tại |
| Danh sách | setLayoutManager, setAdapter | Cấu hình cách bố trí và nguồn hiển thị |
| Adapter | onCreateViewHolder, onBindViewHolder, getItemCount | Tạo holder, bind dữ liệu, báo số item |
| Cập nhật list | notifyDataSetChanged, notifyItemChanged, notifyItemRangeInserted | Báo thay đổi dataset đã được cập nhật |
| SQLite | getWritableDatabase, ContentValues, insertOrThrow, update, delete | Các thao tác ghi bảng |
| Đọc SQL | rawQuery/query, Cursor, moveToNext, getColumnIndexOrThrow | Đọc và chuyển dòng thành object |
| Transaction | beginTransaction, setTransactionSuccessful, endTransaction | Đơn vị ghi nhiều bước có rollback |
| Mạng | @GET, @Query, @Path, execute, body | Retrofit tạo request và lấy dữ liệu response |
| Tương tác tìm kiếm | TextWatcher, postDelayed, removeCallbacks | Nhận thay đổi và giảm lượt tìm khi gõ |
| Thread | diskIo/networkIo/mainThread và execute | AppExecutors tự viết bọc executor: I/O ở worker, UI ở main |
| Thông báo | setVisibility, setEnabled, Toast.show, dialog.show | Hiện trạng thái và phản hồi thao tác |

**Nhớ nguồn gốc:** lifecycle/View/SQLite/Handler là API Android; RecyclerView là AndroidX; dialog Material, Glide và Retrofit thuộc thư viện; saveManualBook/listAdminBooks/importDraft/submit là tên tự viết trong project.

## 15. Câu hỏi ngoài luồng Admin nhưng dễ liên quan

### Vì sao không dùng Service cho API?

“Dạ, yêu cầu hiện tại là các tác vụ I/O phục vụ thao tác màn hình, nhóm dùng ExecutorService. Service là component có vòng đời riêng và không tự tạo worker thread. Thiết kế này chưa bảo đảm tải tiếp khi process bị kết thúc.”

### Có BroadcastReceiver không?

“Dạ, main nghiệp vụ không tự khai báo receiver, nhưng bản debug có DemoCatalogSeedReceiver để nhận lệnh nạp dữ liệu mẫu. Nó xử lý onReceive, dùng goAsync và executor, cuối cùng finish PendingResult. Đây là công cụ demo/phát triển, không phải luồng nhập sách của User.”

### Có ContentProvider không?

“Nhóm truy cập SQLite nội bộ qua DAO, không tự xây ContentProvider trong main source. Không cần cung cấp catalog qua URI cho app khác trong phạm vi này. Thư viện có thể đóng góp component ở merged manifest; không nên kết luận mọi APK không có provider chỉ từ main manifest.”

### Thầy hỏi một callback là phương thức hay gì?

“Callback vẫn là phương thức, nhưng được framework gọi khi đến một sự kiện/vòng đời. Em override onCreate/onStart để thực hiện xử lý lúc Android gọi chúng. Các hàm tự viết như loadBooks được code của em gọi chủ động.”

## 16. Cách tự luyện khi không có code trước mặt

### Lượt 1 — tự demo 10 phút

1. Đăng nhập Admin; nói cách xác thực, phiên và role.
2. Mở danh sách; nói bảy bước RecyclerView, ba callback Adapter.
3. Thêm sách và chọn hai thể loại; nói Input → Repository → DAO → transaction.
4. Sửa sách; giải thích ID và update thay vì thêm bản ghi mới.
5. Xuất bản/ẩn; phân biệt hiển thị và quyền đọc.
6. Tạo/xóa thể loại; giải thích chặn xóa mục đang dùng.
7. Tìm Gutendex, preview, nhập; nói JSON → DTO → list và DTO → Book → SQLite.
8. Đăng xuất, nhấn Back; giải thích clear session/stack và dữ liệu vẫn còn.

Không cần tạo/xóa dữ liệu thật chỉ để đọc tài liệu này. Khi tự demo app, chọn dữ liệu thử phù hợp và chỉ nhận thao tác đã thực hiện thành công.

### Lượt 2 — tự hỏi “vì sao” 10 phút

- Sao không viết SQL ngay trong nút Lưu? → Tách UI khỏi đọc ghi, Repository giữ quy tắc, DAO đóng gói SQL.
- Sao kiểm tra Admin cả màn hình lẫn Repository? → UI không phải hàng rào duy nhất; mỗi nghiệp vụ vẫn phải kiểm tra.
- Sao không lưu catalog trong preferences? → Cần quan hệ, truy vấn và transaction, không chỉ vài key-value.
- Sao không gọi API ngay trong onBindViewHolder? → Bind có thể gọi nhiều lần khi cuộn; màn hình/Repository quản lý tải và dataset, tránh request trùng và trộn trách nhiệm.
- Nếu gọi main thread? → Có thể chặn UI/ANR; I/O chuyển worker, cập nhật View chuyển main.
- Nếu API chưa về mà đóng màn? → Callback kiểm tra isFinishing/isDestroyed; tìm kiếm có cancel/generation; không dùng View không còn hợp lệ.
- Nếu sách chưa published mà User không thấy? → Đây là điều kiện danh mục, không vội kết luận lỗi RecyclerView.
- Nếu import có EPUB thì chắc đọc được? → Chưa; còn library, eligibility, tệp tải/parse và các giới hạn đã nêu.

### Tự đánh giá mỗi chức năng

- Tôi kể đúng thứ tự mà không nhìn tài liệu chưa?
- Tôi nhớ được ba phương thức chủ chốt chưa?
- Tôi phân biệt nguồn local/API và model/DTO chưa?
- Tôi nói được một lỗi hoặc một giới hạn thật chưa?

## 17. Lịch ôn gọn trong 75 phút

| Phút | Học gì | Tự kiểm tra |
|---|---|---|
| 0–10 | Mục 2–5: kiến trúc, đăng nhập, dashboard | Kể vai trò Activity/Repository/DAO và phiên |
| 10–25 | Mục 6–8: RecyclerView, thêm/sửa, category | Nói 60 giây mỗi chức năng, không nhìn |
| 25–40 | Mục 9 và 13: publication/delete/SQLite | Nhớ CRUD, Cursor, transaction và khóa |
| 40–55 | Mục 10–11: remote/import | Kể hai luồng remote và lưu local riêng |
| 55–65 | Mục 12,14,15: từ khóa và hỏi xoáy | Chọn ngẫu nhiên 10 thuật ngữ để giải thích |
| 65–75 | Demo tưởng tượng theo mục 16 | Ghi riêng ba chỗ còn ngập ngừng, nói lại |

Nếu chỉ còn 20 phút: học bài nói ở mục 6, 7, 10, 11; bảng SQLite mục 13; sáu từ ở mục 2. Không cố học thuộc nguyên đoạn dài mà không hiểu vì sao các bước nối với nhau.

## 18. Bốn câu cuối cần nhớ đúng

1. **Repository kiểm tra và điều phối; DAO thực hiện đọc ghi; Adapter bind dữ liệu vào View.**
2. **Admin và User dùng chung DB trên một bản cài đặt; không có DTO tự đẩy sách sang User.java hoặc đồng bộ sang máy khác.**
3. **Main thread cập nhật giao diện; worker làm I/O; callback là điểm nhận kết quả, DTO chỉ chứa dữ liệu.**
4. **Khi không nhớ tên hàm tự viết, hãy kể đúng cơ chế và nhớ tên API trụ cột; không bịa tên hoặc tính năng để lấp chỗ trống.**
