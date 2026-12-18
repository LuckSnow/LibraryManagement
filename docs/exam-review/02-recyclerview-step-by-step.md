# Tạo RecyclerView: từ ListView nâng cao đến code BookNest

## 1. Liên hệ đúng bài giảng chương 3

Slide chương 3, trang PDF 54–67: khai báo ListView → tạo model/ArrayList → thiết kế layout dòng → tạo Adapter → setAdapter → cập nhật collection và notify. RecyclerView vẫn cần các thành phần tương tự, nhưng tách rõ **tạo ViewHolder**, **bind dữ liệu** và **bố trí bằng LayoutManager**.

| ListView nâng cao trong slide | RecyclerView trong project |
|---|---|
| `ListView` trong XML | `RecyclerView` trong XML |
| Model `City`/`Student` | Model `Book`; remote Admin dùng `GutendexBookDto` |
| `ArrayList<Model>` | `List<Book>` bên trong Adapter |
| Layout cho một dòng | `item_book_grid.xml` |
| `BaseAdapter` | `RecyclerView.Adapter<BookHolder>` |
| `getCount()` | `getItemCount()` |
| `getView()` vừa tạo/tái dùng vừa bind | `onCreateViewHolder()` và `onBindViewHolder()` tách riêng |
| `convertView`, tag và holder tự tổ chức | RecyclerView quản lý tái sử dụng ViewHolder |
| Danh sách dọc của ListView | `LayoutManager` chọn dọc/ngang/lưới |
| `setOnItemClickListener()` ở ListView | Project gắn click vào root/nút trong holder và chuyển sự kiện qua interface |
| `notifyDataSetChanged()` | Có thể dùng tương tự; hoặc notify đúng item/range |

Không nói ListView hoàn toàn không tái sử dụng View; slide có thể dùng `convertView`/ViewHolder để tối ưu.

## 2. Ví dụ xuyên suốt: lưới sách ở Khám phá

Mở cùng lúc bốn file:

- [fragment_discover.xml](../../app/src/main/res/layout/fragment_discover.xml): layout cả màn hình, có `book_grid`.
- [item_book_grid.xml](../../app/src/main/res/layout/item_book_grid.xml): layout một cuốn sách.
- [DiscoverFragment.java](../../app/src/main/java/com/example/librarymanagement/ui/user/DiscoverFragment.java): cấu hình danh sách, lấy dữ liệu và xử lý sự kiện.
- [BookGridAdapter.java](../../app/src/main/java/com/example/librarymanagement/ui/user/BookGridAdapter.java): giữ collection, tạo holder, bind từng sách.

## Bước 0 — Bật công cụ cần thiết trong module app

Project đã có `implementation(libs.recyclerview)` và `buildFeatures { viewBinding = true }` trong [app/build.gradle.kts](../../app/build.gradle.kts). Dependency cung cấp RecyclerView; ViewBinding sinh lớp binding từ XML khi build. Không cần tự viết lớp ItemBookGridBinding.

## Bước 1 — Có dữ liệu dạng đối tượng

`Book` chứa `id`, `title`, `author`, `coverUrl` và các trạng thái khác. Adapter giữ `List<Book> books` và `Set<Long> favoriteIds`.

**Nói:** “Một item đại diện cho một Book; danh sách Book là nguồn dữ liệu, tập ID yêu thích giúp chọn icon tương ứng.”

`position` là vị trí trong danh sách hiện tại, không phải `book.id` trong SQLite.

## Bước 2 — Khai báo vùng RecyclerView trong layout màn hình

`fragment_discover.xml` có RecyclerView cho sách và một RecyclerView khác cho thể loại. Mỗi vùng được cấu hình Adapter/LayoutManager riêng.

Ví dụ cấu trúc rút gọn, không sao chép toàn bộ ràng buộc của XML thật:

```xml
<androidx.recyclerview.widget.RecyclerView
    android:id="@+id/book_grid"
    android:layout_width="match_parent"
    android:layout_height="match_parent" />
```

RecyclerView là vùng chứa các item, không phải bản thân một dòng sách.

## Bước 3 — Thiết kế XML cho một item

`item_book_grid.xml` định nghĩa ảnh bìa, tiêu đề, tác giả, nút yêu thích và tag ấn bản. Layout này là **khuôn tạo cây View cho từng item**, không chứa sẵn toàn bộ sách từ DB.

