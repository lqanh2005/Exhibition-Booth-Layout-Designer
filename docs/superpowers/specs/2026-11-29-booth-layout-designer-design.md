# Exhibition Booth Layout Designer — Thiết kế

Ngày: 2026-11-29

## 1. Mục đích

App đa nền tảng giúp một nhóm sinh viên thiết kế gian hàng triển lãm trên lưới và tạo checklist lắp đặt từ layout đó. Đây là bài tập môn học. Bài essay đi kèm phải có ảnh chụp minh hoạ hai kịch bản:

1. Sửa một layout đang chắn lối vào, sau đó tạo checklist.
2. Thêm một cái bàn sau khi đã bắt đầu lắp đặt, và cho thấy số lượng được cập nhật.

Giảng viên **chấm tiêu chí cross-platform**.

## 2. Mục tiêu / Không làm / Thất bại nếu

**Mục tiêu**
- Có đủ các yêu cầu chức năng trong đề: thiết lập gian hàng, danh mục thiết bị, chỉnh layout, kiểm tra lỗi, checklist, lưu dữ liệu.
- Chạy được trên **Android** và **Windows desktop** từ cùng một bộ code. iOS có target nhưng chỉ build được trên Mac.
- Hai kịch bản cho essay phải làm được trơn tru, thao tác dễ chụp màn hình.

**Không làm**
- Không làm phần xem trước 3D (người dùng đã quyết định bỏ).
- Không có đăng nhập, đồng bộ cloud hay nhiều người dùng cùng lúc.
- Không có đơn vị đo tự do: mọi vị trí đều bám lưới.

**Thất bại nếu**
- Logic chỉ chạy trên Android, tức là phần cross-platform chỉ có trên danh nghĩa.
- Checklist mất số "đã lắp" khi layout thay đổi.
- Lỗi được báo ra nhưng không chỉ rõ vật thể hoặc vùng nào gây ra lỗi.

## 3. Ràng buộc

- Môi trường phát triển là Android Studio trên Windows.
- Project hiện tại là template Jetpack Compose chỉ chạy Android, chưa có code. Các phiên bản thư viện đang lệch nhau: `core-ktx 1.19` và `lifecycle 2.11` mới, còn `compileSdk 34` và Kotlin 1.9.0 thì cũ. Project sẽ được **dựng lại theo cấu trúc Kotlin Multiplatform**.
- Package: `com.lqanh.exhibitionboothlayoutdesigner`.

## 4. Các hướng đã cân nhắc

| Hướng | Đánh đổi | Kết quả |
|---|---|---|
| Kotlin + Jetpack Compose, chỉ Android | Đơn giản nhất | Loại, vì không đáp ứng cross-platform |
| **Compose Multiplatform (KMP)** | Dùng lại Android Studio và Kotlin/Compose. Chạy được Android và Windows desktop trên máy hiện tại. Gradle phức tạp hơn một chút | **Đã chọn** |
| Flutter | Đa nền tảng tốt nhưng phải bỏ project Kotlin, cài SDK mới và học Dart | Loại |

## 5. Kiến trúc

- Module `composeApp` gồm các source set:
  - `commonMain`: toàn bộ UI, logic và truy cập dữ liệu.
  - `androidMain`, `desktopMain` (JVM): chỉ chứa điểm khởi động và driver cơ sở dữ liệu.
  - `iosMain`: chỉ khai báo target.
- Lưu trữ dùng **SQLDelight**. Android dùng `AndroidSqliteDriver`, desktop dùng `JdbcSqliteDriver`, file DB nằm trong thư mục dữ liệu của người dùng.
- Tách lớp:
  - `domain`: model thuần và các hàm thuần cho kiểm tra lỗi và tính checklist. Phần này không phụ thuộc UI hay DB, có unit test ở `commonTest`.
  - `data`: repository bọc SQLDelight và trả về `Flow`.
  - `ui`: các màn hình và ViewModel (dùng `lifecycle-viewmodel` của JetBrains cho multiplatform).
