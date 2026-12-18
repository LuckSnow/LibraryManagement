# Phương thức Android cần nhớ theo bài giảng

Ưu tiên hiểu **hàm thuộc lớp nào, nhận gì, trả gì, dùng ở đâu trong BookNest**. Các tên `loadHome`, `search`, `save`, `submit`, `toggleFavorite` là hàm project, không phải API Android bắt buộc.

## 1. Chương 2 — component, Activity, Intent, Context

| Khái niệm/phương thức | Trả lời đúng trọng tâm | Liên hệ code |
|---|---|---|
| Bốn app component | Activity, Service, BroadcastReceiver, ContentProvider | Fragment và Intent không phải hai app component bổ sung trong nhóm bốn này |
| `onCreate(Bundle)` | Khởi tạo instance Activity, dựng View/listener | Login, BookEditor |
| `onStart()` | Activity nhìn thấy; có thể dùng để kiểm tra quyền khi quay lại | AdminProtectedActivity/UserProtectedActivity |
| `onResume()` | Activity ở trạng thái resumed, sẵn sàng tương tác | BookDetail tải lại; UserHomeFragment có callback tương ứng |
| `onPause()` | Rời trạng thái resumed; làm nhanh, tránh việc chặn dài | Không đặt tải EPUB đồng bộ ở đây |
| `onStop()` | Activity không còn hiển thị | Reader lưu progress |
| `onDestroy()` | Instance đang bị hủy; không bảo đảm gọi khi process bị kill | Reader dọn WebView |
| `onRestart()` | Từ stopped quay lại trước onStart | Không cần override chỉ để có callback mặc định |
| `onSaveInstanceState(Bundle)` | Ghi trạng thái UI tạm để hỗ trợ tái tạo | Tab User, query import, URI avatar |
| `setContentView(...)` | Gắn cây View làm nội dung Activity | `binding.getRoot()` |
| `new Intent(context, Target.class)` | Intent tường minh, chỉ rõ đích | Admin mở editor |
| `putExtra/getLongExtra/getStringExtra` | Chuyển dữ liệu nhỏ theo key/kiểu | `book_id`, query; ID mặc định phải kiểm tra |
| `startActivity/finish` | Mở Activity / kết thúc instance hiện tại | Mở chi tiết, Back trong form |
| `addFlags(NEW_TASK | CLEAR_TASK)` | Điều hướng và dọn task theo flags | Navigation khi đổi khu vực xác thực |
| Context | Cửa truy cập tài nguyên, services, preferences, file, DB | Application context cho helper lâu sống; Activity context cho dialog UI |

Mở lần đầu: `onCreate → onStart → onResume`. Rời hẳn thường: `onPause → onStop`; Back/kết thúc có thể tiếp `onDestroy`. Từ stopped quay lại: `onRestart → onStart → onResume`. Không nói mọi lần mở Activity đều tạo instance mới; Intent flags/launch mode và trạng thái có thể thay đổi hành vi.

`Parcelable`: `writeToParcel`, `CREATOR`, constructor đọc Parcel; thứ tự đọc/ghi phải khớp. `Serializable`: Java serialization. BookNest chủ yếu truyền ID sách, không cần nhét cả tệp EPUB vào Intent.

### Project có Receiver/Service/Provider không?

- Main manifest không khai báo Service, Receiver hay ContentProvider tự viết; tác vụ I/O nghiệp vụ dùng ExecutorService.
- **Debug có `DemoCatalogSeedReceiver`**, kế thừa BroadcastReceiver, khai báo ở `app/src/debug/AndroidManifest.xml`, không nằm trong source set release đó.
- Debug receiver nhận action `com.example.librarymanagement.action.SEED_DEMO_CATALOG`; `onReceive()` lọc action, gọi `goAsync()`, đưa seeding sang disk worker, cuối cùng `PendingResult.finish()`. Dùng để nạp catalog mẫu phục vụ phát triển/demo; không phải luồng nhập sách của User. `goAsync()` cho hoàn tất bất đồng bộ trong giới hạn xử lý receiver, không cho chạy vô thời hạn.
- Không kết luận “merged APK không có provider nào” chỉ từ manifest main: thư viện có thể góp manifest. Trong phần avatar, app **dùng** ContentResolver với URI từ provider của hệ thống, không đồng nghĩa tự **xây** ContentProvider.
- Service không tự tạo worker thread; executor không bảo đảm tồn tại sau process death. Muốn công việc nền bền vững cần thiết kế riêng, không chỉ đổi tên Repository thành Service.

Mở code: [Debug receiver](../../app/src/debug/java/com/example/librarymanagement/debug/DemoCatalogSeedReceiver.java), [Debug manifest](../../app/src/debug/AndroidManifest.xml), [Main manifest](../../app/src/main/AndroidManifest.xml).

## 2. Chương 3 — View, layout, widget, sự kiện, Adapter

