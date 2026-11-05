# 02 — Screen specification and navigation

All visible text below is **Vietnamese**; English names are implementation identifiers only.

## Public / session
| Screen | Suggested class | Main UI and behavior |
|---|---|---|
| Splash/route | SplashActivity | Check session and role; route to Admin, User or Login |
| Login | LoginActivity | Email, Mật khẩu, Đăng nhập, Đăng ký; validation, errors |
| Register | RegisterActivity | Họ và tên, Email, Mật khẩu, Xác nhận mật khẩu, Tạo tài khoản |
| Password change | ChangePasswordActivity | Authenticated password change; also supports legacy accounts that still require a password change |

## Admin (separate admin shell, NOT User's bottom tabs)
| Screen | Suggested class/fragment | Main UI and behavior |
|---|---|---|
| Admin dashboard | AdminDashboardFragment | KPI cards, quick actions |
| Manage books | AdminBooksFragment | Local drafts/published list, search, edit, hide, delete |
| Gutendex search | ImportBooksFragment | Query, results, paging, Gutenberg detail/format preview, rights confirmation and import |
| Book editor | BookEditorActivity | Metadata, categories, rights review, reading link, publish switch |
| Categories | AdminCategoriesFragment | Add/edit/delete categories |
| Admin account | AdminAccountFragment | Account, password change, logout |

## User (EXACTLY four bottom tabs)
| Tab | Suggested fragment | Content |
|---|---|---|
| Trang chủ | HomeFragment | Greeting, search shortcut, latest published, continue reading, personal library shortcut |
| Khám phá | DiscoverFragment | Published book search, category chips, sort, grid/list toggle |
| Yêu thích | FavoritesFragment | User favorites only; remove/open detail |
| Cài đặt | SettingsFragment | Profile, Thư viện của tôi, chế độ tối, logout |

## User secondary screens
- `BookDetailActivity`: cover, title, author, description, categories, publication/reading status; actions **Yêu thích**, **Thêm vào thư viện**, **Đọc sách** when eligible.
- `MyLibraryActivity`: list only current user's saved books, reading statuses, remove and resume actions.
- `ReaderActivity`: download/validate/cache EPUB, render its spine XHTML with packaged CSS/images, provide previous/next chapter and table-of-contents navigation, font-size control, dark/light background, progress persistence and return navigation.

## UX rules
- No Admin controls in User navigation. Admin and User cannot navigate into the other's screens via back stack after logout; clear navigation task on role switch.
- Login has no Admin setup action or role selector. Admin and User submit credentials through the same form and are routed by the role stored in SQLite.
- Confirm destructive actions. Empty states: “Chưa có sách”, “Chưa có sách yêu thích”, “Thư viện của bạn đang trống”.
- Network failure: “Không thể kết nối. Vui lòng thử lại.” Reading unavailable: “Sách này chưa hỗ trợ đọc trong ứng dụng.”
- Screen layouts must handle small phones, loading states, rotation/state restoration where practical, and accessibility content descriptions.