- Điều hướng: builder tự chọn (Navigation Compose multiplatform, hoặc tự quản lý stack đơn giản).
- Phiên bản thư viện: builder chọn các bản stable mới, tương thích nhau (Kotlin 2.x, Compose Multiplatform 1.7+, AGP 8.x).

## 6. Mô hình dữ liệu

Toạ độ và kích thước trong layout đều tính bằng **ô lưới**. Người dùng nhập kích thước theo cm, app tự quy đổi.

- **Booth**: `id`, `name`, `widthCm`, `depthCm`, `gridCm`. Số ô = `floor(kích thước / gridCm)`.
  - Lối vào gồm: `entranceSide` (TOP/BOTTOM/LEFT/RIGHT), `entranceOffset` (ô bắt đầu dọc theo cạnh), `entranceWidth` (số ô), `clearDepth` (số ô vùng cấm tính từ cạnh vào trong).
  - Vùng cấm là hình chữ nhật suy ra từ bốn giá trị trên.
- **EquipmentType** (danh mục, gắn theo từng gian hàng): `id`, `boothId`, `name`, `category` (TABLE, CHAIR, DISPLAY_BOARD, SCREEN, COUNTER), `widthCm`, `depthCm`, `availableQty`.
  - Kích thước chiếm chỗ = `ceil(cm / gridCm)` ô, tối thiểu 1 ô.
  - Gian hàng mới được tạo kèm 5 loại thiết bị mẫu. Người dùng có thể sửa, thêm hoặc xoá.
- **PlacedItem**: `id`, `boothId`, `typeId`, `x`, `y`, `rotation` (0/90/180/270). Khi xoay 90° hoặc 270° thì đổi chiều rộng và chiều sâu.
- **InstallProgress**: `boothId`, `typeId`, `installedQty`.
- **LayoutVersion**: `id`, `boothId`, `label`, `createdAt`, `snapshot` (JSON chứa danh sách PlacedItem và cấu hình gian hàng lúc lưu).

## 7. Hành vi

### Thiết lập gian hàng
Form nhập kích thước, bước lưới và vị trí lối vào. Bên cạnh form có xem trước lưới, vùng cấm tô sọc đỏ. Kiểm tra giá trị nhập: các số phải > 0, và lối vào phải nằm trong cạnh đã chọn.

### Trình chỉnh layout
- Lưới vẽ bằng Canvas, có thể phóng to/thu nhỏ để vừa màn hình.
- **Thêm vật thể**: chọn loại từ thanh dưới, vật thể được đặt vào ô trống đầu tiên. Nếu không còn ô trống thì đặt ở (0,0) và để phần kiểm tra lỗi báo.
- **Kéo thả**: kéo bằng tay (Android) hoặc chuột (desktop). Khi thả, vật thể bám vào ô gần nhất. Trong lúc kéo hiện bóng mờ ở vị trí sẽ bám.
- **Chọn một vật thể** sẽ hiện các nút Xoay 90° và Xoá.
- **Thanh tồn kho**: với mỗi loại hiện `còn lại = có sẵn − đã đặt`. Hiện số âm màu đỏ khi đặt vượt quá số có sẵn.
- **Vẫn cho phép đặt vượt tồn kho.** Lý do: người dùng thấy rõ mình thiếu bao nhiêu, và kiểm tra lỗi sẽ đánh dấu các vật thể vượt.

### Kiểm tra lỗi
Đây là hàm thuần `validate(booth, types, items) → List<Issue>`, chạy lại mỗi khi layout thay đổi.