ViewBinding sinh `ItemBookGridBinding`, cho truy cập như `binding.bookTitle` thay vì gọi `findViewById()` từng lần. Binding không tự SELECT SQL hay parse JSON.

## Bước 4 — Tạo ViewHolder giữ các View của item

Code trụ cột trong Adapter:

```java
final class BookHolder extends RecyclerView.ViewHolder {
    private final ItemBookGridBinding binding;

    BookHolder(ItemBookGridBinding binding) {
        super(binding.getRoot());
        this.binding = binding;
    }
}
```

`super(binding.getRoot())` cung cấp View gốc của item cho lớp ViewHolder. Holder giữ binding để dùng lại các tham chiếu View khi bind sách khác.

**ViewHolder giữ View; model Book giữ dữ liệu.** Đây là hai đối tượng khác nhau.

## Bước 5 — Adapter kế thừa RecyclerView.Adapter và override ba hàm

Khai báo thực tế:

```java
final class BookGridAdapter
        extends RecyclerView.Adapter<BookGridAdapter.BookHolder> {
    // Dataset, listener và các phương thức ở bên trong.
}
```

Generic `BookHolder` cho biết loại ViewHolder mà Adapter tạo và bind.

### 5a. `onCreateViewHolder(parent, viewType)` — tạo khi cần holder mới

```java
return new BookHolder(ItemBookGridBinding.inflate(
        LayoutInflater.from(parent.getContext()), parent, false));
```

- `LayoutInflater`: tạo cây View từ XML.
- `parent`: RecyclerView cha, giúp inflate có ngữ cảnh layout phù hợp.
- `false`: chưa gắn View vào cha ngay; RecyclerView quản lý việc gắn.
- Chưa chọn sách cụ thể ở bước này.

### 5b. `onBindViewHolder(holder, position)` — gắn dữ liệu của item

```java
holder.bind(books.get(position));
```

Trong `BookHolder.bind(Book book)`:

```java
binding.bookTitle.setText(book.title);
binding.bookAuthor.setText(book.author);
```

Ảnh bìa được nạp bằng Glide: `with(...).load(book.coverUrl).placeholder(...).error(...).centerCrop().into(...)`.

Các tag được `setVisibility(...)`, icon yêu thích được `setImageResource(...)`. Cần gán lại cả trạng thái hiện và ẩn khi bind vì holder có thể từng hiển thị sách khác.

### 5c. `getItemCount()` — số phần tử Adapter có

```java
return books.size();
```

Không trả số View đang nhìn thấy; đó là số item trong dataset của Adapter này. Riêng Gutendex Adapter có footer thì có thể cộng thêm một item.

RecyclerView gọi ba hàm theo nhu cầu, không phải Activity phải gọi tuần tự cả ba cho mọi sách. Tái sử dụng có thể chỉ cần bind holder cũ mà không tạo holder mới.

## Bước 6 — Tạo Adapter và gắn LayoutManager trên màn hình

Trong `DiscoverFragment.onCreateView()`:

```java
bookAdapter = new BookGridAdapter(this);
binding.bookGrid.setLayoutManager(new GridLayoutManager(
        requireContext(), UiUtils.bookGridSpanCount(requireContext())));
binding.bookGrid.setAdapter(bookAdapter);
```

`this` là Fragment thực hiện interface listener của Adapter. `UiUtils.bookGridSpanCount()` là hàm project chọn số cột, không phải API Android.

Thể loại dùng:

```java
new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
```

- `LinearLayoutManager`: danh sách một chiều, ngang hoặc dọc.
- `GridLayoutManager`: lưới với số cột/nhịp cấu hình.
- `setLayoutManager()`: quyết định bố trí item.
- `setAdapter()`: nối RecyclerView với nguồn cấp View/dữ liệu.

## Bước 7 — Yêu cầu dữ liệu từ Repository

`DiscoverFragment.search()` gọi `LibraryRepository.discover(query, selectedCategoryId, callback)`.

Repository kiểm tra User, truy vấn sách đã xuất bản qua DAO, lấy ID yêu thích theo User và danh sách thể loại. Kết quả về callback trên main thread. Chi tiết đường SQLite nằm ở [03](03-data-to-screen.md).

