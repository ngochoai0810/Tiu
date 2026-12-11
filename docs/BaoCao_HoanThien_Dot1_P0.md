# BÁO CÁO HOÀN THIỆN ĐỢT 1 (NHÓM P0) — TIU TRACKER

- **Ngày thực hiện**: 10/12/2026
- **Phạm vi**: Hoàn thiện 6 hạng mục P0 (P0.1 → P0.6) theo phương án đã thống nhất với người dùng.

---

## 1. TỔNG HỢP CHỨC NĂNG ĐÃ HOÀN THÀNH & VỊ TRÍ FILE/HÀM

### 1.1. Deep-link từ thông báo đẩy (P0.1)
- **Mục tiêu & Lý do thiết kế**: Khi người dùng chạm vào thông báo nhắc nhở hàng ngày hoặc cảnh báo ngân sách, app mở thẳng đúng màn hình liên quan thay vì dừng ở `homeFragment`. Dùng `Intent` extra (`EXTRA_OPEN_FROM_NOTIFICATION`, `EXTRA_NOTIFICATION_TARGET`) kết hợp `navOptions(launchSingleTop, popUpTo, restoreState)` để không làm hỏng back-stack Bottom Navigation.
- **File & Hàm đã chỉnh sửa**:
  - `app/src/main/java/vn/edu/dut/tiu/ui/MainActivity.kt`:
    - `onNewIntent(intent: Intent?)` (cập nhật `setIntent(intent)` trước khi xử lý)
    - `handleIntent(intent: Intent?)` (đọc `EXTRA_NOTIFICATION_TARGET` và điều hướng tới `R.id.cameraFragment` hoặc `R.id.budgetFragment`)
    - `companion object` (khai báo `EXTRA_OPEN_FROM_NOTIFICATION`, `EXTRA_NOTIFICATION_TARGET`, `TARGET_CAMERA`, `TARGET_BUDGET`)

### 1.2. Hiển thị ảnh Base64/URL/URI khi sửa giao dịch & nén gọn ảnh + dọn cache (P0.2 & P0.4)
- **Mục tiêu & Lý do thiết kế**: Giữ tương thích Firestore Spark plan (lưu Base64) nhưng nén ảnh vòng lặp từ chất lượng 70 xuống tối đa 30 để giữ dung lượng ảnh dưới 150 KB, tránh chạm giới hạn 1 MiB của document Firestore; tách helper `loadReceiptImage` để decode đồng nhất cả `data:image/...`, `https://`, và `content://`/`file://`; tự động xóa file ảnh tạm trong `cacheDir/camera_images` sau khi nén xong, khi đổi/xóa ảnh hoặc khi hủy form (`onCleared`).
- **File & Hàm đã chỉnh sửa**:
  - `app/src/main/java/vn/edu/dut/tiu/ui/common/UiExtensions.kt`:
    - `ImageView.loadReceiptImage(source: String?)`
  - `app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorViewModel.kt`:
    - `uploadImageToStorage(uriString: String)` (nén mục tiêu `<= 150_000` bytes, giải phóng Bitmap trong `finally`, dọn file tạm)
    - `setImage(uri: String?, isOcrMode: Boolean)` (dọn file tạm cũ nếu thay/xóa ảnh)
    - `onCleared()`, `isOwnedTempCameraUri(uriString: String)`, `cleanupTempFileIfOwned(uriString: String?)`
    - Xóa import thừa `FirebaseAuth`, `FirebaseStorage`
  - `app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorFragment.kt`:
    - `onViewCreated` (dùng `b.imagePreview.loadReceiptImage(s.imageUri)` thay cho `Glide.load(Uri.parse(...))`)

### 1.3. Luồng chọn 2 nguồn ảnh trong Form Giao dịch giữ nguyên ngữ cảnh đang sửa/nhập (P0.3)
- **Mục tiêu & Lý do thiết kế**: Tránh mở một `TransactionEditorFragment` mới đè lên dialog đang mở làm mất `transactionId` và dữ liệu đang gõ. Bấm `btnSelectImage` nay mở hộp thoại chọn `"Chọn từ thư viện"` (gọi `PickVisualMedia` ngay trong form) hoặc `"Chụp ảnh mới"` (mở `CameraFragment` ở chế độ `ARG_RETURN_RESULT_ONLY`, lưu nháp `draftAmount`/`draftNote` vào ViewModel, rồi trả URI qua `SavedStateHandle` của `previousBackStackEntry`).
- **File & Hàm đã chỉnh sửa**:
  - `app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorFragment.kt`:
    - `pickMediaLauncher` (`ActivityResultContracts.PickVisualMedia`)
    - `onViewCreated` (khôi phục `draftAmount`/`draftNote`, lắng nghe `savedStateHandle.getLiveData<String>(KEY_PICKED_IMAGE_URI)`)
    - `showImageSourceChooser(b: FragmentTransactionEditorBinding)`
    - `companion object` (`KEY_PICKED_IMAGE_URI`, `KEY_PICKED_IMAGE_OCR`)
  - `app/src/main/java/vn/edu/dut/tiu/ui/camera/CameraFragment.kt`:
    - `deliverImage(uriString: String, ocrMode: Boolean)` (trả kết quả về `previousBackStackEntry?.savedStateHandle` khi `ARG_RETURN_RESULT_ONLY = true`)
    - `pickMediaLauncher` & `takePhoto` (`onImageSaved`)
    - `companion object` (`ARG_RETURN_RESULT_ONLY`)

