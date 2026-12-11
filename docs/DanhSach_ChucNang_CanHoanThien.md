# DANH SÁCH CÁC CHỨC NĂNG CẦN HOÀN THIỆN — DỰ ÁN TIU (TiuTracker)

- **Ngày cập nhật gần nhất**: 10/12/2026 (Đã hoàn thiện Đợt 1: P0.1 → P0.6; xem chi tiết tại [BaoCao_HoanThien_Dot1_P0.md](BaoCao_HoanThien_Dot1_P0.md))
- **Phạm vi kiểm tra**: Toàn bộ mã nguồn Android (`Tiu/app/src`), tài nguyên giao diện (`Tiu/app/src/main/res`), cấu hình Firebase (`firestore.rules`, `firestore.indexes.json`, `firebase.json`), tài liệu thiết kế (`Tiu/docs/*`) và bản vẽ giao diện (`Tiu design/*`).
- **Mục tiêu**: Tổng hợp đầy đủ các chức năng còn thiếu, bị gãy luồng, mới dừng ở mức UI tĩnh/stub hoặc chưa khớp thiết kế, phân loại theo mức độ ưu tiên để làm kế hoạch hoàn thiện.

---

## 1. TỔNG QUAN HIỆN TRẠNG

- **Phần đã làm được (Cốt lõi cơ bản)**:
  - Đã dựng xong **Design System Doodle** và hầu hết các màn hình chính: Đăng nhập, Đăng ký, Quên mật khẩu, Onboarding 2 bước, Trang chủ (Lịch + Nhật ký ảnh), Camera/OCR (CameraX + ML Kit `ReceiptAmountParser`), Form Thêm/Sửa/Xóa giao dịch, Tìm kiếm, Ngân sách, Thống kê (Donut Chart), Quản lý danh mục, Tài khoản, Hộp thư & Cài đặt thông báo.
  - Đã kết nối Firebase Auth & Firestore cho các luồng CRUD cơ bản (`Transaction`, `Category`, `Budget`, `Notification`) và có 31 unit test (Domain, Boundary, ViewModel với Fake repo).
- **Khoảng trống lớn nhất hiện nay**:
  - Một số luồng nhìn đã có UI nhưng **chưa nối logic thật hoặc bị gãy luồng giữa các màn hình** (Deep link thông báo, chọn/sửa ảnh hóa đơn, nút Hoàn tác sau khi chụp, 4/5 công tắc cài đặt thông báo, banner cảnh báo ngân sách, lưu ảnh Base64 vào Firestore thay vì Firebase Storage).
  - Một số chức năng có trong thiết kế `Tiu design/` và tài liệu kiến trúc `Tuan3_CSDL_KienTruc.md` nhưng **chưa được triển khai** (Home Screen Widgets, Bạn bè/Lời mời/Chia sẻ sổ thu chi, Giao dịch định kỳ, Thông báo vượt ngân sách tự động, Chỉnh sửa hồ sơ/Xuất dữ liệu/Xóa tài khoản).

---

## 2. P0 — LỖI NGHIÊM TRỌNG / CHỨC NĂNG BỊ GÃY HOẶC CHẶN LUỒNG CHÍNH *(ĐÃ HOÀN THÀNH ĐỢT 1)*

### ~~P0.1. Deep-link từ thông báo nhắc nhở (`OPEN_FROM_NOTIFICATION`) chưa xử lý~~ ✅ Đã hoàn thành Đợt 1
- **Hiện trạng**: `DailyReminderWorker` gắn extra `OPEN_FROM_NOTIFICATION` vào `Intent`, nhưng `MainActivity.handleIntent()` chỉ có `// TODO: Thiết lập DeepLink hoặc điều hướng trực tiếp`. Chạm vào thông báo chỉ mở `homeFragment`.
- **Việc đã làm**: Đã xử lý `EXTRA_OPEN_FROM_NOTIFICATION` và `EXTRA_NOTIFICATION_TARGET` trong `MainActivity.handleIntent()` để mở `cameraFragment` (nhắc hàng ngày) hoặc `budgetFragment` (cảnh báo ngân sách).
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/MainActivity.kt` (`handleIntent`, L68–74)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/worker/DailyReminderWorker.kt` (L48)
  - `Tiu/app/src/main/res/navigation/nav_graph.xml`

### ~~P0.2. Sửa giao dịch có ảnh hóa đơn bị lỗi không hiển thị ảnh xem trước~~ ✅ Đã hoàn thành Đợt 1
- **Hiện trạng cũ**: `TransactionEditorFragment` truyền thẳng `Uri.parse(s.imageUri)` vào Glide nên ảnh Base64 đã lưu không hiển thị khi mở form Sửa.
- **Việc đã làm**: Tạo `ImageView.loadReceiptImage(source)` trong `UiExtensions.kt` hỗ trợ đồng nhất Base64, URL mạng và URI cục bộ, áp dụng vào `TransactionEditorFragment`.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorFragment.kt` (`onViewCreated`, L122–125, L136–138)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/home/HomeFragment.kt` (`showPhoto`, L163–170; `CalendarAdapter.onBindViewHolder`, L248–257)

