# Memory

Ứng dụng Android lưu giữ kỷ niệm và nhắc các mốc quan trọng của gia đình: sinh nhật, ngày cưới,
ngày yêu nhau, ngày giỗ, Tết, rằm. Mốc có thể tính theo dương lịch hoặc âm lịch, lặp hằng năm hoặc
hằng tháng, và nhắc nhiều lần trước ngày.

## Mở và chạy

1. Cài Android Studio (bản Ladybug 2024.2 trở lên).
2. File > Open, chọn thư mục `memory-android`. Android Studio tự tải Gradle 8.11.1, Android SDK 35 và thư viện.
3. Cắm điện thoại Android (bật Gỡ lỗi USB) hoặc tạo máy ảo, bấm Run.
4. Lần đầu mở, app có sẵn dữ liệu mẫu để xem widget; xoá ở thẻ Widget > Xoá dữ liệu mẫu.

Yêu cầu: Android 8.0 (API 26) trở lên.

## Thêm widget

Nhấn giữ màn hình chính > Tiện ích (Widget) > Memory, hoặc dùng nút đặt widget trong thẻ Widget của app.

| Widget | Cỡ | Nội dung |
|---|---|---|
| Đếm ngược | 2×2 | Số ngày đến mốc gần nhất (hoặc mốc bạn chọn) |
| Vòng năm | 2×2 | Vòng tiến độ đến mốc, ưu tiên mốc âm lịch như Tết |
| Ảnh nền | 2×2 | Đếm ngược trên ảnh của mốc |
| Sắp tới | 4×2 | Mốc gần nhất cỡ lớn và 4 đến 6 mốc kế tiếp |
| Lịch tháng | 4×2 | Lịch tháng có ngày âm, đánh dấu hôm nay và ngày có mốc |
| Bên nhau | 4×2 | Đã bên nhau bao nhiêu ngày, kèm ảnh |
| Ngày này năm xưa | 4×4 | Ảnh lấy liền của kỷ niệm cùng ngày các năm trước |

Ba phong cách cho mọi widget: Hồng phấn, Đêm, Giấy ảnh (chọn trong thẻ Widget). Widget tự cập nhật
sau 0 giờ mỗi ngày và ngay khi bạn sửa dữ liệu trong app.

## Cấu trúc mã

- `domain/Lunar.kt`: đổi âm lịch và dương lịch (thuật toán Hồ Ngọc Đức, múi giờ +7), can chi.
- `domain/Occurrence.kt`: tính lần tới của mốc, tuổi, số năm, tiến độ, lời nhắc, ngày này năm xưa.
- `data/`: Room (mốc, kỷ niệm), DataStore (cài đặt widget), dữ liệu mẫu.
- `reminder/`: đặt báo thức cho từng lời nhắc, thông báo, đặt lại sau khi khởi động máy, việc chạy hằng ngày.
- `widget/`: 7 widget Jetpack Glance, bảng màu, ảnh vẽ sẵn cho số lớn, vòng tiến độ và ảnh polaroid.
- `art/`: tranh minh hoạ vẽ bằng mã (bánh sinh nhật, ngày cưới, biển, đồi thông, hoa đào, phố đèn lồng) và xử lý ảnh.
- `ui/`: giao diện Jetpack Compose: Mốc, Kỷ niệm, Hôm nay, Widget, các bảng thêm, sửa, xem chi tiết.

## Ghi chú

- Nhắc đúng giờ cần quyền "Báo thức và lời nhắc" trên Android 12 trở lên; app có nút mở cài đặt này.
  Nếu chưa cấp, lời nhắc vẫn đến nhưng có thể trễ vài phút.
- Ảnh được sao chép và thu nhỏ vào bộ nhớ riêng của app, không cần quyền đọc thư viện ảnh.
- Phông chữ Be Vietnam Pro và Patrick Hand theo giấy phép SIL Open Font License.
