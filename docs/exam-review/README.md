# Ôn vấn đáp BookNest — từ lý thuyết đến nút bấm

Tài liệu học bằng tiếng Việt, đối chiếu source hiện tại ngày 16/12/2026. Mục tiêu là **nhìn màn hình → kể được luồng → chỉ đúng lớp/hàm → giải thích vì sao làm vậy**. Các bước là cách trình bày logic; không có nghĩa mỗi bước luôn nằm ở một thread hoặc một file riêng.

## Đọc theo thứ tự này

**Nếu nhận phần Admin và không được mở code khi trả lời:** đọc trước [09 — Ôn Admin không nhìn code](09-admin-without-code.md). Bài này có thứ tự lý thuyết cần học, mẫu nói từng chức năng, từ khóa phương thức và lượt luyện nói 75 phút.

| Thời gian gợi ý | Tài liệu | Phải nói được sau khi đọc |
|---|---|---|
| 5 phút | [01 — Bản đồ thành phần](01-component-map.md) | UI, Repository, DAO, model, DTO, domain khác nhau |
| 20 phút | [02 — Tạo RecyclerView từng bước](02-recyclerview-step-by-step.md) | Từ ListView nâng cao sang Adapter/ViewHolder/LayoutManager |
| 20 phút | [03 — Remote và SQLite lên giao diện](03-data-to-screen.md) | Kể riêng hai luồng, cả chiều yêu cầu và chiều kết quả |
| 25 phút | [04 — Lần theo chức năng và nút bấm](04-feature-walkthroughs.md) | Thêm sách, xuất bản, tìm kiếm, yêu thích, đọc và các mục cài đặt |
| 15 phút | [05 — Phương thức và kiến thức bài giảng](05-android-methods.md) | Tên hàm Android quan trọng và điều kiện sử dụng |
| 15 phút | [06 — SQLite trong project](06-sqlite-defense.md) | Helper, CRUD, Cursor, khóa, transaction, migration |
| 15 phút | [07 — Thi thử và câu hỏi đào sâu](07-oral-drill.md) | Trả lời ngắn, không nhầm DTO/model hoặc Service/thread |
| Khi cần chỉ code | [08 — Chỉ mục mã nguồn](08-source-index.md) | Tìm file, dòng khai báo phương thức và listener |

Nếu còn 30 phút: đọc 01; mục “Bài nói 60 giây” của 02; hai sơ đồ của 03; phần thêm sách của 04; bảng hàm của 06; rồi nói thành tiếng 5 câu ở 07.

## Cách trả lời khi thầy chỉ một nút

1. **Giao diện:** nút/View nào, trong Activity hay Fragment nào?
2. **Sự kiện:** `setOnClickListener()` gọi hàm nào của màn hình?
3. **Nghiệp vụ:** Repository kiểm tra quyền, input và điều kiện gì?
4. **Nguồn:** DAO/SQLite, API/DTO, SharedPreferences hay file?
5. **Kết quả:** callback về main thread; cập nhật View trực tiếp hay Adapter?
6. **Lỗi:** không hợp lệ, rỗng, mất mạng hoặc màn hình đã bị hủy thì sao?

Mẫu: “Nút ... được gắn listener trong ... . Khi bấm, hàm ... lấy dữ liệu rồi gọi ... . Tầng này kiểm tra ... và dùng ... để đọc/ghi. Kết quả quay về callback, màn hình ... . Nếu lỗi thì ... .”

Không cần kể mọi helper UI trong lần trả lời đầu; nêu 3–5 hàm trụ cột trước, mở code khi được hỏi tiếp.

## Bám sát cách tổ chức bài học, không đoán đề

Các slide chương 2–7 đi theo cấu trúc: khái niệm → thành phần/lớp → các bước thực hiện → phương thức → ví dụ/demo. Đặc biệt chương 3 trình bày ListView nâng cao bằng model, collection, layout dòng và Adapter; chương 6 đi từ helper/schema tới CRUD; chương 7 đi từ JSON tới request và hiển thị kết quả. Bộ tài liệu này dùng cùng cách trình bày để liên hệ RecyclerView và code BookNest. Đây là cách ôn dựa trên cấu trúc slide, không khẳng định biết trước câu hỏi của thầy.

## Nguồn và phạm vi

- Bài giảng: [chương 2](../03Chuong02_TPCoBanAndroid.pdf), [chương 3](../04Chuong03_Layout.pdf), [Fragment](../05Chuong04_1_Fragment.pdf), [Storage](../06Chuong05_Storage_Shared%20Preferences.pdf), [SQLite](../07Chuong06_SQLite.pdf), [Network](../08Chuong07_NetworkConnection.pdf). Không đưa PDF chương 1 vào phần ôn, theo yêu cầu trước đó.
- Đối chiếu trực tiếp `app/src/main/java`, XML layout, Manifest và cấu hình ứng dụng. Nguồn API thực tế đang dùng là **Gutendex**; một số specs cũ nhắc Open Library. Tài liệu ôn mô tả code đang có, không sửa specs hay ứng dụng.
- Đoạn code có ghi “rút gọn” chỉ để giải thích. Tên hàm tự viết không phải API Android. Chỉ mục 08 giúp mở code thật.
- Đọc source không chứng minh app đã chạy đúng mọi trường hợp. Lần làm tài liệu này không build APK, chạy API hay kiểm thử Android.
- Không tự nhận có đồng bộ cloud, xác minh bản quyền độc lập hoặc chạy nền bền vững nếu code chưa cung cấp.

## Quy tắc nói chính xác

**Adapter gắn dữ liệu vào View được tạo từ XML; không ghi dữ liệu vào file XML. DTO chứa dữ liệu trao đổi với API; không tự truyền/chạy luồng. `User.java` là model tài khoản, không phải màn hình User. SQLite giữ dữ liệu; mỗi màn hình phải yêu cầu tải lại khi cần, không tự đồng bộ UI.**