### ~~P0.3. Nút "Chọn ảnh từ thư viện / chụp ảnh" trong Form Giao dịch làm mất ngữ cảnh đang sửa~~ ✅ Đã hoàn thành Đợt 1
- **Hiện trạng cũ**: `CameraFragment` mở `transactionEditorFragment` mới khiến mất `transactionId` và dữ liệu đang nhập.
- **Việc đã làm**: Thêm chooser 2 nguồn (Thư viện qua `PickVisualMedia` trực tiếp trong form, hoặc Chụp mới qua `CameraFragment` với `ARG_RETURN_RESULT_ONLY`) trả URI qua `SavedStateHandle` và giữ nguyên `draftAmount`/`draftNote` + ngữ cảnh sửa.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorFragment.kt` (`onViewCreated`, L100–102)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/camera/CameraFragment.kt` (`pickMediaLauncher`, L81–89; `takePhoto`, L399–405)
  - `Tiu/app/src/main/res/layout/fragment_transaction_editor.xml` (`btnSelectImage`, L98–108)

### ~~P0.4. Tối ưu nén ảnh Base64 (<150KB) & dọn cache ảnh tạm~~ ✅ Đã hoàn thành Đợt 1 *(Nâng cấp Firebase Storage để sau khi bật Blaze)*
- **Hiện trạng cũ**: Nén ảnh cố định quality 70 và chưa xóa file tạm trong `cacheDir/camera_images`.
- **Việc đã làm**: Nén ảnh lặp xuống `<= 150 KB`, giải phóng Bitmap trong `finally`, và tự động xóa file tạm `cacheDir/camera_images` sau khi upload/hủy/đổi ảnh. (Chưa chuyển sang Firebase Storage theo lựa chọn giữ Base64 của người dùng).
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/di/AppContainer.kt` (L20–30)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorViewModel.kt` (`uploadImageToStorage`, L218–269; import thừa L5–6)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/camera/CameraFragment.kt` (`takePhoto`, L376–405)
  - `Tiu/app/build.gradle.kts` (L57), `Tiu/firebase.json` (L1–6)

### ~~P0.5. 4/5 công tắc Cài đặt thông báo chưa gắn logic & không lưu trạng thái~~ ✅ Đã hoàn thành Đợt 1
- **Hiện trạng cũ**: 4/5 switch chưa có listener và banner quyền luôn báo sẵn sàng.
- **Việc đã làm**: Lưu đủ 5 công tắc vào `ReminderManager` (`SharedPreferences`) + đồng bộ `notifyDaily`/`notifyBudget` lên Firestore `users/{uid}`; cập nhật banner theo quyền hệ thống thực tế kèm mở Cài đặt hệ thống khi bị tắt. (UI sửa `ReminderManager.getReminderText` chưa làm).
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/notification/NotificationFragments.kt` (`NotificationSettingsFragment.onViewCreated`, L79–118)
  - `Tiu/app/src/main/res/layout/fragment_notification_settings.xml` (L70–325)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/worker/ReminderManager.kt` (L49–55)

### ~~P0.6. Hệ thống thông báo vượt ngân sách & lưu lịch sử thông báo tự động~~ ✅ Đã hoàn thành Đợt 1
- **Hiện trạng cũ**: Chưa có trigger cảnh báo ngân sách 80%/100% và `DailyReminderWorker` chưa lưu lịch sử vào `users/{uid}/notifications`.
- **Việc đã làm**: Tạo `BudgetAlertEvaluator` + `BudgetAlertNotifier` (cảnh báo 1 lần/ngưỡng/tháng qua kênh `tiu_budget_alert` + lưu `NotificationRepository`), cập nhật `DailyReminderWorker` kiểm tra cờ bật, cài đặt âm thanh và lưu thông báo vào hộp thư.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/worker/DailyReminderWorker.kt` (L20–80)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/domain/BudgetCalculator.kt` (L9–54)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/data/repository/FirestoreNotificationRepository.kt` (L61–65)

---

## 3. P1 — CHỨC NĂNG CỐT LÕI CHƯA HOÀN THIỆN & MÀN HÌNH THIẾU SO VỚI THIẾT KẾ

### P1.1. Thiếu hoàn toàn Home Screen AppWidgets & màn hình chọn Widget
- **Hiện trạng**: Thiết kế có 3 bản vẽ (`Widget · Chọn tiện ích.png`, `Widget · Màn hình chính.png`, `Widget nhỏ · Chi tiêu hôm nay.png`) nhưng mã nguồn chưa có bất kỳ thành phần Widget nào.
- **Việc cần làm**:
  - Xây dựng `AppWidgetProvider` cho 2 kích cỡ widget ("Chi tiêu hôm nay" và "Ngân sách trong tầm mắt") kèm `res/xml/widget_*_info.xml`, layout widget, `<receiver>` (`APPWIDGET_UPDATE`) trong `AndroidManifest.xml`, và cơ chế cập nhật widget khi thêm/sửa/xóa giao dịch.
  - Tạo màn hình/sheet xem trước và ghim widget trong app nếu cần bám sát `Widget · Chọn tiện ích.png`.