| Loại lỗi | Điều kiện | Đánh dấu |
|---|---|---|
| OVERLAP | Hình chữ nhật của hai vật thể giao nhau | Cả hai vật thể |
| BLOCKED_ENTRANCE | Vật thể giao với vùng cấm của lối vào | Vật thể đó và vùng lối vào |
| OUT_OF_BOUNDS | Một phần vật thể nằm ngoài lưới | Vật thể đó |
| OVER_STOCK | Số vật thể đã đặt của một loại > availableQty | Các vật thể được đặt **sau cùng**, vượt quá phần có sẵn |

- Vật thể lỗi có viền đỏ.
- Danh sách lỗi hiện ở bảng dưới, ví dụ "Bàn #3 chắn lối vào". Bấm vào một dòng sẽ chọn vật thể tương ứng.
- Nếu không có lỗi thì hiện "Layout hợp lệ".

### Checklist lắp đặt
- Gom theo loại thiết bị. Mỗi dòng gồm:
  - **Cần** = số vật thể của loại đó trong layout hiện tại.
  - **Đã lắp**: người dùng bấm +/− hoặc nhập số.
  - **Còn lại** = max(Cần − Đã lắp, 0).
- Nếu Đã lắp > Cần (do layout bị bớt sau khi đã lắp) thì hiện cảnh báo "Dư N — cần tháo".
- Số Đã lắp được lưu theo gian hàng và loại thiết bị, **không bị reset khi layout đổi**. Vì vậy Cần và Còn lại tự tính lại khi layout thay đổi.
- Nếu layout đang có lỗi, checklist vẫn tạo được nhưng hiện banner cảnh báo.

### Phiên bản layout
- Nút "Lưu phiên bản" có ô nhập nhãn (mặc định là thời gian lưu).
- Màn lịch sử liệt kê các phiên bản. Bấm "Khôi phục" sẽ thay layout hiện tại bằng bản đã lưu, có hộp thoại xác nhận.
- Tiến độ lắp đặt không đổi khi khôi phục. Checklist tự tính lại theo layout vừa khôi phục.

### Lưu trữ
Mọi thay đổi (gian hàng, danh mục, vật thể, tiến độ) được ghi ngay vào DB. Đóng rồi mở lại app vẫn giữ nguyên trạng thái.

## 8. Giao diện

- Ngôn ngữ: tiếng Việt, dùng Material 3.
- Luồng màn hình:

```
Danh sách gian hàng → Thiết lập gian hàng → Danh mục thiết bị
                                  ↓
                  Trình chỉnh layout ⇄ Checklist lắp đặt
                                  ↓
                       Lịch sử phiên bản
```

- Trên desktop dùng cùng giao diện. Khi cửa sổ rộng, builder có thể đặt bảng lỗi ở cạnh phải.

## 9. Tiêu chí nghiệm thu (theo kịch bản essay)

1. Tạo gian hàng 6m × 4m, lưới 50cm, lối vào ở cạnh dưới. Đặt một bàn vào vùng lối vào → hiện lỗi "chắn lối vào", bàn và vùng lối vào đều được tô đỏ. Kéo bàn ra chỗ khác → lỗi biến mất. Mở checklist → hiện đúng số lượng theo từng loại.
2. Trên checklist, nhập Đã lắp cho bàn là 2 trên Cần 3. Quay lại layout, thêm 1 bàn → checklist hiện Cần 4, Đã lắp 2, Còn lại 2. Thanh tồn kho cũng cập nhật theo.
3. Đóng app rồi mở lại → layout, tiến độ và các phiên bản vẫn còn nguyên.
4. Chạy được cả trên Android emulator và trên Windows desktop (`./gradlew :composeApp:run`).
5. Có unit test ở `commonTest` cho cả bốn loại lỗi và cho phần tính checklist, bao gồm trường hợp dư.

## 10. Để builder tự quyết định

- Thư viện điều hướng, cách tổ chức DI (có thể chỉ cần inject thủ công).
- Màu sắc, icon, cách hiển thị chi tiết từng thiết bị trên lưới.
- Cách thực hiện serialize snapshot (kotlinx.serialization được đề xuất).
