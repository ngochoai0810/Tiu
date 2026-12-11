# BÁO CÁO TOÀN DIỆN HỆ THỐNG GIAO DIỆN & LUỒNG HOẠT ĐỘNG KIẾN TRÚC ỨNG DỤNG TIU (TIU TRACKER)
> **Tài liệu chuẩn bị báo cáo / thuyết trình đồ án:** Tổng hợp toàn bộ màn hình từ lúc bắt đầu (Onboarding, Đăng ký, Đăng nhập) đến tất cả các tính năng chuyên sâu, kèm kịch bản thuyết trình mượt mà và phân tích luồng hoạt động kỹ thuật ngầm (Under the Hood).

---

## MỤC LỤC
1. [PHẦN I: TỔNG QUAN HỆ THỐNG & CHIẾN LƯỢC TRÌNH BÀY](#phần-i-tổng-quan-hệ-thống--chiến-lược-trình-bày)
   - 1.1. Triết lý sản phẩm & Ngôn ngữ thiết kế Doodle Canvas
   - 1.2. Kiến trúc kỹ thuật tổng thể (MVVM + Clean Architecture)
   - 1.3. Kịch bản cốt truyện dẫn dắt thuyết trình (Storyline 4 Hồi)
   - 1.4. Sơ đồ điều hướng tổng thể (Navigation Graph Flowchart)
2. [PHẦN II: CHI TIẾT TỪNG MÀN HÌNH VÀ LUỒNG HOẠT ĐỘNG KỸ THUẬT](#phần-ii-chi-tiết-từng-màn-hình-và-luồng-hoạt-động-kỹ-thuật)
   - Chặng 1: Tiếp cận & Định danh người dùng (Onboarding & Authentication)
     - 2.1. Màn hình Chào mừng (Onboarding Step 1)
     - 2.2. Màn hình Thiết lập thông báo ban đầu (Notification Onboarding)
     - 2.3. Màn hình Đăng ký tài khoản (Register)
     - 2.4. Màn hình Đăng nhập (Login)
     - 2.5. Màn hình Quên mật khẩu & Xác nhận gửi email (Forgot Password)
   - Chặng 2: Thao tác cốt lõi – Ghi chép chi tiêu bằng hình ảnh & OCR
     - 2.6. Màn hình Camera / Khung ngắm thông minh (Camera / OCR Viewfinder)
     - 2.7. Form Thêm / Sửa / Xóa giao dịch (Transaction Editor BottomSheet)
   - Chặng 3: Theo dõi, Tra cứu & Thấu hiểu dòng tiền
     - 2.8. Màn hình Nhật ký chi tiêu: Lịch Heatmap & Nhật ký ảnh (Home)
     - 2.9. Màn hình Tìm kiếm giao dịch nhanh (Search)
     - 2.10. Màn hình Thống kê cơ cấu chi tiêu & Donut Chart (Analytics & Stats)
   - Chặng 4: Kỷ luật tài chính, Thông báo & Cá nhân hóa
     - 2.11. Màn hình Quản lý ngân sách & Cảnh báo định mức (Budget)
     - 2.12. Màn hình Hộp thư thông báo (Notification Inbox)
     - 2.13. Màn hình Cài đặt thông báo & Nhắc nhở định kỳ (Notification Settings)
     - 2.14. Màn hình Hồ sơ tài khoản & Thống kê động (Account Profile)
     - 2.15. Màn hình Quản lý danh mục thu/chi (Category Management)
     - 2.16. Thanh Top Bar dùng chung & Bottom Navigation Bar
3. [PHẦN III: CÁC SƠ ĐỒ TUẦN TỰ MINH HỌA LUỒNG NGẦM QUAN TRỌNG](#phần-iii-các-sơ-đồ-tuần-tự-minh-họa-luồng-ngầm-quan-trọng)
   - 3.1. Luồng Khởi tạo người dùng & WriteBatch danh mục mặc định
   - 3.2. Luồng Chụp ảnh -> OCR nhận diện số tiền -> Nén Base64 & Lưu Firestore
   - 3.3. Luồng Tính toán ngân sách tự động & Cảnh báo Realtime
4. [PHẦN IV: BỘ CÂU HỎI PHẢN BIỆN THƯỜNG GẶP (Q&A CHEAT SHEET CHO BẢO VỆ)](#phần-iv-bộ-câu-hỏi-phản-biện-thường-gặp-qa-cheat-sheet-cho-bảo-vệ)

---

# PHẦN I: TỔNG QUAN HỆ THỐNG & CHIẾN LƯỢC TRÌNH BÀY

## 1.1. Triết lý sản phẩm & Ngôn ngữ thiết kế Doodle Canvas
- **Sứ mệnh sản phẩm:** **tiu** là ứng dụng nhật ký chi tiêu bằng hình ảnh được thiết kế chuyên biệt cho học sinh, sinh viên. Không giống như các phần mềm kế toán khô khan với các bảng số liệu phức tạp, tiu biến việc ghi chép chi tiêu thành một thói quen thú vị, trực quan thông qua hình ảnh thực tế (ảnh chụp đồ ăn, hóa đơn, vé xe, sách vở) và nhận diện văn bản OCR tự động.
- **Ngôn ngữ thiết kế độc bản (Doodle Design System):**
  - **Nét vẽ tay (Sketch/Doodle):** Sử dụng các đường viền mực đen mộc mạc (stroke 1.5dp), bo góc mềm mại thư thái (bán kính góc bo 22dp – 26dp), kết hợp với hiệu ứng đổ bóng lệch 3dp đặc trưng tạo cảm giác như một cuốn sổ tay cá nhân thân thiện.
  - **Bảng màu ấm áp:** Tone màu chủ đạo gồm Cam ấm (`#DF8038`), Cam đỏ (`#E96F62`), Vàng kem pastel (`#FFFAF0` / `#FFF5EB`), Xanh mint thư thái (`#83C69B`), tạo cảm giác nhẹ nhàng, giảm áp lực tâm lý tài chính cho sinh viên.

## 1.2. Kiến trúc kỹ thuật tổng thể (MVVM + Clean Architecture)
Ứng dụng được xây dựng theo chuẩn mực kỹ thuật hiện đại của Android:
- **Kiến trúc Single-Activity:** Duy nhất 1 `MainActivity` kết hợp với **Android Jetpack Navigation Component** điều phối toàn bộ các `Fragment` và `BottomSheetDialogFragment`.
- **Phân tầng nghiêm ngặt (Separation of Concerns):**
  - **Presentation Layer (View & ViewModel):** Sử dụng `ViewBinding`, `ViewModel` giữ trạng thái sống qua vòng đời / xoay màn hình, xuất dữ liệu dạng `StateFlow<UiState>` và truyền sự kiện 1 lần qua `Channel<Event>`.
  - **Domain Layer:** Chứa các nghiệp vụ thuần Kotlin, không phụ thuộc Android SDK (dễ dàng Unit Test 100%): `TransactionValidator`, `BudgetCalculator`, `ReceiptAmountParser`.
  - **Data Layer:** Sử dụng Pattern **Repository** (`AuthRepository`, `TransactionRepository`, `BudgetRepository`, `CategoryRepository`, `NotificationRepository`).
- **Cơ sở dữ liệu & Đám mây:** **Firebase Authentication** định danh người dùng + **Cloud Firestore** lưu trữ NoSQL theo cấu trúc cây Document/Sub-collection. Tận dụng cơ chế **Offline Cache** và **Snapshot Listener** tự động đẩy dữ liệu Realtime lên giao diện (Reactive Single Source of Truth).
- **Trí tuệ nhân tạo trên thiết bị (On-Device ML):** Tích hợp **Google ML Kit Text Recognition** chạy trực tiếp offline trên thiết bị di động để trích xuất số tiền hóa đơn tự động.
- **Tác vụ ngầm (Background Task):** **Android Jetpack WorkManager** lên lịch thông báo nhắc nhở hằng ngày chính xác và tiết kiệm pin.

---

## 1.3. Kịch bản cốt truyện dẫn dắt thuyết trình (Storyline 4 Hồi)
Để bài báo cáo cuốn hút hội đồng, bạn nên trình bày theo kịch bản hành trình khách hàng (User Journey) gồm 4 hồi liên kết chặt chẽ:

```
[HỒI 1: TIẾP CẬN]         [HỒI 2: THAO TÁC CỐT LÕI]       [HỒI 3: THEO DÕI & ĐÁNH GIÁ]      [HỒI 4: KỶ LUẬT & TÙY BIẾN]
Onboarding ->            Camera Viewfinder ->            Nhật ký Lịch Heatmap ->          Quản lý ngân sách ->
Cài đặt giờ nhắc ->      Nhận diện số tiền OCR ->        Nhật ký ảnh Gallery ->           Cảnh báo hạn mức ->
Đăng ký / Đăng nhập      Form biên tập BottomSheet       Tìm kiếm -> Thống kê Donut       Hộp thư thông báo ->
(Khởi tạo dữ liệu)       (Nén ảnh & Ghi nhận)            (Phân tích hành vi dòng tiền)     Quản lý danh mục
```

- **Hồi 1: Tiếp cận & Định danh** – Thể hiện ấn tượng đầu tiên nhẹ nhàng, cá nhân hóa giờ nhắc nhở ngay từ bước Onboarding, đăng ký an toàn và tự sinh bộ dữ liệu mẫu trong 1 tích tắc.
- **Hồi 2: Trải nghiệm cốt lõi (Core Action)** – Giới thiệu giải pháp "1 chạm mở camera", tự động quét hóa đơn bằng ML Kit, điền sẵn thông tin không tốn công gõ phím.
- **Hồi 3: Theo dõi & Thấu hiểu** – Xem lại chi tiêu qua Lịch nhiệt trực quan hoặc Lưới nhật ký ảnh đầy kỷ niệm, phân tích cơ cấu chi tiêu qua Donut Chart động và nhận lời khuyên thông minh.
- **Hồi 4: Kỷ luật & Cá nhân hóa** – Đặt định mức chi tiêu mỗi tháng, ứng dụng tự tính "mỗi ngày còn được tiêu bao nhiêu", kích hoạt cảnh báo thông minh khi chạm ngưỡng 80% hoặc vượt ngân sách, tùy biến danh mục thu chi theo nhu cầu riêng.

---

## 1.4. Sơ đồ điều hướng tổng thể (Navigation Graph Flowchart)

```mermaid
flowchart TD
    Start([Khởi động Ứng dụng]) --> CheckAuth{Đã đăng nhập?}
    
    %% Luồng Auth
    CheckAuth -- Chưa --> Step1["OnboardingStep1Fragment\n(Giới thiệu tiu)"]
    Step1 --> Step2["NotificationOnboardingFragment\n(Chọn giờ nhắc nhở & Cấp quyền)"]
    Step2 --> Register["RegisterFragment\n(Đăng ký tài khoản mới)"]
    Step1 -.-> Login["LoginFragment\n(Đăng nhập)"]
    Register -.-> Login
    Login --> Forgot["ForgotPasswordFragment\n(Quên mật khẩu)"]
    
    %% Luồng Chính
    CheckAuth -- Đã đăng nhập --> Home["HomeFragment\n(Lịch chi tiêu & Nhật ký ảnh)"]
    Register -->|Thành công + Init Batch| Home
    Login -->|Thành công| Home
    
    %% Bottom Navigation
    subgraph BottomNav["Thanh Điều Hướng Chính (Bottom Navigation)"]
        Home
        Stats["StatsFragment\n(Thống kê & Biểu đồ)"]
        Camera["CameraFragment\n(Khung ngắm Camera & Quét OCR)"]
        Budget["BudgetFragment\n(Quản lý ngân sách)"]
        Account["AccountFragment\n(Tài khoản & Thống kê)"]
    end
    
    %% Điều hướng phụ từ Home
    Home --> Search["SearchFragment\n(Tìm kiếm giao dịch)"]
    Home --> EditTx["TransactionEditorFragment\n(BottomSheet Thêm/Sửa/Xóa)"]
    
    %% Điều hướng từ Camera
    Camera -->|Chụp ảnh / Pick Thư viện| EditTx
    
    %% Điều hướng từ Account & TopBar
    Account --> Category["CategoryFragment\n(Quản lý danh mục)"]
    Account --> NotifSettings["NotificationSettingsFragment\n(Cài đặt thông báo)"]
    Account -->|Đăng xuất| Login
    
    TopBar["TopBar (Chuông thông báo)"] --> Notification["NotificationFragment\n(Hộp thư thông báo)"]
    Notification --> NotifSettings
```

---

# PHẦN II: CHI TIẾT TỪNG MÀN HÌNH VÀ LUỒNG HOẠT ĐỘNG KỸ THUẬT

---

## CHẶNG 1: TIẾP CẬN & ĐỊNH DANH NGƯỜI DÙNG (ONBOARDING & AUTHENTICATION)

### 2.1. Màn hình Chào mừng (Onboarding Step 1)
- **File thiết kế:** `1..png` | **Mã nguồn:** `OnboardingStep1Fragment.kt`, `fragment_onboarding_step1.xml`
- **Giao diện & UI:**
  - Hình minh họa chú gấu doodle ấm áp đang cầm cốc trà sữa / sổ tay ghi chép.
  - Khẩu hiệu chào đón sinh viên: *"Quản lý chi tiêu dễ thương, không lo rỗng túi"*.
  - Nút bấm chính nổi bật `Bắt đầu với tiu` (màu cam doodle, bóng đổ lệch), kèm liên kết phụ `Đã có tài khoản? Đăng nhập`.
- **Kịch bản thuyết trình (Pitch):**
  > *"Kính thưa thầy cô, bước chân đầu tiên của người dùng khi đến với tiu là một không gian thân thiện, tạo sự an tâm và xóa bỏ hoàn toàn cảm giác ngột ngạt của các ứng dụng tài chính truyền thống."*
- **Luồng hoạt động kỹ thuật ngầm:**
  - `MainActivity` khởi động, kiểm tra `authRepository.currentUserId`. Nếu `null`, `NavGraph` chọn đích bắt đầu là `onboardingStep1Fragment`.
  - Nhấn nút `Bắt đầu với tiu` kích hoạt Action `action_onboardingStep1_to_notificationOnboarding`.

---

### 2.2. Màn hình Thiết lập thông báo ban đầu (Notification Onboarding)
- **File thiết kế:** `1b. Bat thong bao.png` | **Mã nguồn:** `NotificationOnboardingFragment.kt`, `fragment_notification_onboarding.xml`
- **Giao diện & UI:**
  - Khung đồng hồ hẹn giờ viền nét đứt doodle; nút bấm đổi giờ hiển thị thời gian mặc định (ví dụ `21:30`).
  - Nút bấm `Bật thông báo và tiếp tục`, liên kết `Bỏ qua, tôi sẽ cài đặt sau`.
- **Kịch bản thuyết trình (Pitch):**
  > *"Điểm đặc sắc của tiu là tạo lập thói quen ngay từ ngày đầu. Thay vì hỏi xin quyền thông báo một cách cứng nhắc, ứng dụng giải thích lợi ích: 'tiu sẽ nhắc bạn ghi chép vào mỗi tối trước khi đi ngủ' và cho phép sinh viên tự chọn khung giờ phù hợp nhất với sinh hoạt của mình."*
- **Luồng hoạt động kỹ thuật ngầm:**
  - Người dùng bấm đổi giờ -> Mở `MaterialTimePicker` (24h format). Khi chọn xong, gọi `ReminderManager.setReminderTime(context, h, m)`.
  - Bấm nút tiếp tục:
    * Android 13+ (API 33+): Kích hoạt `ActivityResultContracts.RequestPermission()` xin quyền `POST_NOTIFICATIONS`.
    * Dù người dùng cấp quyền hay từ chối, `ReminderManager` đều lưu cờ trạng thái vào `SharedPreferences` và tự động điều hướng sang `RegisterFragment`.

---

### 2.3. Màn hình Đăng ký tài khoản (Register)
- **File thiết kế:** `2. Dang ky.png`, `2b. Dang ky loi.png` | **Mã nguồn:** `RegisterFragment` (trong `AuthFragments.kt`), `AuthViewModel.kt`, `fragment_register.xml`
- **Giao diện & UI:**
  - 4 trường nhập viền doodle: Họ và tên, Email, Mật khẩu, Nhập lại mật khẩu.
  - Nút bấm `Đăng ký`, dòng báo lỗi động màu đỏ viền hồng khi dữ liệu nhập không hợp lệ (`2b. Dang ky loi.png`), liên kết quay lại Đăng nhập.
- **Kịch bản thuyết trình (Pitch):**
  > *"Quá trình đăng ký trên tiu diễn ra tức thì và bảo mật tuyệt đối với Firebase Auth. Đặc biệt, ngay khi tài khoản được tạo, hệ thống tự động khởi tạo sẵn 10 danh mục chi tiêu sinh viên mẫu để người dùng có thể sử dụng được ngay lập tức mà không phải tự cấu hình."*
- **Luồng hoạt động kỹ thuật ngầm (Under the Hood):**
  1. Người dùng bấm `Đăng ký` -> Gọi `AuthViewModel.register(name, email, pass, confirm)`.
  2. ViewModel kiểm tra hợp lệ: Tên không rỗng, Email đúng định dạng regex, Mật khẩu ≥ 6 ký tự, Mật khẩu khớp nhau.
  3. Gọi `FirebaseAuthRepository.register()`:
     - Tạo user qua `FirebaseAuth.createUserWithEmailAndPassword()`.
     - Cập nhật hiển thị tên qua `UserProfileChangeRequest`.
     - Thực thi **WriteBatch Atomic của Firestore**: Ghi thông tin User vào collection `users/{uid}` đồng thời ghi 10 danh mục mặc định vào `users/{uid}/categories` (Ăn uống 🍜, Trà sữa 🧋, Mua sắm 🛍️, v.v.). Đảm bảo toàn vẹn: nếu lỗi, không tạo dữ liệu rác.
  4. Thành công -> Đẩy trạng thái `UiState(success = true)` -> Fragment kích hoạt `goHome()`, xóa sạch toàn bộ ngăn xếp Auth ra khỏi `BackStack`.

---

### 2.4. Màn hình Đăng nhập (Login)
- **File thiết kế:** `3. Dang nhap.png`, `3b. Dang nhap loi.png` | **Mã nguồn:** `LoginFragment` (trong `AuthFragments.kt`), `AuthViewModel.kt`, `fragment_login.xml`
- **Giao diện & UI:**
  - Ô nhập Email và Mật khẩu viền mực doodle. Nút bấm `Đăng nhập` lớn.
  - Liên kết `Quên mật khẩu?` và `Chưa có tài khoản? Đăng ký ngay`.
  - Hiển thị thông báo lỗi chi tiết khi sai mật khẩu hoặc tài khoản chưa tồn tại (`textError.showError()`).
- **Luồng hoạt động kỹ thuật ngầm:**
  - Gọi `FirebaseAuth.signInWithEmailAndPassword()`.
  - Hàm `ensureUserDocument()` tự động kiểm tra xem document của người dùng trên Firestore đã có chưa; nếu người dùng cũ bị thiếu danh mục mặc định thì bù đắp ngay lập tức.
  - Hoàn tất đăng nhập: điều hướng sang `HomeFragment`.

---

### 2.5. Màn hình Quên mật khẩu & Gửi Email (Forgot Password)
- **File thiết kế:** `4. Quen mk.png`, `4b. Da gui email.png` | **Mã nguồn:** `ForgotPasswordFragment` (trong `AuthFragments.kt`), `fragment_forgot_password.xml`
- **Giao diện & UI:**
  - Trạng thái 1: Nhập email cần lấy lại mật khẩu và bấm `Gửi liên kết đặt lại`.
  - Trạng thái 2: Trực quan hóa bản vẽ `4b. Da gui email.png` — ẩn form nhập, hiển thị thông báo chúc mừng kèm icon lá thư doodle và nút `Quay lại đăng nhập`.
- **Luồng hoạt động kỹ thuật ngầm:**
  - Gọi `FirebaseAuth.sendPasswordResetEmail(email.trim())`.
  - Thuộc tính `_state.update { it.copy(success = true) }` kích hoạt thay đổi hiển thị Layout (`layoutInput.visibility = GONE`, `layoutSuccess.visibility = VISIBLE`).

---

## CHẶNG 2: THAO TÁC CỐT LÕI – GHI CHÉP CHI TIÊU BẰNG HÌNH ẢNH & OCR

```mermaid
sequenceDiagram
    actor U as Người dùng
    participant C as CameraFragment (CameraX)
    participant ML as Google ML Kit (OCR Engine)
    participant E as TransactionEditorFragment
    participant VM as TransactionEditorViewModel
    participant S as Firebase / Local Storage (Base64)
    participant FS as Cloud Firestore

    U->>C: Bấm nút Shutter chụp hóa đơn
    C->>C: Lưu ảnh tạm thời vào cache máy
    C->>E: Navigate kèm Bundle(imageUri, isOcrMode = true)
    E->>VM: performOcr(context, imageUri)
    VM->>ML: TextRecognition.process(InputImage)
    ML-->>VM: TextBlocks & Lines
    VM->>VM: ReceiptAmountParser.extract(lines)
    VM-->>E: Cập nhật State: Điền sẵn số tiền trích xuất
    E-->>U: Hiển thị số tiền + Chip "Tự điền từ ảnh"
    U->>E: Chọn danh mục "Ăn uống" -> Bấm "Lưu"
    E->>VM: save(amount, note)
    VM->>S: Nén ảnh Bitmap -> Mã hóa Base64
    S-->>VM: Data URI ảnh
    VM->>FS: users/{uid}/transactions.add(Transaction)
    FS-->>VM: Hoàn tất
    VM-->>E: Phát Event.Saved -> Đóng BottomSheet
```

### 2.6. Màn hình Camera / Khung ngắm thông minh (Camera / OCR Viewfinder)
- **File thiết kế:** `Main.png`, `Main ảnh.png`, `Main đã lưu.png` | **Mã nguồn:** `CameraFragment.kt`, `fragment_camera.xml`
- **Giao diện & UI:**
  - **Khung ngắm Viewfinder:** Khung bo góc lớn 26dp bo tròn góc với hiệu ứng viền đen doodle độc đáo.
  - **Khung quét nét đứt trung tâm (Dashed Box):** Hiển thị hỗ trợ căn chỉnh hóa đơn khi ở chế độ OCR.
  - **Bộ điều khiển trên:** Nút bật/tắt Đèn Flash (Torch mode), Nút Zoom `1x / 2x`, và Nút chuyển đổi chế độ `[ Hóa đơn (OCR) ] | [ Ảnh thường ]`.
  - **Bộ điều khiển dưới:** Nút mở Thư viện ảnh (Gallery picker) có gắn thumbnail ảnh mới nhất, Nút chụp Shutter tròn viền cam cỡ lớn, Nút lật Camera trước/sau.
  - **Toast thông báo nổi (Saved Toast):** Hiển thị snackbar nổi sẫm màu bo góc 20dp thông báo *"Đã lưu khoản chi!"* kèm nút *"Hoàn tác"* đúng chuẩn bản vẽ `Main đã lưu.png`.
- **Kịch bản thuyết trình (Pitch):**
  > *"Thưa thầy cô, Camera chính là 'trái tim' của tiu. Thay vì phải mở từng form nhập số tiền tốn thời gian, sinh viên chỉ cần giơ máy lên chụp hóa đơn trà sữa hay bữa cơm trưa. Ứng dụng tích hợp CameraX mượt mà, hỗ trợ zoom, flash và đặc biệt là chế độ OCR nhận diện hóa đơn thông minh."*
- **Luồng hoạt động kỹ thuật ngầm:**
  - Sử dụng **AndroidX CameraX**: `ProcessCameraProvider` liên kết vòng đời với `viewLifecycleOwner`.
  - Quản lý `ImageCapture.takePicture()` lưu file vào thư mục cache của ứng dụng.
  - Khi chụp thành công hoặc chọn ảnh từ thư viện (`PickVisualMedia`), truyền `imageUri` và cờ `isOcrMode` sang `TransactionEditorFragment`.

---

### 2.7. Form Thêm / Sửa / Xóa giao dịch (Transaction Editor BottomSheet)
- **File thiết kế:** `Thêm khoản chi.png`, `Thêm khoản chi đủ.png`, `sửa.png`, `xóa.png` | **Mã nguồn:** `TransactionEditorFragment.kt`, `TransactionEditorViewModel.kt`, `fragment_transaction_editor.xml`, `dialog_delete_transaction.xml`
- **Giao diện & UI:**
  - Dạng hộp thoại trượt từ dưới lên (**BottomSheetDialogFragment**) với chiều cao chuẩn 50% màn hình, các góc bo đỉnh 24dp.
  - **Bộ chuyển đổi loại giao dịch:** Toggle 2 tab `[ Chi tiêu ] | [ Thu nhập ]`.
  - **Trường nhập số tiền lớn:** Sử dụng `MoneyTextWatcher` tự động định dạng phân tách hàng nghìn (ví dụ nhập `85000` tự hiển thị thành `85.000 ₫`).
  - **Chip trạng thái OCR:** Khi số tiền được đọc từ ảnh, hiển thị Chip nổi bật `Tự điền từ ảnh` kèm gợi ý kiểm tra lại tính chính xác.
  - **Bộ chọn Danh mục & Ngày:** Mở hộp thoại chọn Category và `MaterialDatePicker` (chặn không cho chọn ngày tương lai).
  - **Khu vực xem trước ảnh chụp:** Cho phép xem ảnh, đính kèm thêm hoặc bấm nút X để xóa ảnh.
  - **Nút Lưu & Nút Xóa (Khi sửa):** Khi sửa giao dịch (`transactionId != null`), hiển thị nút `Xóa giao dịch` màu đỏ viền doodle.
  - **Custom Delete Dialog (`xóa.png`):** Hộp thoại xác nhận xóa với biểu tượng thùng rác viền đỏ, hiển thị rõ số tiền và tên giao dịch sắp xóa kèm 2 lựa chọn `Giữ lại` / `Xóa`.
- **Luồng hoạt động kỹ thuật ngầm (Under the Hood):**
  1. **OCR trích xuất số tiền (`ReceiptAmountParser`):**
     - Chạy `TextRecognition.getClient(DEFAULT_OPTIONS)` từ Google ML Kit.
     - Lọc các dòng văn bản theo tọa độ (`ReceiptLine`). Sử dụng thuật toán Regex thông minh tìm kiếm từ khóa ("Tổng cộng", "Thanh toán", "Total", "VNĐ") và trích xuất các giá trị số có dấu phân cách hàng nghìn. Tự động điền số tiền vào form.
  2. **Tối ưu hóa ảnh & Nén Base64:**
     - Hàm `uploadImageToStorage()` đọc InputStream của Uri, nén ảnh xuống kích thước chuẩn (tối đa 800x800px) và mã hóa JPEG chất lượng 70% sang chuỗi Base64 Data URI (`data:image/jpeg;base64,...`).
     - Giải pháp này giúp ảnh hiển thị tức thì, hoạt động trơn tru cả khi mất mạng và lưu trực tiếp trong Document Firestore mà không phát sinh thêm chi phí server ngoài.
  3. **Thẩm định dữ liệu (`TransactionValidator`):**
     - Kiểm tra: `amount > 0` và `<= 1.000.000.000 ₫`, đã chọn danh mục, ghi chú không quá 200 ký tự, ngày không được ở tương lai.
  4. **Lưu dữ liệu:**
     - Gọi `transactionRepo.add(tx)` hoặc `transactionRepo.update(tx)`.
     - Firestore Snapshot Listener tại màn hình Home tự động phát hiện thay đổi và cập nhật lại giao diện ngay lập tức.

---

## CHẶNG 3: THEO DÕI, TRA CỨU & THẤU HIỂU DÒNG TIỀN

### 2.8. Màn hình Nhật ký chi tiêu: Lịch Heatmap & Nhật ký ảnh (Home)
- **File thiết kế:** `Lịch sử chi tiêu.png`, `Nhật ký ảnh.png`, `Lịch trống.png` | **Mã nguồn:** `HomeFragment.kt`, `HomeViewModel.kt`, `item_day_calendar.xml`, `fragment_home.xml`
- **Giao diện & UI:**
  - **Header điều hướng tháng:** Nút chuyển tháng trước / tháng sau, hiển thị tháng năm hiện tại.
  - **Thẻ tổng quan tháng:** Hiển thị tổng số khoản chi, tổng tiền đã chi trong tháng, ngày chi nhiều nhất và mức chi trung bình mỗi ngày.
  - **Bộ chuyển đổi 2 chế độ hiển thị:**
    1. **Tab "Lịch chi tiêu" (Heatmap Lịch):** Lưới lịch 7 cột (Thứ 2 đến Chủ nhật). Ô mỗi ngày đổi màu nền cam đậm/nhạt tương ứng theo số tiền đã chi (Bản đồ nhiệt chi tiêu - Heatmap) và hiển thị số tiền tóm tắt bên dưới ngày.
    2. **Tab "Nhật ký ảnh" (Photo Gallery Grid):** Ô lịch chuyển sang hiển thị hình ảnh thu nhỏ (thumbnail) của bữa ăn, đồ vật đã mua trong ngày đó, biến cuốn sổ chi tiêu thành một cuốn nhật ký kỷ niệm sống động.
  - **Xem chi tiết ngày:** Chạm vào ô ngày để xem danh sách các giao dịch hoặc chạm vào ảnh để phóng to ảnh kích thước lớn.
- **Kịch bản thuyết trình (Pitch):**
  > *"Điểm nhấn thị giác mạnh nhất của tiu chính là màn hình Lịch chi tiêu đa năng. Sinh viên có thể nhìn thấy ngay những 'ngày bão giá' qua màu sắc đậm nhạt của ô lịch. Và chỉ bằng 1 nút chạm sang 'Nhật ký ảnh', các bạn sẽ thấy lại những khoảnh khắc đời thường: bát phở sáng, cốc trà sữa đi uống cùng bạn bè hay cuốn giáo trình mới mua."*
- **Luồng hoạt động kỹ thuật ngầm:**
  - `HomeViewModel` lắng nghe `observeMonth(currentMonth)` từ `TransactionRepository`.
  - `CalendarAdapter` nhận dữ liệu: `daysInMonth`, danh sách ô trống bù đầu tháng (blanks offset), `expenseByDate` (Map ngày -> tổng tiền) và `photoByDate` (Map ngày -> ảnh đại diện).
  - Tự động tính toán mức chi cao nhất (`maxExpenseAmount`) để làm mốc quy đổi thang độ trong suốt/màu sắc của ô lịch.

---

### 2.9. Màn hình Tìm kiếm giao dịch nhanh (Search)
- **File thiết kế:** Tích hợp mở rộng | **Mã nguồn:** `SearchFragment.kt`, `SearchViewModel.kt`, `fragment_search.xml`
- **Giao diện & UI:**
  - Thanh tìm kiếm viền mực doodle với icon kính lúp, nút X xóa nhanh từ khóa.
  - Trạng thái rỗng: *"Gõ từ khóa để tìm kiếm"* hoặc *"Không tìm thấy kết quả phù hợp"*.
  - Danh sách kết quả theo dạng thẻ giao dịch chi tiết (Icon danh mục, tên danh mục, ghi chú, ngày giờ và số tiền).
- **Luồng hoạt động kỹ thuật ngầm:**
  - Lắng nghe `TextWatcher` qua `SearchViewModel.search(query)`.
  - Lọc đa điều kiện: Tìm kiếm không phân biệt hoa thường theo Tên danh mục (`categoryName`) hoặc Ghi chú (`note`).
  - Nhấp vào kết quả -> Mở `TransactionEditorFragment` để xem hoặc chỉnh sửa.

---

### 2.10. Màn hình Thống kê cơ cấu chi tiêu & Donut Chart (Stats)
- **File thiết kế:** `thống kê.png`, `thống kê biểu đồ.png` | **Mã nguồn:** `StatsFragment.kt`, `StatsViewModel.kt`, `DonutChartView.kt`, `fragment_stats.xml`
- **Giao diện & UI:**
  - **Bộ lọc thời gian 3 tab:** `[ Tuần ] | [ Tháng ] | [ Năm ]`.
  - **2 Thẻ tài chính:** Thẻ Chi tiêu (số tiền đỏ kèm dấu trừ `-`) và Thẻ Thu nhập (số tiền xanh kèm dấu cộng `+`).
  - **Biểu đồ tròn Donut vẽ tay (Custom DonutChartView):** Biểu đồ donut được vẽ hoàn toàn bằng Android Canvas với stroke viền mực đen mộc mạc, bo tròn các đầu cung (stroke cap round), hiển thị tổng chi tiêu ở tâm biểu đồ.
  - **Danh sách chú giải (Legend):** Từng danh mục kèm chấm màu pastel, tỷ lệ phần trăm (ví dụ: `Ăn uống: 45%`) và số tiền chi tiết.
  - **Thẻ nét đứt "Gợi ý thông minh" (Smart Insights):** Đưa ra nhận xét định tính (ví dụ: *"Bạn đang chi nhiều nhất cho Ăn uống (45%), hãy cân đối nấu ăn tại nhà để tiết kiệm hơn nhé!"*).
- **Kịch bản thuyết trình (Pitch):**
  > *"Để giúp sinh viên trả lời câu hỏi 'Tiền của mình đã đi đâu?', màn hình Thống kê phân tích trực quan cơ cấu dòng tiền bằng Custom Donut Chart tự vẽ. Không chỉ đưa ra con số khô khan, tiu còn có Card Gợi ý thông minh đồng hành, đưa ra lời khuyên thực tế để các bạn điều chỉnh hành vi chi tiêu."*
- **Luồng hoạt động kỹ thuật ngầm:**
  - `StatsViewModel` tính toán `expensesByCategory`: Gom nhóm các giao dịch loại `EXPENSE` theo danh mục, tính tổng số tiền và sắp xếp giảm dần.
  - `DonutChartView` nhận danh sách item, tính góc quét từng phần:
    $$\text{sweepAngle} = \left(\frac{\text{amount}}{\text{total}}\right) \times 360^\circ$$
    Vẽ từng cung tròn trên `Canvas` với `Paint.Style.STROKE` kèm nét viền phân cách đen chuẩn phong cách sketch.

---

## CHẶNG 4: KỶ LUẬT TÀI CHÍNH, THÔNG BÁO & CÁ NHÂN HÓA

### 2.11. Màn hình Quản lý ngân sách & Cảnh báo định mức (Budget)
- **File thiết kế:** `Quản lý ngân sách.png`, `Ngân sách cảnh báo.png` | **Mã nguồn:** `BudgetFragment.kt`, `BudgetViewModel.kt`, `BudgetCalculator.kt`, `fragment_budget.xml`, `dialog_budget.xml`
- **Giao diện & UI:**
  - **Thẻ ngân sách tổng tháng:** Hiển thị phần trăm đã sử dụng (ví dụ: `65%`), thanh tiến độ bo tròn hai đầu (ProgressBar doodle).
  - **Cảnh báo vượt mức trực quan:**
    * Khi bình thường: Thẻ màu cam ấm, hiển thị *"Mỗi ngày còn được tiêu ~85.000 ₫"*.
    * Khi vượt ngân sách (`Ngân sách cảnh báo.png`): Thẻ lập tức đổi sang nền đỏ cảnh báo (`bg_doodle_card_warning`), hiển thị biểu tượng cảnh báo `⚠ Đã vượt ngân sách 150.000 ₫`.
  - **Danh sách ngân sách theo danh mục:** Hạn mức riêng cho từng mục thiết yếu (Ăn uống, Trọ, Giải trí...).
  - **Hộp thoại Thêm/Sửa hạn mức (`dialog_budget.xml`):** Nhập số tiền ngân sách mới với bàn phím tự định dạng tiền tệ.
- **Kịch bản thuyết trình (Pitch):**
  > *"Tính năng độc đáo nhất trong quản lý ngân sách của tiu là chỉ số 'Hạn mức mỗi ngày' (Daily Allowance). Sinh viên thường không biết cầm 2 triệu thì mỗi ngày được tiêu bao nhiêu. Tiu lấy số tiền ngân sách còn lại chia cho số ngày còn lại trong tháng, giúp các bạn có ngay con số cụ thể cho từng ngày."*
- **Luồng hoạt động kỹ thuật ngầm:**
  - `BudgetCalculator.calculateTotalProgress()` tính toán:
    $$\text{Tỷ lệ \%} = \frac{\text{Tổng đã chi}}{\text{Hạn mức ngân sách}} \times 100$$
    $$\text{Hạn mức mỗi ngày} = \frac{\max(0, \text{Hạn mức} - \text{Đã chi})}{\text{Số ngày còn lại trong tháng}}$$
  - Trạng thái phân loại thành 3 mức: `OK` (< 80%), `WARNING` (80% - 100%), `OVER` (> 100%).
  - Dữ liệu ngân sách lưu trên Firestore tại document `users/{uid}/budgets/{yyyy-MM}_{categoryId|ALL}`.

---

### 2.12. Màn hình Hộp thư thông báo (Notification Inbox)
- **File thiết kế:** `Thông báo.png` | **Mã nguồn:** `NotificationFragment` (trong `NotificationFragments.kt`), `NotificationViewModel.kt`, `fragment_notification.xml`
- **Giao diện & UI:**
  - Tiêu đề "Hộp thư" kèm số thông báo chưa đọc, nút `Đánh dấu đã đọc tất cả`.
  - **Bộ lọc 3 tab:** `[ Tất cả · 3 ] | [ Ngân sách ] | [ Nhắc nhở ]`.
  - Danh sách thông báo phân nhóm theo thời gian (Hôm nay, Trước đó) với icon đại diện (Cảnh báo ví tiền, Lời nhắc ghi chép).
- **Luồng hoạt động kỹ thuật ngầm:**
  - `NotificationRepository` theo dõi sub-collection `users/{uid}/notifications`.
  - Chức năng lọc tab tại ViewModel sử dụng StateFlow giúp chuyển đổi mượt mà giữa các loại thông báo mà không cần tải lại dữ liệu từ mạng.

---

### 2.13. Màn hình Cài đặt thông báo & Nhắc nhở định kỳ (Notification Settings)
- **File thiết kế:** `Cài đặt thông báo.png` | **Mã nguồn:** `NotificationSettingsFragment` (trong `NotificationFragments.kt`), `ReminderManager.kt`, `DailyReminderWorker.kt`
- **Giao diện & UI:**
  - 5 switch gạt viền doodle:
    1. *Nhắc nhở ghi chép hằng ngày* (kèm hàng chọn giờ nhắc nhở hiển thị giờ hiện tại, ví dụ: `21:30`).
    2. *Cảnh báo ngân sách* (khi chạm ngưỡng 80% hoặc vượt hạn mức).
    3. *Tổng kết tuần* (báo cáo vào tối Chủ nhật).
    4. *Tương tác bạn bè*.
    5. *Âm thanh thông báo*.
- **Luồng hoạt động kỹ thuật ngầm:**
  - Sử dụng **Android Jetpack WorkManager**: Khi người dùng bật switch và chọn giờ, `ReminderManager.scheduleReminder()` tạo một `PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)` với độ trễ ban đầu (initial delay) được tính toán chính xác đến phút hẹn tiếp theo.
  - `DailyReminderWorker` chạy ngầm, tạo Notification với Channel ID riêng, có gắn Intent mở thẳng vào form thêm giao dịch.

---

### 2.14. Màn hình Hồ sơ tài khoản & Thống kê động (Account Profile)
- **File thiết kế:** `Quản lý tài khoản.png` | **Mã nguồn:** `AccountFragment.kt`, `fragment_account.xml`
- **Giao diện & UI:**
  - Avatar doodle hiển thị ký tự viết tắt tên (Initials) viền mực đen. Tên hiển thị và email tài khoản.
  - **2 Thẻ số liệu thực tế trong tháng:** Số lượng giao dịch đã ghi và Tổng tiền đã chi tiêu (Binding dữ liệu thật từ Firestore thay vì số tĩnh).
  - Menu chức năng: *Quản lý danh mục*, *Cài đặt thông báo*, *Điều khoản & Trợ giúp*, và nút đỏ *Đăng xuất* (kèm popup xác nhận doodle).
- **Luồng hoạt động kỹ thuật ngầm:**
  - Lắng nghe `transactionRepository.observeMonth()` để tự động cập nhật số lượng và tổng chi tiêu theo thời gian thực.
  - Khi bấm Đăng xuất: gọi `auth.signOut()`, hủy toàn bộ listeners và điều hướng về `LoginFragment`.

---

### 2.15. Màn hình Quản lý danh mục thu/chi (Category Management)
- **File thiết kế:** Tích hợp mở rộng | **Mã nguồn:** `CategoryFragment.kt`, `CategoryViewModel.kt`, `fragment_category.xml`, `dialog_category.xml`
- **Giao diện & UI:**
  - Toggle 2 loại `[ Chi tiêu ] | [ Thu nhập ]`, nút `+ Thêm danh mục` ở góc trên.
  - Danh sách các thẻ danh mục với icon Emoji sinh động, tên danh mục và icon sửa.
  - Thao tác: Chạm để Sửa tên/icon; Nhấn giữ lâu để Xóa danh mục.
  - Hộp thoại Thêm/Sửa (`dialog_category.xml`): Nhập Emoji đại diện và tên danh mục.
- **Luồng hoạt động kỹ thuật ngầm:**
  - **Ràng buộc toàn vẹn dữ liệu (Integrity Check):** Khi người dùng muốn xóa một danh mục, ViewModel kiểm tra xem danh mục đó đã từng phát sinh giao dịch nào chưa (`transactionRepo.hasTransactionWithCategory()`). Nếu đã có giao dịch, ứng dụng chặn thao tác xóa để bảo vệ dữ liệu lịch sử và hiển thị thông báo giải thích rõ ràng cho người dùng.
  - **Đồng bộ hóa tên danh mục (Denormalization Update):** Khi đổi tên danh mục, `FirestoreCategoryRepository` sử dụng **WriteBatch** cập nhật đồng loạt trường `categoryName` trong toàn bộ các giao dịch liên quan để đảm bảo màn hình Home hiển thị đúng mà không cần truy vấn phụ.

---

### 2.16. Thanh Top Bar dùng chung & Bottom Navigation Bar
- **File thiết kế:** `Heading 2.png`, `Logo.png` | **Mã nguồn:** `layout_top_bar.xml`, `UiExtensions.kt`, `activity_main.xml`
- **Top Bar:** Gồm Logo "TIU tiu" với 2 sắc cam - đen vẽ tay, nút chuông thông báo có huy hiệu (Badge) số đếm thông báo chưa đọc. Tích hợp sẵn hàm tiện ích mở rộng `setup(fragment)` điều hướng tức thì tới Hộp thư.
- **Bottom Navigation Bar:** Thiết kế dạng thanh nổi (Floating Pill) bo góc cực đại 32dp, viền mực doodle 1.5dp, đổ bóng lệch 3dp. Gồm 5 tab biểu tượng:
  1. **Nhật ký** (`ic_nav_home`) -> `HomeFragment`
  2. **Thống kê** (`ic_nav_stats`) -> `StatsFragment`
  3. **Chụp ảnh (Camera)** (`ic_nav_camera` nổi bật ở chính giữa) -> `CameraFragment`
  4. **Ngân sách** (`ic_nav_budget`) -> `BudgetFragment`
  5. **Tài khoản** (`ic_nav_account`) -> `AccountFragment`
  - Tự động ẩn thanh điều hướng khi người dùng đang ở các màn hình con (Login, Register, Search, Category...) qua `DestinationChangedListener`.

---

# PHẦN III: CÁC SƠ ĐỒ TUẦN TỰ MINH HỌA LUỒNG NGẦM QUAN TRỌNG

### 3.1. Luồng Khởi tạo người dùng & WriteBatch danh mục mặc định

```mermaid
sequenceDiagram
    actor U as Người dùng mới
    participant R as RegisterFragment
    participant VM as AuthViewModel
    participant Repo as FirebaseAuthRepository
    participant FA as Firebase Auth
    participant FS as Cloud Firestore

    U->>R: Nhập tên, email, mật khẩu -> Bấm "Đăng ký"
    R->>VM: register(name, email, pass, confirm)
    VM->>Repo: register(...)
    Repo->>FA: createUserWithEmailAndPassword()
    FA-->>Repo: Trả về FirebaseUser (uid)
    Repo->>FA: updateProfile(displayName)
    Repo->>FS: Khởi tạo db.batch()
    Note over Repo,FS: WriteBatch Atomic (Ghi đồng thời)
    Repo->>FS: batch.set(users/{uid}, UserProfile)
    loop 10 danh mục mặc định
        Repo->>FS: batch.set(users/{uid}/categories/{id}, Category)
    end
    Repo->>FS: batch.commit()
    FS-->>Repo: Thành công toàn bộ
    Repo-->>VM: Hoàn tất
    VM-->>R: State(success = true)
    R->>U: Điều hướng vào HomeFragment
```

---

### 3.2. Luồng Chụp ảnh -> OCR nhận diện số tiền -> Nén Base64 & Lưu Firestore

```mermaid
sequenceDiagram
    actor U as Người dùng
    participant Cam as CameraFragment
    participant Ed as TransactionEditorFragment
    participant VM as TransactionEditorViewModel
    participant OCR as Google ML Kit
    participant FS as Cloud Firestore
    participant H as HomeFragment

    U->>Cam: Chụp hóa đơn thanh toán
    Cam->>Ed: Điều hướng sang Form (Uri ảnh, isOcr = true)
    Ed->>VM: performOcr(imageUri)
    VM->>OCR: Phân tích khối văn bản (Text blocks)
    OCR-->>VM: Trả về danh sách dòng & tọa độ
    VM->>VM: Trích xuất số tiền lớn nhất cạnh từ khóa ("Tổng", "VNĐ")
    VM-->>Ed: Cập nhật State: Điền sẵn số tiền trích xuất
    Ed-->>U: Hiển thị form đã điền sẵn + Chip OCR
    U->>Ed: Chọn danh mục -> Bấm "Lưu vào nhật ký"
    Ed->>VM: save(amount, note)
    VM->>VM: Nén ảnh Bitmap max 800px & Encode Base64
    VM->>FS: users/{uid}/transactions.add(Transaction)
    FS-->>VM: Ghi thành công
    VM-->>Ed: Phát Event.Saved -> Đóng form
    FS-->>H: Snapshot Listener phát danh sách mới
    H-->>U: Màn hình Lịch lập tức cập nhật ô màu & số tiền mới
```

---

### 3.3. Luồng Tính toán ngân sách tự động & Cảnh báo Realtime

```mermaid
sequenceDiagram
    participant FS as Cloud Firestore
    participant Repo as Budget & Transaction Repo
    participant VM as BudgetViewModel
    participant Calc as BudgetCalculator
    participant V as BudgetFragment
    actor U as Người dùng

    FS-->>Repo: Phát hiện giao dịch mới thêm
    Repo-->>VM: Đẩy Flow<List<Transaction>> & Flow<List<Budget>>
    VM->>Calc: calculateTotalProgress(transactions, totalBudget)
    Calc->>Calc: Tính tổng chi tiêu trong tháng
    Calc->>Calc: Tính % đã dùng & Hạn mức chi tiêu mỗi ngày
    alt Tỷ lệ >= 100%
        Calc-->>VM: Trạng thái Status.OVER (Vượt ngân sách)
    else Tỷ lệ >= 80%
        Calc-->>VM: Trạng thái Status.WARNING (Cảnh báo)
    else Tỷ lệ < 80%
        Calc-->>VM: Trạng thái Status.OK (An toàn)
    end
    VM-->>V: Cập nhật UiState mới
    V-->>U: Đổi màu thẻ sang Đỏ viền cảnh báo + Cập nhật số tiền còn lại
```

---

# PHẦN IV: BỘ CÂU HỎI PHẢN BIỆN THƯỜNG GẶP (Q&A CHEAT SHEET CHO BẢO VỆ)

Để đạt điểm tối đa khi bảo vệ đồ án, bạn hãy nắm vững các câu trả lời ngắn gọn, chuẩn kỹ thuật dưới đây khi thầy cô đặt câu hỏi:

### Câu 1: Tại sao nhóm chọn Cloud Firestore thay vì SQLite/Room hay MySQL truyền thống?
- **Trả lời:**
  1. **Đồng bộ hóa đám mây theo tài khoản:** Dữ liệu sinh viên được lưu trữ an toàn, đăng nhập máy khác là có dữ liệu ngay mà không lo mất máy.
  2. **Cơ chế Realtime Snapshot Listener:** Khi có giao dịch thêm/sửa/xóa, giao diện tự động cập nhật phản ứng (Reactive UI) mà không cần viết code gọi API tải lại thủ công.
  3. **Hỗ trợ Offline Cache mặc định:** Kể cả khi sinh viên mất mạng hoặc vào vùng sóng yếu, Firestore vẫn cho phép đọc và ghi dữ liệu cục bộ vào cache, khi có mạng trở lại sẽ tự động đồng bộ ngầm lên Cloud.

### Câu 2: Tính năng OCR nhận diện hóa đơn hoạt động như thế nào? Có cần internet không?
- **Trả lời:**
  - Nhóm sử dụng **Google ML Kit Text Recognition** chạy hoàn toàn **On-Device (trên thiết bị)**, không gửi ảnh lên server bên thứ ba nên tốc độ nhận diện chỉ mất vài trăm mili-giây và **hoạt động bình thường cả khi không có mạng (Offline)**.
  - Về thuật toán xử lý: Sau khi ML Kit bóc tách văn bản thành các dòng và tọa độ (`ReceiptLine`), lớp Domain `ReceiptAmountParser` của nhóm sử dụng bộ lọc Regular Expression thông minh để tìm kiếm các từ khóa đặc trưng của hóa đơn tiếng Việt ("Tổng cộng", "Thanh toán", "Cộng tiền", "Total", "VNĐ") và trích xuất số tiền chính xác nhất.

### Câu 3: Cách nhóm xử lý lưu trữ hình ảnh giao dịch để ứng dụng không bị chậm hoặc quá tải bộ nhớ (Out Of Memory)?
- **Trả lời:**
  - Nhóm xây dựng hàm tiền xử lý `uploadImageToStorage()`: Trước khi lưu, ảnh từ Camera hoặc Thư viện được nén kích thước tối đa xuống `800x800` pixel và nén JPEG ở chất lượng 70%, sau đó chuyển sang chuỗi Base64 Data URI chuẩn.
  - Sử dụng thư viện **Glide** để nạp ảnh với bộ nhớ cache 2 lớp (Memory Cache & Disk Cache) và tự động giải phóng Bitmap (`recycle()`), đảm bảo cuộn danh sách và hiển thị lịch mượt mà 60 FPS mà không gây tràn RAM.

### Câu 4: Kiến trúc mã nguồn được phân chia như thế nào để phục vụ Unit Test?
- **Trả lời:**
  - Ứng dụng áp dụng **MVVM kết hợp Clean Architecture**:
    * Tầng **View** (Fragment) chỉ làm nhiệm vụ hiển thị và bắt sự kiện chạm.
    * Tầng **ViewModel** quản lý trạng thái (`StateFlow`) và độc lập với Android UI.
    * Tầng **Domain** (`TransactionValidator`, `BudgetCalculator`, `ReceiptAmountParser`) là **Kotlin thuần 100%**, không dính dáng bất kỳ thư viện Android SDK nào nên có thể chạy Unit Test tức thì trên JVM mà không cần bật máy ảo.
    * Hệ thống đã có **19 bộ Unit Test** tự động kiểm thử toàn bộ các tình huống biên (nhập số tiền âm, quá hạn mức, ngày tương lai, tính % ngân sách, nhóm ngày lịch sử).

---
*Tài liệu được biên soạn đồng bộ với mã nguồn thực tế của dự án TiuTracker và bản thiết kế trong thư mục `Tiu design`.*