- **Vị trí liên quan**:
  - `Tiu design/Widget · Chọn tiện ích.png`, `Tiu design/Widget · Màn hình chính.png`, `Tiu design/Widget nhỏ · Chi tiêu hôm nay.png`
  - `Tiu/app/src/main/AndroidManifest.xml` (L12–30)

### P1.2. Chức năng Bạn bè, Lời mời kết bạn, Quyền riêng tư & Cập nhật hồ sơ chỉ là giao diện tĩnh
- **Hiện trạng**: `fragment_account.xml` hiển thị cứng `"Riêng tư / Chia sẻ"` và dòng `"Quyền riêng tư / Chỉ mình tôi >"` (không có `android:id`, không có click listener). Không có màn hình Bạn bè / Lời mời (`Tài khoản lời mời.png`), không có màn hình Cập nhật thông tin cá nhân (`Quản lý tài khoản.png`), `UserProfile.privacy` chưa được đọc/ghi, và `FriendshipRepository` chưa tồn tại.
- **Việc cần làm**:
  - Bổ sung `UserRepository` / mở rộng `AuthRepository` (`observeProfile`, `updateProfile`, `deleteAccount`) và `FriendshipRepository` (`FirestoreMapper` cho `Friendship`).
  - Gắn ID và luồng xử lý cho mục Quyền riêng tư (`PRIVATE` / `FRIENDS`), màn hình Bạn bè & Lời mời kết bạn, và màn hình Cập nhật hồ sơ (đổi tên, avatar).
  - Sửa placeholder `"Thành viên từ tháng 6, 2025"` ở `fragment_account.xml` L57 (đang bị ghi đè bằng email thô).
- **Vị trí liên quan**:
  - `Tiu/app/src/main/res/layout/fragment_account.xml` (L51–57, L121–169)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/account/AccountFragment.kt` (L23–58)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/data/model/Entities.kt` (`UserProfile`, `Friendship`)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/data/repository/FirebaseAuthRepository.kt`

### P1.3. Màn hình Ngân sách bị ẩn dòng mức chi/ngày (`textDaily`) và banner cảnh báo (`layoutAlert`)
- **Hiện trạng**: Trong `fragment_budget.xml`, cả `textDaily` (L148) và `layoutAlert` (L52–92) đều đặt `android:visibility="gone"`. `BudgetFragment.kt` có gán chữ cho `textDaily` (L67, L72–75) nhưng **quên không set `View.VISIBLE`**, đồng thời **không bao giờ bind hoặc hiển thị `layoutAlert`** khi đạt `WARNING`/`OVER`. Thẻ `cardTotal` cũng chỉ đổi style khi `OVER`, bỏ qua `WARNING`.
- **Việc cần làm**:
  - Set `b.textDaily.isVisible = true` khi có nội dung hiển thị.
  - Bind `layoutAlert` (`textAlertTitle`, `textAlertBody`, nút đóng `ic_close`) dựa trên trạng thái tổng ngân sách hoặc danh mục đạt `WARNING`/`OVER`.
  - Xử lý trạng thái `WARNING` cho `cardTotal`.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/res/layout/fragment_budget.xml` (L52–92, L143–151)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/budget/BudgetFragment.kt` (L60–84)

### P1.4. Màn hình Thống kê (`StatsViewModel`) truy vấn sai múi giờ (UTC thay vì giờ địa phương) & thiếu xử lý lỗi
- **Hiện trạng**: `StatsViewModel` tính `today` theo `DateUtils.zone` (`Asia/Ho_Chi_Minh`), nhưng khi chuyển `start`/`end` sang epoch millis (L51–52) lại dùng `ZoneOffset.UTC`, làm lệch ranh giới ngày/tuần/tháng 7 tiếng so với `Home` và `Budget`. Ngoài ra `StatsViewModel.state` không có `.catch` và `StatsUiState` thiếu `loading`/`error`.
- **Việc cần làm**:
  - Dùng `DateUtils.startOfDay(start)` và `DateUtils.endOfDay(end)` (theo `DateUtils.zone`) nhất quán với toàn app.
  - Thêm `loading`/`error` vào `StatsUiState`, bọc `.catch` trên Flow và hiển thị trạng thái lỗi/loading trong `StatsFragment`.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/stats/StatsViewModel.kt` (`state`, L26–58)