### 1.4. Hoàn thiện 5 công tắc Cài đặt thông báo & Banner kiểm tra quyền hệ thống (P0.5)
- **Mục tiêu & Lý do thiết kế**: Lưu toàn bộ 5 tùy chọn (`switchDaily`, `switchBudget`, `switchWeekly`, `switchSocial`, `switchSound`) vào `ReminderManager` (`SharedPreferences`) và đồng bộ `notifyDaily`/`notifyBudget` lên Firestore `users/{uid}` theo chế độ merge; tạo sẵn 2 NotificationChannel trong `TiuApp.onCreate()`; kiểm tra quyền thông báo hệ thống thực tế trong `onViewCreated` và `onResume` để hiển thị banner cảnh báo và cho phép chạm mở Cài đặt hệ thống khi thông báo đang tắt.
- **File & Hàm đã chỉnh sửa / tạo mới**:
  - `app/src/main/java/vn/edu/dut/tiu/worker/ReminderManager.kt`:
    - `isBudgetAlertEnabled`/`setBudgetAlertEnabled`, `isWeeklySummaryEnabled`/`setWeeklySummaryEnabled`, `isSocialNotificationEnabled`/`setSocialNotificationEnabled`, `isSoundEnabled`/`setSoundEnabled`
    - `getSentBudgetAlertKeys`, `markBudgetAlertSent`
    - `areSystemNotificationsEnabled(context: Context)`
    - `ensureNotificationChannels(context: Context)` (`CHANNEL_DAILY_REMINDER`, `CHANNEL_BUDGET_ALERT`)
  - `app/src/main/java/vn/edu/dut/tiu/TiuApp.kt`:
    - Thêm `applicationScope` (`CoroutineScope(SupervisorJob() + Dispatchers.IO)`) và gọi `ReminderManager.ensureNotificationChannels(this)` trong `onCreate()`
  - `app/src/main/java/vn/edu/dut/tiu/data/repository/Repositories.kt` & `FirebaseAuthRepository.kt`:
    - Thêm `updateNotificationPreferences(notifyDaily: Boolean, notifyBudget: Boolean)`
  - `app/src/main/res/layout/fragment_notification_settings.xml`:
    - Thêm ID `cardPermissionBanner`, `textBannerIcon`, `textBannerTitle`, `textBannerSubtitle`
  - `app/src/main/java/vn/edu/dut/tiu/ui/notification/NotificationFragments.kt`:
    - `NotificationSettingsFragment.onViewCreated`, `onResume`, `syncNotificationPreferences`, `updatePermissionBanner`

### 1.5. Cảnh báo ngân sách tự động (80% & 100%) & Lưu lịch sử thông báo (P0.6)
- **Mục tiêu & Lý do thiết kế**: Tách phần tính toán ngưỡng cảnh báo vào lớp thuần Kotlin `BudgetAlertEvaluator` để test trực tiếp trên JVM; tạo `BudgetAlertNotifier` chạy nền sau khi lưu khoản chi (`EXPENSE`) để kiểm tra ngân sách tổng và ngân sách danh mục trong tháng, chỉ gửi 1 lần cho mỗi cặp `(tháng, phạm vi, mức 80% / 100%)`, đồng thời lưu vào `users/{uid}/notifications` và bắn thông báo cục bộ trỏ về `budgetFragment`. Cập nhật `DailyReminderWorker` để kiểm tra cờ bật/tắt, tôn trọng cài đặt âm thanh và lưu bản ghi nhắc nhở vào `users/{uid}/notifications`.
- **File & Hàm đã tạo mới / chỉnh sửa**:
  - **Tạo mới** `app/src/main/java/vn/edu/dut/tiu/domain/BudgetAlertEvaluator.kt` (`evaluate`)
  - **Tạo mới** `app/src/main/java/vn/edu/dut/tiu/worker/BudgetAlertNotifier.kt` (`checkAndNotify`, `showLocalNotification`)
  - `app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorViewModel.kt` (tham số tùy chọn `onExpenseSaved`, gọi trong `save()`)
  - `app/src/main/java/vn/edu/dut/tiu/ui/transaction/TransactionEditorFragment.kt` (truyền callback `onExpenseSaved` kích hoạt `BudgetAlertNotifier.checkAndNotify`)
  - `app/src/main/java/vn/edu/dut/tiu/worker/DailyReminderWorker.kt` (`doWork`, `persistReminderNotification`, `showNotification`)
  - **Tạo mới** `app/src/test/java/vn/edu/dut/tiu/domain/BudgetAlertEvaluatorTest.kt` (4 unit test cho `BudgetAlertEvaluator`)