| Phương thức/thuộc tính | Ý nghĩa và ví dụ |
|---|---|
| `findViewById(R.id...)` | Tìm View theo ID; project thường dùng ViewBinding thay truy cập thủ công |
| `Binding.inflate(...)/getRoot()` | Dựng layout và lấy View gốc; `viewBinding=true` bật trong Gradle |
| `setText/getText().toString()` | Ghi chữ lên View / lấy text nhập; TextInputEditText vẫn cần validate ở nghiệp vụ |
| `setOnClickListener()` | Đăng ký xử lý khi View được nhấn; không chạy chức năng ngay lúc đăng ký |
| `setVisibility(VISIBLE/GONE/INVISIBLE)` | Hiện / ẩn không giữ chỗ / ẩn vẫn giữ chỗ |
| `setEnabled(false)` | Vô hiệu tương tác tạm thời, ví dụ tránh nhấn lưu liên tục |
| `isChecked/setChecked` | Đọc/đặt trạng thái CheckBox/Switch/RadioButton |
| `setOnCheckedChangeListener` | Nhận thay đổi lựa chọn; programmatic setChecked cũng có thể kích hoạt khi listener đã gắn |
| `addTextChangedListener` | Theo dõi input qua TextWatcher: before/on/afterTextChanged |
| `setOnEditorActionListener` | Xử lý nút Search/Done trên bàn phím mềm |
| `setOnSeekBarChangeListener` | Theo dõi thanh chỉnh, dùng `fromUser` phân biệt thay đổi do người dùng |
| `Toast.makeText(...).show()` | Hiện thông báo ngắn; không quên show |
| `MaterialAlertDialogBuilder` | Thư viện Material dựng dialog; setTitle/message/positive/negative/show, multi-choice thể loại |
| `PopupMenu.inflate/setOnMenuItemClickListener/show` | Menu theo item, phân biệt thao tác bằng getItemId |
| `setImageResource()` | Gán icon tài nguyên; ảnh URL qua Glide |
| `getString(R.string..., args)` | Lấy chuỗi tài nguyên và định dạng, giúp nhất quán tiếng Việt |

Layout cần nhớ: LinearLayout xếp một chiều; RelativeLayout dựa trên ID/vị trí tương đối; FrameLayout hỗ trợ chứa/xếp chồng; ConstraintLayout dựa ràng buộc ngang/dọc. `dp` cho kích thước bố trí, `sp` cho chữ; padding bên trong, margin bên ngoài. `gravity` căn nội dung, `layout_gravity` đề nghị vị trí View theo cha hỗ trợ. `@+id` tạo ID, `@id` tham chiếu.

RecyclerView: `setLayoutManager`, `setAdapter`, `onCreateViewHolder`, `onBindViewHolder`, `getItemCount`, `notifyDataSetChanged`, `notifyItemChanged`, `notifyItemRangeInserted`, `getItemViewType`, `addOnScrollListener`. Học đầy đủ trong [02](02-recyclerview-step-by-step.md).

Drawable: shape làm nền/viền/bo góc; selector chọn theo state như pressed/checked/enabled. Trạng thái Drawable không thay thế `is_published` hay reading_status trong DB.

## 3. Fragment — vòng đời View và transaction

| Phương thức | Ý nghĩa |
|---|---|
| `setArguments/getArguments` | Truyền/đọc Bundle cấu hình Fragment; Discover nhận query và category |
| `onAttach/onCreate` | Gắn host / khởi tạo dữ liệu không phụ thuộc View |
| `onCreateView` | Inflate và trả View gốc, không dùng setContentView như Activity |
| `onViewCreated` | Callback khi View đã dựng, có thể gắn xử lý UI tại đây |
| `onDestroyView` | Cây View bị hủy, dọn binding/listener gắn với View nếu cần |
| `onDetach` | Fragment tách khỏi host |
| `requireActivity/requireContext` | Lấy host/context, yêu cầu đang gắn hợp lệ; không gọi tùy tiện sau detach |
| `isAdded()` và binding null | Kiểm tra trước callback UI; isAdded một mình không đủ đảm bảo View còn |
| `getSupportFragmentManager/beginTransaction` | Quản lý và bắt đầu nhóm thay đổi Fragment |
| `add/replace/remove/commit` | Thêm/thay/gỡ/gửi transaction; commit không phải transaction SQLite |
| `addToBackStack` | Ghi giao dịch để đảo lại khi Back; replace không tự tạo lịch sử |

Slide có `onActivityCreated()` là API cũ/deprecated của AndroidX; không coi đây là phương thức cần thêm mới trong mọi Fragment. Fragment có thể còn trong khi View đã bị hủy và tạo lại.

## 4. Storage và SharedPreferences