### P1.5. Hộp thư thông báo: Click vào item đang là `TODO`, chưa có đánh dấu từng tin / xóa / deep link
- **Hiện trạng**: `NotificationFragment` có `// TODO: Xử lý click item nếu cần...` ở callback click item. `NotificationRepository` đã có sẵn `markAsRead(id)` và `deleteNotification(id)` nhưng `NotificationViewModel` chưa expose 2 hàm này.
- **Việc cần làm**:
  - Thêm `markAsRead(id)` và `deleteNotification(id)` trong `NotificationViewModel`.
  - Khi bấm item thông báo: đánh dấu đã đọc (`markAsRead`) và điều hướng theo `actionUrl` (ví dụ sang Ngân sách, Bạn bè hoặc Thêm giao dịch).
  - Bổ sung thao tác xóa từng thông báo (swipe hoặc menu/icon) và đồng bộ 2 model thông báo đang bị tách đôi (`Notification` vs `AppNotification`).
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/notification/NotificationFragments.kt` (L44–46)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/notification/NotificationViewModel.kt` (L15–55)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/data/model/Notification.kt` & `Entities.kt` (`AppNotification`, L72–80)

### P1.6. Banner "Đã lưu" & nút "Hoàn tác" (Undo) trên màn hình Camera đang là stub
- **Hiện trạng**: `fragment_camera.xml` có `layoutSavedToast` (khớp `Main đã lưu.png`), nhưng `CameraFragment` không bao giờ hiển thị banner này sau khi lưu giao dịch, và `btnUndo` chỉ ẩn banner rồi hiện Toast `"Đã hoàn tác giao dịch"` mà không xóa giao dịch trong Firestore.
- **Việc cần làm**:
  - Truyền kết quả vừa lưu từ `TransactionEditorFragment` (qua `SavedStateHandle`/Fragment Result) về `CameraFragment` để bật `layoutSavedToast` kèm số tiền, danh mục và `lastSavedTxId`.
  - Khi bấm `btnUndo`, gọi `TransactionRepository.delete(lastSavedTxId)` (có xử lý lỗi) thay vì Toast giả.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/camera/CameraFragment.kt` (L191–195)
  - `Tiu/app/src/main/res/layout/fragment_camera.xml` (`layoutSavedToast`, L225–280)

### P1.7. Tìm kiếm (`SearchFragment`) chỉ tìm được trong tháng hiện tại, thiếu bộ lọc & không cho xóa
- **Hiện trạng**: `SearchViewModel` chỉ `observeMonth(YearMonth.from(today()))` nên mọi giao dịch tháng trước không tìm thấy được. Không có chip lọc (Chi tiêu/Thu nhập, danh mục, khoảng thời gian, có ảnh hóa đơn). `SearchFragment` chặn `onLongClick` (`/* Ẩn nút xoá trong kết quả tìm kiếm */`) và `SearchViewModel` thiếu `.catch`.
- **Việc cần làm**:
  - Bổ sung `observeAll()` / `observeRange(...)` có phân trang hoặc bộ lọc thời gian (Tháng này / Tháng trước / Tất cả) trong `TransactionRepository` và `SearchViewModel`.
  - Thêm filter theo loại giao dịch, danh mục và xử lý lỗi `.catch`.
  - Hỗ trợ xóa (kèm dialog xác nhận) hoặc mở form Sửa đầy đủ từ kết quả tìm kiếm.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/home/SearchViewModel.kt` (`searchResults`, L25–52)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/home/SearchFragment.kt` (L30–77)

### P1.8. Trang chủ (`HomeFragment`): Bỏ qua loading/error, đếm nhầm Thu nhập vào "khoản chi", thiếu danh sách giao dịch & lịch sử đã xóa
- **Hiện trạng**:
  - `HomeFragment` không render `s.loading` và `s.error`.
  - Dòng phụ đề đếm `s.items.count { it is HomeItem.Row }` (gồm cả `INCOME`) rồi hiển thị `"$count khoản chi · ..."`. Lịch cũng chỉ tô màu/chấm theo `expenseByDate`, bỏ qua ngày chỉ có `INCOME`.
  - `HomeAdapter` và `HomeViewModel.delete()` hiện thành code chết trên `HomeFragment` vì trang chủ chỉ có lưới lịch mà chưa có danh sách giao dịch bên dưới lịch (như mockup `Lịch đã xóa.png`), cũng chưa có toast hoàn tác khi xóa hay thùng rác khôi phục.
- **Việc cần làm**:
  - Tách riêng số khoản chi (`EXPENSE`) và khoản thu (`INCOME`) trên phụ đề + đánh dấu ngày có thu nhập trên lịch.
  - Hiển thị loading/error state trên `HomeFragment`.
  - Thêm danh sách giao dịch bên dưới lịch (hoặc bottom sheet theo ngày) + toast `"Hoàn tác"` khi xóa giao dịch.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/home/HomeFragment.kt` (L86–122, `CalendarAdapter.onBindViewHolder` L239–284)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/home/HomeViewModel.kt` (L34–91)

