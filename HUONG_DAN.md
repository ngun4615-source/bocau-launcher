# Bồ Câu Launcher cho Vivo Y22s

Launcher làm theo file PowerPoint của bạn. Có sẵn:

- **Hướng dẫn dùng**: hiện đúng 1 lần, có nút "Bỏ qua hướng dẫn".
- **Trang chủ**: giờ lớn + ngày, % pin (xanh), ô "Thông báo hiện ở đây" (hiện thông báo mới nhất), 8 ô app (chỉnh 1-3 hàng), chim xoài trên cành, nút bồ câu "Nhấn tôi để mở tất cả app".
- **Thanh tím 2 cạnh**: trái = mở app nhanh, phải = ghi chú. Chạm hoặc vuốt vào trong để mở. Chỉnh/tắt được.
- **Ngăn tất cả app**: nền xanh tím, lưới 4x4, lướt ngang xem trang khác, nút bồ câu "Nhấn tôi để trở lại trang chủ".
- **Setting nâng cao**: ô bồ câu nhỏ đầu tiên trong ngăn app (hoặc giữ lâu vào nền trang chủ).
  Chỉnh: số hàng, cỡ icon, cỡ giờ, 12h/24h, bật/tắt thông báo/pin/chim xoài, thanh cạnh (độ dày, cao, vị trí, màu, bật/tắt từng bên), ngăn app (cột, hàng, màu nền, tên app), hình nền...

Mẹo: giữ lâu vào ô app trang chủ để đổi/xóa; giữ lâu vào app trong ngăn app để thêm vào trang chủ / thông tin / gỡ.

## Cách build ra file APK (không cần cài Android Studio)

1. Tạo tài khoản https://github.com (miễn phí) rồi bấm **New repository** (đặt tên bất kỳ, ví dụ `bocau-launcher`).
2. Giải nén file zip này. Trong repo mới bấm **uploading an existing file**, kéo thả **toàn bộ nội dung** thư mục `BoCauLauncher`
   vào (nhớ có cả thư mục ẩn `.github`; trên Windows bật View > Hidden items). Bấm **Commit changes**.
3. Vào tab **Actions** → job **Build APK** tự chạy (3-6 phút). Nếu không thấy chạy: chọn "Build APK" > **Run workflow**.
4. Chạy xong (dấu tick xanh) bấm vào lần chạy đó, kéo xuống **Artifacts** > tải `BoCauLauncher-apk`, giải nén ra `app-debug.apk`.
5. Chép sang Y22s, bấm cài (cho phép "cài từ nguồn không xác định" nếu máy hỏi).

Nếu có Android Studio: mở thư mục này, chọn **Build > Build APK(s)**.
Nếu build đỏ lỗi: copy dòng lỗi gửi lại cho Claude để sửa.

## Cài làm launcher chính

- Bấm nút Home → chọn **Bồ Câu Launcher** → **Luôn luôn**. Hoặc: Cài đặt > Ứng dụng > Ứng dụng mặc định > Màn hình chính.
- **Ô thông báo**: chạm ô đó (hoặc Setting nâng cao) để cấp quyền "Truy cập thông báo". Android 13+ có thể báo "Cài đặt bị hạn chế":
  vào Thông tin ứng dụng của Bồ Câu Launcher > dấu ⋮ > **Cho phép cài đặt bị hạn chế**, rồi cấp lại quyền.
- Vuốt cử chỉ quay lại từ mép màn hình có thể "ăn" mất thao tác vuốt thanh tím; cứ **chạm** vào thanh là mở.