| Phương thức | Cần nhớ |
|---|---|
| `getSharedPreferences(name, MODE_PRIVATE)` | Mở file key-value riêng của app |
| `edit().putBoolean/putLong/putString/putFloat` | Chuẩn bị ghi giá trị đúng kiểu |
| `getBoolean/getLong/getString/getFloat(key, default)` | Đọc giá trị hoặc mặc định; slide ghi put cho thao tác đọc là nhầm |
| `apply/commit` | apply cập nhật bộ nhớ và ghi đĩa bất đồng bộ; commit đồng bộ, trả boolean |
| `remove/clear` | Xóa một key / toàn bộ preferences của file đó, không xóa SQLite |
| `openFileOutput/openFileInput` | Mở stream file nội bộ; MODE_PRIVATE/APPEND theo mục đích |
| `getCacheDir()` | Thư mục cache riêng, hệ thống/người dùng có thể xóa |
| `new FileOutputStream(file)/write` | Cách ReaderContentRepository ghi cache EPUB; không gọi trực tiếp openFileOutput |
| `close` / try-with-resources | Giải phóng stream, kể cả khi có lỗi |

Project: preferences giữ session/tùy chọn/email ghi nhớ; SQLite giữ catalog, user, favorites/library/progress; file cache giữ EPUB. Mốc 1 MB trong slide không phải giới hạn cứng chung cho mọi cache EPUB hiện tại. External storage không chỉ là thẻ SD; permission/path trong slide cũ không áp nguyên xi cho mọi Android mới.

## 5. SQLite — nhóm API bắt buộc nhớ

`SQLiteOpenHelper` quản lý tạo/mở/version. `SQLiteDatabase` thao tác DB. `ContentValues` chứa giá trị cột khi insert/update. `Cursor` duyệt result set. `getReadableDatabase/getWritableDatabase` mở DB theo nhu cầu. `onCreate` tạo schema lần đầu, `onUpgrade` migration version tăng; `onOpen` là callback mở DB, không bắt buộc app override. Chi tiết ở [06](06-sqlite-defense.md).

## 6. JSON/Volley trong slide và Retrofit trong project

- JSON object `{}` có key là chuỗi nháy kép; array `[]` giữ thứ tự. Value có string/number/boolean/object/array/null; không phải value nào cũng bọc nháy kép. Không có function/undefined hay dấu phẩy cuối.
- Slide: `Volley.newRequestQueue(context)` → tạo `JsonArrayRequest`/request phù hợp → `RequestQueue.add(request)` → `onResponse/onErrorResponse` → duyệt JSONArray/JSONObject, tạo model và cập nhật Adapter.
- `getJSONObject(i)`, `getString(key)`, `length()` và xử lý JSONException là các thao tác JSON cần hiểu.
- BookNest: Retrofit interface `@GET/@Query/@Path`; Gson converter ánh xạ response thành DTO; gọi `execute()` trên worker và callback tự điều phối qua main executor. Không trình bày app hiện dùng Volley.
- `INTERNET` và `ACCESS_NETWORK_STATE` khai báo manifest; không phải runtime permission cần hộp thoại. Trạng thái kết nối không đảm bảo server đáp ứng.
- GET lấy dữ liệu; POST thường tạo/xử lý; PUT thường thay thế tài nguyên đích; DELETE yêu cầu xóa. CRUD catalog BookNest là SQLite, không gửi các thao tác đó lên Gutendex.

## 7. Phương thức cho các tình huống UI nâng cao trong project

| Hàm | Tác dụng |
|---|---|
| `Handler(Looper.getMainLooper()).post()` | Đưa Runnable vào hàng đợi main thread |
| `postDelayed/removeCallbacks` | Hẹn/hủy việc chờ; không tự tạo thread và không làm mạng chạy nền |
| `registerForActivityResult/OpenDocument/launch` | Mở bộ chọn tài liệu/ảnh và nhận Uri qua callback |
| `getContentResolver().takePersistableUriPermission` | Yêu cầu giữ quyền URI lâu dài nếu provider/grant hỗ trợ |
| `WebView.loadDataWithBaseURL` | Nạp XHTML và gốc để phân giải tài nguyên tương đối |
| `WebViewClient.shouldInterceptRequest` | App cung cấp/chặn response cho tài nguyên Reader |
| `onPageFinished` | Trang đã tải, hỗ trợ tiếp tục khôi phục vị trí |
| `setOnScrollChangeListener/scrollTo` | Nghe cuộn / chuyển vị trí cuộn để đọc tiếp |

## Tài liệu đối chiếu

- Bài giảng thầy: chương 2 trang PDF 5–30; chương 3 trang 7–81; Fragment trang 5–13; Storage trang 5–29; SQLite trang 5–32; Network trang 4–21.
- [RecyclerView](https://developer.android.com/develop/ui/views/layout/recyclerview), [ViewBinding](https://developer.android.com/topic/libraries/view-binding), [SQLite](https://developer.android.com/training/data-storage/sqlite), [Services](https://developer.android.com/develop/background-work/services), [Broadcasts](https://developer.android.com/develop/background-work/background-tasks/broadcasts), [SharedPreferences](https://developer.android.com/training/data-storage/shared-preferences), [Storage](https://developer.android.com/training/data-storage/app-specific).