### P1.9. Luồng xin quyền thông báo chạy trước Onboarding Bước 2 & Onboarding không lên lịch/hủy lịch đúng cách
- **Hiện trạng**: `MainActivity.onCreate()` gọi `checkNotificationPermissionAndSchedule()` ngay khi mở app, khiến popup hệ thống `POST_NOTIFICATIONS` bật lên ngay ở `OnboardingStep1Fragment` (chưa tới `NotificationOnboardingFragment`). Ngoài ra, ở bước 2, `btnEnableNotification` chỉ lưu preference chứ không gọi `ReminderManager.scheduleReminder()`, còn `linkSkip` chỉ set `enabled = false` chứ không gọi `ReminderManager.cancelReminder()`.
- **Việc cần làm**:
  - Không xin quyền hệ thống ở `MainActivity` khi người dùng chưa đăng nhập / chưa qua onboarding; chỉ xin quyền tại `NotificationOnboardingFragment` hoặc khi vào màn hình chính sau đăng nhập.
  - Gọi `ReminderManager.scheduleReminder(requireContext())` khi bật và `ReminderManager.cancelReminder(requireContext())` khi bỏ qua ở `NotificationOnboardingFragment`.
  - Lưu cờ `onboarding_completed` để người dùng đã từng dùng app khi đăng xuất quay lại `loginFragment` thay vì phải xem lại Onboarding.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/MainActivity.kt` (L48–51, L59, L84–98)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/auth/NotificationOnboardingFragment.kt` (L49–65)

### P1.10. Lỗi đồng bộ Firestore, thiếu phân trang, bất nhất `FirestoreNotificationRepository` & `firestore.rules` / `firestore.indexes.json`
- **Hiện trạng**:
  - `FirestoreNotificationRepository`: dùng `IllegalStateException` thay vì `NotSignedInException` (làm hỏng mapping thông báo lỗi ở `UiExtensions.toUserMessage`), ghi `timestamp` dạng `Long` thay vì Firestore `Timestamp`, không dùng `awaitOrQueued()` khi ghi offline, và `markAllAsRead` tải toàn bộ collection thay vì lọc `whereEqualTo("isRead", false)`.
  - `FirestoreCategoryRepository.update()`: gọi `.get().await()` không có timeout offline và giới hạn cập nhật tối đa `MAX_BATCH - 1` (499) giao dịch, làm dữ liệu cũ bị lệch `categoryName`.
  - Thiếu `.limit()` / phân trang ở các query `observeMonth`, `observeRange`, `observeNotifications`.
  - `firestore.rules`: kiểm tra `d.note.size() <= 200` và `d.name.size() <= 30` theo **UTF-8 bytes** trong khi client đếm `Char` (tiếng Việt có dấu dễ vượt 200 bytes và bị `PERMISSION_DENIED`); `validBudget` thiếu chặn trên `1_000_000_000`; `users/{uid}` đặt `allow delete: if false` chặn tính năng xóa tài khoản; `notifications` và `users` thiếu schema validation.
  - `firestore.indexes.json`: 3 composite index khai báo sẵn hiện không khớp query nào trong code.
  - `ReminderManager.scheduleReminder()` dùng `ExistingPeriodicWorkPolicy.UPDATE` mỗi lần mở app, làm dịch `initialDelay` và thời điểm chạy nhắc nhở hàng ngày.