## Bước 8 — Cấp danh sách cho Adapter rồi báo thay đổi

Trong callback:

```java
bookAdapter.submit(result.value.books, result.value.favoriteIds);
```

`BookGridAdapter.submit()` tự viết:

```java
books.clear();
if (values != null) books.addAll(values);
favoriteIds.clear();
if (favorites != null) favoriteIds.addAll(favorites);
notifyDataSetChanged();
```

Thứ tự quan trọng: **đổi dataset trước → notify sau**. `notifyDataSetChanged()` không tự truy vấn database. RecyclerView nhận thông báo rồi bind lại các item cần hiển thị; không nhất thiết tạo lại tất cả holder.

Không nhầm `submit()` này với `ListAdapter.submitList()`: code hiện tại kế thừa `RecyclerView.Adapter`, dùng collection thủ công và notify, chưa phải DiffUtil/ListAdapter.

## Bước 9 — Gắn click item và nút trong item

Trong holder:

```java
binding.getRoot().setOnClickListener(view -> listener.onOpenBook(book));
binding.favoriteButton.setOnClickListener(view -> listener.onToggleFavorite(book));
```

Interface `Listener` khai báo hai sự kiện. Fragment thực hiện hai hàm tương ứng:

1. `onOpenBook(book)` → host Activity mở chi tiết bằng `book.id`.
2. `onToggleFavorite(book)` → `LibraryRepository.toggleFavorite()` → DAO ghi/xóa liên kết → callback → `bookAdapter.setFavorite()` → `notifyItemChanged(index)`.

Adapter báo “người dùng bấm sách này”; Fragment/Repository quyết định hành động. Không nhét SQL vào `onBindViewHolder()`.

## Bước 10 — Loading, empty, error và vòng đời

`showLoading()` điều khiển ProgressBar. Callback kiểm tra `!isAdded() || binding == null` để tránh cập nhật View đã bị hủy; rỗng hiện empty state; thất bại hiện error và nút retry. `onDestroyView()` đặt `binding = null`.

Chỉ kiểm tra vòng đời chưa giải quyết mọi kết quả cũ trả muộn; các màn search của project còn dùng generation để loại callback không còn đúng lượt.

## 3. Bài nói 60 giây

> “Dạ, RecyclerView vẫn có model, danh sách dữ liệu, layout item và Adapter giống nguyên lý ListView nâng cao. Nhóm khai báo RecyclerView trong XML màn hình và thiết kế XML cho một cuốn sách. Adapter kế thừa RecyclerView.Adapter, dùng ViewHolder giữ các View. onCreateViewHolder inflate layout khi cần holder mới; onBindViewHolder lấy Book ở position rồi setText, tải ảnh và cập nhật trạng thái; getItemCount trả số item. Fragment gắn LayoutManager để chọn kiểu lưới và gắn Adapter. Sau khi Repository trả danh sách từ SQLite, Fragment gọi submit để cập nhật collection rồi notify. Bấm item được chuyển qua listener về Fragment để điều hướng hoặc gọi nghiệp vụ.”

## 4. Thầy hỏi tiếp thì trả lời

- **Vì sao ảnh/chữ bị lẫn khi cuộn?** Có thể bind thiếu trạng thái của holder tái sử dụng; phải cập nhật cả nhánh true và false, ảnh lỗi/placeholder phù hợp.
- **Có dữ liệu nhưng không thấy?** Kiểm tra RecyclerView kích thước/visibility, LayoutManager, Adapter, `getItemCount`, dataset, notify và callback có thành công không.
- **Làm sao cuộn ngang?** Dùng `LinearLayoutManager(..., HORIZONTAL, false)`.
- **Một dòng đổi thì làm gì?** Đổi dữ liệu/trạng thái tương ứng rồi `notifyItemChanged(index)`; thay toàn bộ dataset đang dùng `notifyDataSetChanged()`.
- **Ai gọi bind?** RecyclerView gọi `onBindViewHolder`; Adapter gọi `holder.bind()` tự viết để tổ chức code.

Đối chiếu nền tảng: [Android RecyclerView](https://developer.android.com/develop/ui/views/layout/recyclerview), [ViewBinding](https://developer.android.com/topic/libraries/view-binding). Chương 3 slide tập trung ListView/GridView; phần RecyclerView là liên hệ từ code project và tài liệu chính thức.
