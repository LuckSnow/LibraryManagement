# Luyện vấn đáp: nói trước, đọc gợi ý sau

## 1. Bài mở đầu 45 giây

> “Dạ, BookNest là ứng dụng Android Java và XML quản lý sách, có Admin quản lý danh mục và User khám phá, lưu yêu thích, quản lý thư viện và đọc EPUB. Dữ liệu chính lưu SQLite trên một thiết bị. Màn hình gọi Repository kiểm tra nghiệp vụ và quyền; DAO thực hiện truy vấn; kết quả về UI để cập nhật View hoặc Adapter. Nguồn Gutendex phục vụ nhập sách của Admin qua Retrofit và Gson. EPUB được cache nội bộ, epub4j phân tích và WebView hiển thị; tiến độ lưu theo user và sách.”

## 2. Năm câu thi thử liên tiếp

Mỗi câu dành tối đa 2 phút. Tự chấm bốn tiêu chí: định nghĩa đúng, kể đúng luồng, nhớ hàm chính, nêu được lỗi/giới hạn. Đây là cách tự ôn, không dự đoán điểm thi.

1. Từ một ListView nâng cao trong bài học, em tạo RecyclerView thế nào? Ba hàm Adapter làm gì?
2. Một sách trong SQLite đi đến TextView trên item bằng những bước nào? Cursor có đi vào Adapter không?
3. Thầy bấm trái tim trên lưới. Em chỉ listener, Repository, DAO và cách đổi icon.
4. Thầy tìm Gutendex, cuộn rồi nhập sách. JSON/DTO khác Book model ở đâu? Khi nào SQLite được ghi?
5. Thầy thoát Reader rồi mở lại. Tệp và vị trí đọc lưu ở đâu? Mất cache thì sao?

Sau lượt đầu, mở [02](02-recyclerview-step-by-step.md), [03](03-data-to-screen.md) và [04](04-feature-walkthroughs.md) để đối chiếu. Câu ngập ngừng cần nói lại bằng lời của mình, không chỉ đọc một lần.

## 3. Câu hỏi xoáy và ý trả lời ngắn