- **Việc cần làm**:
  - Chuẩn hóa `FirestoreNotificationRepository` (dùng `NotSignedInException`, `awaitOrQueued()`, `Timestamp` hoặc mapper thống nhất, query unread + chia chunk batch 500).
  - Thêm timeout / chia batch nhiều đợt cho `FirestoreCategoryRepository.update()`, thêm `.limit()` hợp lý cho thông báo/tìm kiếm, cấu hình `PersistentCacheSettings` rõ ràng.
  - Đồng bộ `firestore.rules` (UTF-8 / validation / quyền xóa tài khoản) và dọn hoặc bổ sung index đúng với query thực tế.
  - Sửa `MainActivity` chỉ schedule `WorkManager` khi chưa schedule hoặc khi đổi giờ (`KEEP` thay vì `UPDATE` mỗi lần khởi động), tạo notification channel trong `TiuApp.onCreate()`.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/data/repository/FirestoreNotificationRepository.kt` (L12–66)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/data/repository/FirestoreRepositories.kt` (L56–116, L151–155)
  - `Tiu/firestore.rules` (L12–70), `Tiu/firestore.indexes.json` (L1–29)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/worker/ReminderManager.kt` (L57–83)

---

## 4. P2 — CHỨC NĂNG MỞ RỘNG & CẢI THIỆN UX/UI THEO TIU DESIGN

### P2.1. Giao dịch định kỳ (Recurring Transactions)
- **Hiện trạng**: Đã có entity `RecurringTransaction`, `FirestorePaths.recurring`, `Transaction.recurringId` và mô tả trong `Tuan3_CSDL_KienTruc.md`, nhưng chưa có Repository, Worker tự sinh giao dịch định kỳ, màn hình quản lý hay nút lặp lại trong form giao dịch.
- **Việc cần làm**: Tạo `RecurringRepository`, UI thiết lập lặp lại (Hàng tuần / Hàng tháng) trong `TransactionEditorFragment` hoặc mục quản lý riêng trong Tài khoản, và Worker chạy định kỳ để tạo giao dịch mới.
- **Vị trí liên quan**: `Tiu/docs/Tuan3_CSDL_KienTruc.md` (L89–98, L150), `Tiu/app/src/main/java/vn/edu/dut/tiu/data/model/Entities.kt` (L83–91), `Tiu/app/src/main/java/vn/edu/dut/tiu/data/remote/FirestorePaths.kt` (L16)

### P2.2. Nâng cấp Trải nghiệm Camera & OCR (`CameraFragment` & `ReceiptAmountParser`)
- **Hiện trạng**:
  - `tvInstructionSubtitle` ghi `"Chạm để lấy nét"` nhưng `viewFinder` chưa gắn touch-to-focus (`FocusMeteringAction`).
  - `badgeScanning` luôn bị ẩn (`GONE`), chưa bật khi đang quét OCR; `tabOcr` và `tabPhoto` hiển thị tiêu đề hướng dẫn giống hệt nhau; `isOcrMode` không được lưu qua `savedInstanceState`.
  - Khi người dùng từ chối quyền Camera vĩnh viễn chỉ hiện Toast, không có UI dẫn vào Cài đặt.
  - `ReceiptAmountParser`: regex lookbehind `(?<![\d.,:/])` làm trượt chuỗi không có khoảng trắng sau dấu hai chấm như `"Tổng:125.000"`; `amounts()` giới hạn `< 1_000_000_000`; thiếu từ khóa loại trừ `"giam gia"`, `"chiet khau"`, `"thoi lai"`, `"khach tra"`; fallback `.maxOrNull()` có thể chọn nhầm năm/số nhà 4–6 chữ số khi không có số lớn hơn.
  - Trên `TransactionEditorFragment`: `chipOcrAuto` không có listener; nếu `inputAmount` đã có chữ thì kết quả OCR bị bỏ qua; `ocrText` không được hiển thị để đối chiếu.
- **Việc cần làm**: Gắn `FocusMeteringAction` khi chạm `viewFinder`, hiển thị `badgeScanning` trong lúc nhận diện, lưu `isOcrMode`, thêm màn/dialog mở Settings khi mất quyền Camera, và cải thiện regex + bộ từ khóa của `ReceiptAmountParser`.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/camera/CameraFragment.kt` (L75–136, L198–263)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/domain/ReceiptAmountParser.kt` (L17–80)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorFragment.kt` (L141–161)

### P2.3. Lỗi & Thiếu sót trên Nhật ký ảnh, Lịch Trang chủ và Form Giao dịch
- **Hiện trạng**:
  - `item_day_calendar.xml` L47 đặt `app:tint="@color/tiu_ink"` lên `imgPhoto`, làm ảnh chụp hóa đơn trong chế độ "Nhật ký ảnh" bị tô đen một màu thay vì hiển thị ảnh màu như `Nhật ký ảnh.png`.
  - `fragment_home.xml` thiếu màn hình trạng thái trống `"Tháng này còn trống / Chụp ngay"` (`Lịch trống.png`), nút `btnNextMonth` chỉ giảm `alpha = 0.3f` mà không set `isEnabled = false`, tab `isPhotoMode` bị reset về Lịch khi back về, mỗi ngày chỉ giữ 1 ảnh (chưa có badge nhiều ảnh / vuốt xem), `showPhoto` chưa có nút Sửa/Xóa nhanh, và bấm ngày trống chưa mở form thêm giao dịch với ngày đó.
  - `TransactionEditorFragment`: chiều cao BottomSheet bị khóa cứng `0.5f * heightPixels`; `DateValidatorPointBackward.now()` dùng UTC nên từ 00:00–07:00 sáng giờ VN không chọn được "Hôm nay"; chưa có bộ chọn giờ (`LocalTime.now()` bị ép); đổi qua lại Chi tiêu/Thu nhập làm mất `selectedCategoryId` cũ; `delete()` thiếu guard `if (s.isSaving) return`; dialog xóa luôn ghi `"Khoản chi..."` kể cả với khoản thu.
  - `MoneyFormat.parse` lọc bỏ ký tự nên `"-50.000"` biến thành `50000`, `"12a34"` thành `1234`, và số vượt `Long.MAX_VALUE` báo lỗi `"Nhập số tiền"` thay vì báo vượt giới hạn.
- **Việc cần làm**: Xóa `app:tint` khỏi `imgPhoto`, thêm empty state `Lịch trống.png`, sửa `DateValidator` theo timezone local, nâng chiều cao/behavior BottomSheet editor, sửa `MoneyFormat.parse` & dialog xóa theo loại giao dịch.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/res/layout/item_day_calendar.xml` (L38–47)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/home/HomeFragment.kt` (L62–187)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorFragment.kt` (L49–58, L193–209)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/util/MoneyFormat.kt` (L8–29)

