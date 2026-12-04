# Exhibition Booth Layout Designer — chuyển sang Flutter

Ngày: 2026-12-04 · Thay cho thiết kế Compose Multiplatform ngày 2026-11-29.

## Lý do

Đề thi cuối kỳ (Mobile Application Development 2026-2027) yêu cầu **Flutter (Dart) hoặc React Native**, một codebase cho **Android và iOS**. Bản Kotlin/Compose Multiplatform không đáp ứng nên được viết lại bằng Flutter. Toàn bộ logic nghiệp vụ được giữ nguyên hành vi.

## Bám theo yêu cầu đề

| Yêu cầu | Cách đáp ứng |
|---|---|
| Flutter, Android + iOS, chung codebase | Project Flutter có `android/`, `ios/` (thêm `windows/` để chạy thử khi không có emulator) |
| Navigation, storage, device-integration chạy được cả 2 nền tảng | `go_router`; `sqflite` + `shared_preferences`; `share_plus` + `path_provider`, rung bằng `HapticFeedback` |
| Điều hướng giữa các màn hình chính | Danh sách → Thiết lập / Editor → Checklist, Catalog, Versions, Settings |
| Kiểm tra dữ liệu nhập | Form gian hàng, form thiết bị, ô số chỉ nhận chữ số, nút lưu bị khoá khi có lỗi |
| Lưu cục bộ, khôi phục bản ghi **và tuỳ chọn người dùng** sau khi mở lại app | SQLite cho dữ liệu; SharedPreferences cho vai trò, sắp xếp, lưới mặc định, độ rộng lối đi tối thiểu, hiện tên vật thể, rung, gian hàng mở gần nhất |
| Hai vai trò, có nút chuyển để test | Settings → Role: Designer (chỉnh sửa) / Installer (xem layout, cập nhật checklist) |
| 3D (tuỳ chọn) | Không làm |

## Đã bỏ so với bản Kotlin

- Gradle, Compose, SQLDelight, bản desktop JVM, script tạo icon.
- Phím tắt bàn phím và hộp thoại phím tắt, thước đo (ruler) quanh lưới — chỉ hữu ích trên desktop.

## Mới thêm

- Vai trò Designer / Installer.
- Màn hình Settings, các tuỳ chọn được lưu và khôi phục.
- Chia sẻ layout (ảnh PNG + tóm tắt checklist) qua share sheet của hệ thống.
- Rung khi thả vật thể và khi xuất hiện lỗi mới.
- Sắp xếp danh sách gian hàng; đánh dấu gian hàng mở gần nhất.
- Độ rộng lối đi tối thiểu chỉnh được (cảnh báo "narrow aisle").
- Catalog mặc định có sẵn đơn giá để chi phí layout hiện ngay.
- Kéo thả tính từ điểm chạm ban đầu (vật thể không bị trễ so với ngón tay).

## Kiến trúc

- `domain/`: Dart thuần, không phụ thuộc Flutter — model, hình học lưới, `validate()`, `layoutWarnings()`, checklist, chi phí, snapshot/diff phiên bản, undo.
- `data/`: `BoothRepository` (sqflite, phát sự kiện sau mỗi lần ghi) và `AppSettings` (SharedPreferences).
- `state/`: `BoothController` (ChangeNotifier) — tải lại dữ liệu khi có thay đổi, tính lỗi/checklist, chạy lần lượt từng thao tác ghi, giữ lịch sử undo.
- `ui/`: màn hình, `BoothPainter` (CustomPainter vẽ sàn, lối vào, vật thể), `LayoutBoard` (chạm, kéo, pan, pinch-zoom).

Hành vi nghiệp vụ (lỗi, cảnh báo, checklist, phiên bản) giữ nguyên như thiết kế 2026-11-29.