---

## 2. KIỂM THỬ & GHI CHÚ MÔI TRƯỜNG

### 2.1. Lỗi phát hiện & đã sửa trong lượt kiểm thử
1. **Lỗi biên dịch** — `BudgetAlertEvaluator.kt`: gọi `BudgetCalculator.progress(...)` không tồn tại → đổi sang `BudgetProgress(limit, spent)`.
2. **Lỗi biên dịch** — `TransactionEditorFragment.kt`: dùng `savedStateHandle.get(...)` nullable trong lambda → bỏ hẳn cơ chế `SavedStateHandle` (xem mục 3).
3. **Lỗi logic P0.3** — Navigation Component tự động pop mọi destination `<dialog>` khi điều hướng sang destination dạng fragment. Vì vậy khi bấm "Chụp ảnh mới", dialog Editor bị đóng, ViewModel bị huỷ, và `previousBackStackEntry` là Home → ảnh trả về sai chỗ.
   - **Cách sửa**: Editor đóng gói bản nháp (`transactionId`, số tiền, ghi chú, loại, danh mục, ngày) vào arguments khi mở Camera (`TransactionEditorFragment.buildDraftArguments`). Camera mở lại Editor kèm bản nháp + ảnh và gỡ chính nó khỏi back stack (`CameraFragment.deliverImage` + `popUpTo(cameraFragment, inclusive)`); bấm Back ở Camera cũng mở lại Editor với bản nháp. Editor áp bản nháp qua `TransactionEditorViewModel.applyDraft(type, categoryId, dateMillis)`, bản nháp được ưu tiên hơn dữ liệu gốc dù giao dịch cũ tải xong trước hay sau.
4. Tách an toàn Bitmap trong `uploadImageToStorage` (dùng `val decoded/scaled` + `use {}` cho InputStream).

### 2.2. Kết quả unit test (`.\gradlew.bat testDebugUnitTest`)
- **BUILD SUCCESSFUL** — **36/36 test pass** (0 failure, 0 error), gồm:
  - 4 test mới `BudgetAlertEvaluatorTest`
  - 1 test mới `TransactionEditorViewModelTest.should_keepDraftOverOriginal_when_restoringFromCamera`
  - 31 test cũ (không hồi quy)
- Còn cảnh báo opt-in `ExperimentalCoroutinesApi` có từ trước trong `Week5BoundaryTest.kt` (không ảnh hưởng).

### 2.3. Cần kiểm tra thủ công trên máy ảo / điện thoại
  1. Mở một giao dịch đã có ảnh hóa đơn để kiểm tra ảnh hiển thị đúng trên form Sửa (`P0.2`).
  2. Đang nhập số tiền/ghi chú hoặc đang sửa giao dịch → bấm Chọn ảnh → thử cả `"Chọn từ thư viện"` và `"Chụp ảnh mới"` → xác nhận ảnh được gắn vào đúng form và dữ liệu đang nhập không bị mất (`P0.3`).
  3. Tạo ngân sách 1.000.000đ → thêm khoản chi 800.000đ (nhận thông báo 80% và thấy tin trong Hộp thư thông báo) → thêm tiếp 250.000đ (nhận thông báo vượt 100%) → chạm thông báo trên thanh trạng thái để xác nhận app mở `budgetFragment` (`P0.1`, `P0.6`).
  4. Vào Cài đặt thông báo, bật/tắt cả 5 công tắc, tắt quyền thông báo hệ thống của app rồi quay lại màn hình cài đặt để kiểm tra banner cảnh báo chuyển sang trạng thái cảnh báo và bấm mở được Settings (`P0.5`).