### P2.4. Thống kê (`StatsFragment`) thiếu tương tác biểu đồ, drill-down & đổi kỳ
- **Hiện trạng**: `DonutChartView` là biểu đồ tĩnh (chưa chạm để highlight lát cắt hay animation), dòng legend không hiện số tiền từng danh mục và không bấm để xem giao dịch thuộc danh mục đó, chưa có nút `<` / `>` xem tuần/tháng/năm trước, chưa có biểu đồ/thống kê cho Thu nhập, `fragment_stats.xml` dùng mô tả tĩnh thay vì so sánh `%` với tháng trước (`thống kê.png`), và `totalText` tự format `"%.2ftr"` bằng `Locale.US` thay vì `MoneyFormat`.
- **Việc cần làm**: Thêm touch/highlight cho `DonutChartView`, bấm vào danh mục để mở danh sách giao dịch lọc theo danh mục/kỳ, thêm điều hướng kỳ trước/sau và tính % tăng/giảm so với kỳ trước.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/stats/DonutChartView.kt` (L13–96)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/stats/StatsFragment.kt` (L41–134)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/stats/StatsViewModel.kt` (L60–130)

### P2.5. Ngân sách & Danh mục: Thiếu chấm đỏ BottomNav, xem tháng khác, chọn màu/emoji & guard xóa danh mục
- **Hiện trạng**:
  - `MainActivity` chưa gắn badge chấm đỏ (`getOrCreateBadge`) lên tab Ngân sách khi có ngân sách đạt `WARNING`/`OVER` như `Ngân sách cảnh báo.png`.
  - `BudgetViewModel` chưa có hàm/UI chuyển tháng (`setMonth`), chưa có empty/loading state, `BudgetProgress` xếp `spent == limit` (100% đúng hạn mức) vào `WARNING` thay vì `OVER`/đạt ngưỡng.
  - `CategoryFragment` / `CategoryViewModel`: chưa có bộ chọn màu (`Category.colorHex` bỏ trống), `inputIcon` là `EditText` thô giới hạn `maxLength="4"` (cắt cụt emoji ghép), không chặn xóa danh mục mặc định (`isDefault`), xóa danh mục không kiểm tra/dọn `Budget` đang trỏ tới nó (để lại `"(Danh mục đã xóa)"`), và `save()` đóng dialog trước khi ghi Firestore xong.
- **Việc cần làm**: Thêm badge cảnh báo ở `MainActivity`, bổ sung chuyển tháng ở Ngân sách, thêm emoji/color picker + kiểm tra `Budget` khi xóa danh mục.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/MainActivity.kt` (L53–57)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/budget/BudgetViewModel.kt` (L48–94)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/category/CategoryFragment.kt` & `CategoryViewModel.kt` (L42–77)

### P2.6. Tài khoản & Xác thực: Thiếu Export dữ liệu, Xóa tài khoản, Đổi mật khẩu & chi tiết UI Auth lỗi/thành công
- **Hiện trạng**:
  - `AccountFragment` thiếu: xuất dữ liệu CSV/JSON, đổi mật khẩu, xóa tài khoản, và hủy `ReminderManager` khi đăng xuất (`btnLogout` không cancel lịch nhắc).
  - `AuthViewModel` thiếu guard chống double-tap khi `loading == true` và `validatePassword` cho phép nhập 6 dấu cách.
  - UI Auth so với thiết kế `2b`, `3b`, `4b`: Đăng ký thiếu thanh độ mạnh mật khẩu; Đăng nhập thiếu bộ đếm số lần sai; Quên mật khẩu thiếu email bị che (`an***@email.com`), nút `"Mở ứng dụng email"`, đếm ngược `"Gửi lại sau 0:45"`, vẫn để thừa `linkBackToLogin` ở màn thành công và chưa gọi `vm.consumeSuccess()`.
- **Việc cần làm**: Bổ sung xuất CSV, xóa tài khoản, hủy reminder khi logout, hoàn thiện UI/validation cho 3 màn Auth và thêm `AuthStateListener` trong `MainActivity`.
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/account/AccountFragment.kt` (L49–55)
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/auth/AuthFragments.kt` (L65–73) & `AuthViewModel.kt` (L26–73)

---

## 5. P3 — KỸ THUẬT, DỌN DẸP MÃ NGUỒN, BẢO MẬT & TESTING (TECH DEBT)

