# Exhibition Booth Layout Designer

App đa nền tảng (Compose Multiplatform) để thiết kế gian hàng triển lãm trên lưới, kiểm tra lỗi layout và quản lý checklist lắp đặt.

Cùng một bộ code chạy được trên:
- **Android**
- **Windows desktop**
- **iOS**: đã khai báo target, nhưng cần máy Mac để build.

## Chạy app

Yêu cầu: JDK 17 trở lên và Android SDK (đã có sẵn nếu bạn dùng Android Studio).

| Mục đích | Lệnh |
|---|---|
| Chạy bản desktop (Windows) | `.\gradlew.bat :composeApp:run` |
| Cài lên Android emulator hoặc điện thoại | `.\gradlew.bat :composeApp:installDebug` |
| Chạy toàn bộ test | `.\gradlew.bat :composeApp:desktopTest` |

Trong Android Studio, chọn cấu hình `composeApp` rồi bấm Run để chạy bản Android.

Nơi lưu dữ liệu (SQLite):
- Android: bộ nhớ riêng của app.
- Desktop: `%USERPROFILE%\.exhibition-booth\booth.db`.

## Cấu trúc

```
composeApp/src/
  commonMain/kotlin/.../domain/   Model, hình học lưới, kiểm tra lỗi, checklist (thuần Kotlin, có test)
  commonMain/kotlin/.../data/     BoothRepository (SQLDelight)
  commonMain/kotlin/.../ui/       Các màn hình Compose dùng chung cho mọi nền tảng
  commonMain/sqldelight/          Schema cơ sở dữ liệu
  androidMain/, desktopMain/, iosMain/   Điểm khởi động và driver SQLite của từng nền tảng
  commonTest/, desktopTest/       Unit test, test giao diện end-to-end, ảnh chụp màn hình
```

## Kịch bản cho bài essay

### 1. Sửa lối vào bị chắn, rồi tạo checklist

1. Bấm **Thêm gian hàng** và giữ giá trị mặc định: 600 × 400 cm, lưới 50 cm, lối vào ở cạnh **Dưới**, bắt đầu từ ô 5, rộng 2 ô, sâu 2 ô. Bấm **Lưu**.
2. Ở thanh dưới, bấm chip **Bàn** để thêm một cái bàn.
3. Kéo bàn vào vùng sọc đỏ ở cạnh dưới. Bàn và vùng lối vào chuyển sang viền đỏ, và bảng lỗi hiện **"Bàn #1 chắn lối vào"**. *(Chụp màn hình.)*
4. Kéo bàn ra chỗ khác. Bảng lỗi đổi thành **"✓ Layout hợp lệ"**. *(Chụp màn hình.)*
5. Thêm vài vật thể khác, rồi bấm biểu tượng **Checklist**. Checklist hiện các loại thiết bị với số lượng Cần / Đã lắp / Còn lại. *(Chụp màn hình.)*

### 2. Thêm bàn sau khi đã bắt đầu lắp đặt

1. Đặt 3 cái bàn trong layout. Mở **Checklist** và bấm **+** hai lần ở dòng Bàn. Dòng Bàn hiện **Cần 3 · Đã lắp 2 · Còn lại 1**. *(Chụp màn hình.)*
2. Quay lại layout và bấm chip **Bàn** để thêm cái bàn thứ 4. Chip đổi thành `Bàn 0/4`.
3. Mở lại **Checklist**. Dòng Bàn hiện **Cần 4 · Đã lắp 2 · Còn lại 2**: số đã lắp được giữ nguyên, phần còn lại được tính lại. *(Chụp màn hình.)*

Gợi ý thêm: nếu xoá bớt bàn sau khi đã lắp, checklist sẽ báo **"Dư N — cần tháo"**.

### Phiên bản layout

- Chọn menu **⋮ → Lưu phiên bản** để lưu layout hiện tại.
- Biểu tượng **Phiên bản** liệt kê các bản đã lưu, mỗi bản có ảnh thu nhỏ và nút **Khôi phục**.
- Khi khôi phục, layout được thay bằng bản đã lưu nhưng **tiến độ lắp đặt được giữ nguyên**.

## Ảnh chụp màn hình tự động

Chạy `.\gradlew.bat :composeApp:desktopTest`. Ảnh chụp các màn hình, gồm cả hai kịch bản trên, được lưu vào `composeApp/build/screenshots/`.