| Câu hỏi | Ý chính |
|---|---|
| ViewHolder có phải một Book? | Không. Holder giữ View/binding; Book giữ dữ liệu. Holder có thể được bind cho nhiều sách qua các lần cuộn. |
| Sao cần cả onCreateViewHolder và onBindViewHolder? | Tạo View và gắn dữ liệu là hai nhiệm vụ; tái dùng holder giúp không inflate lại mỗi lần bind. |
| Ai gọi các callback Adapter? | RecyclerView gọi khi cần; UI không tự lặp gọi mọi hàm cho mọi record. |
| submit có phải API Android? | Không, là hàm Adapter tự viết để đổi collection và notify; không tự SELECT. |
| notifyDataSetChanged có tự lấy dữ liệu mới từ DB? | Không, phải thay dataset hoặc tải lại rồi thông báo. |
| Tại sao không cập nhật TextView từ worker? | View cần thao tác trên main thread; AppExecutors main dùng Handler/Looper. |
| Handler.postDelayed có làm query chạy nền? | Không. Nó hẹn Runnable trên Looper tương ứng; query trong Runnable vẫn phải được Repository đưa sang worker. |
| DTO làm gì? | Chứa dữ liệu theo cấu trúc API, được Gson tạo từ JSON; object không tự điều phối hay truyền dữ liệu. |
| Tại sao User.java không nhận sách từ Admin? | Nó là model tài khoản; màn hình User gọi Repository đọc chung SQLite. |
| Thêm sách xong User có thấy ngay? | Cần published và màn hình nạp/cập nhật danh sách. Không có tự push tới mọi màn hình/thiết bị. |
| Có ảnh URL thì SQL đã lưu file ảnh chưa? | Chưa. SQLite lưu URL; Glide tải/cache ảnh riêng. |
| Tìm kiếm trên User có cần Internet? | Metadata catalog tìm trong SQLite; ảnh có thể cần mạng/cache. Tìm nguồn Gutendex là luồng Admin khác. |
| Có cần Service để gọi API? | Không bắt buộc. Code dùng executor cho tác vụ theo thao tác UI; Service không tự tạo worker và executor không bảo đảm sống sau process death. |
| Project có BroadcastReceiver không? | Có receiver seed demo trong debug; main nghiệp vụ không tự khai báo receiver. Nói theo source set, không phủ nhận tuyệt đối. |
| Có dùng ContentProvider? | Không thấy Provider tự triển khai trong main source. Chọn avatar dùng ContentResolver/URI từ provider bên ngoài. Thư viện có thể thêm component ở merged manifest. |
| Tại sao dùng getCacheDir thay openFileOutput? | Cùng vận dụng ghi file nội bộ, nhưng EPUB là dữ liệu tạm; code tạo FileOutputStream trực tiếp theo file cache. |
| Xóa cache trong cài đặt mất EPUB không? | Nút hiện tại dọn JSON gợi ý và cache ảnh Glide, không dọn thư mục EPUB. Hệ điều hành xóa cache toàn app có thể làm EPUB mất. |
| EPUB là ZIP thì WebView đọc ZIP à? | Không. epub4j phân tích gói/spine; WebView hiển thị XHTML và tài nguyên được phục vụ từ document. |
| APPROVED có chứng minh đã xác minh bản quyền? | Không. Import hiện tự gán khi có nguồn EPUB phù hợp; đây là hạn chế, cần bước xác nhận độc lập nếu hoàn thiện. |
| Thay font có làm sai vị trí? | Layout reflow thay đổi chiều cao; app lưu/khôi phục bằng tỷ lệ cuộn và chương, không giữ một số pixel tuyệt đối cho mọi font. |
| Percent có chính xác theo số chữ không? | Không. Code lấy chỉ số chương cộng tỷ lệ cuộn rồi chia số chương; chương có trọng số bằng nhau. |
| Đặt status FINISHED thì có chứng minh đã đọc hết? | Không. User có thể đổi status; mốc tự động khi lưu progress là >=99,5%; đây là trạng thái app, không chứng nhận người dùng đọc hiểu. |
| onDestroy có luôn chạy khi app bị kill? | Không. Lưu dữ liệu quan trọng trước đó; Reader còn debounce/onStop nhưng vẫn không được hứa không bao giờ mất cập nhật cuối. |
| Kiểm tra binding null đã đủ chống response cũ? | Chống đụng View hủy; query cũ cần generation/cancel riêng. SearchActivity và GutendexImportActivity có generation. |
| Quên mật khẩu có OTP không? | Không. Luồng reset hiện tra email User và đặt password mới, chưa có chứng minh sở hữu tài khoản độc lập; cần trình bày là hạn chế bảo mật. |

## 4. Khi thầy yêu cầu “mở code chứng minh”

1. Tìm `android:id` trong XML hoặc trường binding của nút.
2. Tìm chỗ `setOnClickListener`/listener tương ứng trong Activity, Fragment hoặc ViewHolder.
3. Đi vào hàm handler tự viết, đọc input và lời gọi Repository.
4. Tìm Guard/validate và executor để biết ai kiểm tra, việc chạy ở đâu.
5. Đi vào DAO/API/preferences/file tương ứng.
6. Quay lại callback để chỉ đúng `submit/replace`, `setText`, notify hoặc điều hướng.

Ví dụ đường đi ngắn nhất cho thêm sách:

```text
AdminBooksActivity.addBookButton
 → openEditor(0L)
 → BookEditorActivity.saveButton / save()
 → BookRepository.saveManualBook()
 → BookDao.saveWithCategories()
 → callback Toast + finish
```

Ví dụ cho Khám phá:

```text
DiscoverFragment.search()
 → LibraryRepository.discover()
 → BookDao.searchPublishedBooks()
 → DaoMappers.book(Cursor)
 → callback / bookAdapter.submit()
 → BookGridAdapter.onBindViewHolder() / BookHolder.bind()
```

## 5. Tự chuẩn bị phần việc cá nhân

Điền bằng sự thật của mình:

- Tôi phụ trách màn hình/chức năng nào?
- Ba hàm chính tôi giải thích được là gì?
- Tôi từng gặp lỗi gì, nguyên nhân và cách sửa?
- Tôi có minh chứng đã chạy nào? Thiết bị/phiên bản nào?
- Nếu có thêm thời gian, tôi sửa hạn chế nào trước và vì sao?

Không nhận đã kiểm thử mọi luồng/mọi Android chỉ vì bảng báo cáo đánh “Đạt”. Không dùng tên kiến trúc/thư viện để thay cho giải thích luồng thật.