### P3.1. Dọn dẹp code thừa & lỗi nhỏ trên XML/View
- **Hiện trạng**:
  - `PlaceholderFragment.kt`, `fragment_placeholder.xml`, 4 chuỗi `placeholder_*` trong `strings.xml`, và `OnboardingFragment.kt` + `fragment_onboarding.xml` không còn được dùng trong `nav_graph.xml`.
  - `fragment_search.xml` L60 tham chiếu `tools:listitem="@layout/item_home_row"` không tồn tại.
  - `UiExtensions.kt` (`LayoutTopBarBinding.setup`, L81–104): `retryWhen` lặp vô hạn mỗi 5 giây ngay cả khi đã đăng xuất (`NotSignedInException` / `PERMISSION_DENIED`), và avatar viết tắt chỉ bind 1 lần.
  - `fragment_login.xml`, `fragment_register.xml`, `fragment_forgot_password.xml` thiếu nút ẩn/hiện mật khẩu và `imeOptions`.
  - `BaoCao_DanhGia_GiaoDien_TiuDesign.md` ghi mức tương đồng ~95% nhưng chưa liệt kê các phần chưa làm (Widget, Bạn bè/Lời mời, Định kỳ, Push lock-screen).
- **Vị trí liên quan**:
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/common/PlaceholderFragment.kt`
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/auth/OnboardingFragment.kt`
  - `Tiu/app/src/main/java/vn/edu/dut/tiu/ui/common/UiExtensions.kt` (L81–104)
  - `Tiu/app/src/main/res/layout/fragment_search.xml` (L60)

### P3.2. Cấu hình Build & Thiếu hụt Kiểm thử (Testing Coverage)
- **Hiện trạng**:
  - `app/build.gradle.kts`: bản `release` đang để `isMinifyEnabled = false`.
  - Hiện tại `app/src/test` chỉ có 31 `@Test` (`DomainTest.kt`, `Week5BoundaryTest.kt`, `ViewModelTest.kt`). (Lưu ý: không chạy được `./gradlew testDebugUnitTest` trong môi trường sandbox do `.gradle` nằm ngoài workspace).
  - **0 test** trong `androidTest/` (UI tests, WorkManager, Firestore Emulator/Rules).
  - **0 unit test** cho: `FirestoreMapper`, `FirestoreRepositories`, `FirebaseAuthRepository`, `FirestoreNotificationRepository`, `DailyReminderWorker`, `ReminderManager`, `DateUtils`, `StatsViewModel`, `NotificationViewModel`, `TransactionEditorViewModel.performOcr()`.
- **Việc cần làm**: Bật R8 (`isMinifyEnabled = true`) + kiểm tra ProGuard cho release, bổ sung unit test cho `StatsViewModel`, `NotificationViewModel`, `FirestoreMapper`, `DateUtils`, và các edge-case mới của `ReceiptAmountParser` / `MoneyFormat`.
- **Vị trí liên quan**:
  - `Tiu/app/build.gradle.kts` (L20–23)
  - `Tiu/app/src/test/java/vn/edu/dut/tiu/`

---

## 6. ĐỀ XUẤT LỘ TRÌNH ƯU TIÊN THỰC HIỆN (ROADMAP)

1. **Đợt 1 — Vá luồng cốt lõi bị gãy (P0)**:
   - Sửa chọn ảnh / hiển thị ảnh Base64 khi sửa giao dịch (`TransactionEditorFragment`, `CameraFragment`).
   - Chuyển lưu ảnh hóa đơn sang **Firebase Storage** + viết `storage.rules` + dọn file cache.
   - Nối 4 công tắc cài đặt thông báo + kiểm tra quyền thông báo hệ thống + kích hoạt cảnh báo vượt ngân sách (80% / 100%) + xử lý deep link `OPEN_FROM_NOTIFICATION`.
2. **Đợt 2 — Hoàn thiện các màn hình chính còn thiếu logic (P1)**:
   - Bật `textDaily` & `layoutAlert` trong `BudgetFragment`, thêm badge chấm đỏ trên BottomNav.
   - Sửa timezone UTC trong `StatsViewModel`, thêm loading/error states cho `Home`/`Stats`/`Search`.
   - Hoàn thiện click/xóa thông báo, mở rộng tìm kiếm nhiều tháng + bộ lọc, sửa luồng xin quyền ở Onboarding bước 2.
   - Đồng bộ `FirestoreNotificationRepository`, `firestore.rules` (UTF-8 / delete account / validation), `firestore.indexes.json` và `ReminderManager`.
3. **Đợt 3 — Tính năng mở rộng & Tiện ích theo Tiu Design (P1–P2)**:
   - Sửa lỗi tint ảnh trên `item_day_calendar.xml`, bổ sung `Lịch trống.png`, danh sách giao dịch dưới lịch và toast `Hoàn tác` trên Camera/Home.
   - Hoàn thiện Bạn bè / Lời mời / Quyền riêng tư, Cập nhật hồ sơ, Xuất CSV, Xóa tài khoản.
   - Phát triển Home Screen Widgets (`AppWidgetProvider`) và Giao dịch định kỳ (`RecurringTransaction`).
4. **Đợt 4 — Đánh bóng & Kiểm thử (P2–P3)**:
   - Touch-to-focus Camera, tương tác `DonutChartView` + drill-down Thống kê, cải thiện `ReceiptAmountParser`.
   - Xóa `PlaceholderFragment`/`OnboardingFragment` thừa, bật R8 release và viết bổ sung unit test.
