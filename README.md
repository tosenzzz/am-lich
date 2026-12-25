# Âm lịch

Lịch âm cho Android, **cuộn dọc theo tuần** thay vì lật trái/phải từng tháng — nhờ vậy luôn xem được các tuần trước và sau ở chỗ giáp ranh giữa hai tháng.

<img src="docs/sample.jpg" alt="Ảnh chụp màn hình" width="320">

## Tính năng

- Mỗi hàng là một tuần (T2 → CN), kéo lên/xuống liên tục từ năm 1900 đến 2199.
- Ngày dương ở góc trên trái, ngày âm (ngày/tháng) nhỏ ở góc dưới phải; mùng 1 và rằm tô đỏ.
- Công tắc **Dương / Âm**: chia khung tháng theo lịch dương hoặc lịch âm. Mỗi tháng có màu nền riêng và số tháng in chìm (watermark).
- Chạm vào một ngày để xem chi tiết: thứ, ngày âm, năm/tháng/ngày can chi, tháng đủ/thiếu, tiết khí, ngày lễ.
- Ngày lễ dương lịch và âm lịch (Tết, Giỗ Tổ, Vu Lan, Trung Thu…), tự đổi giao diện sáng/tối theo máy.

Thuật toán đổi âm lịch theo Hồ Ngọc Đức, múi giờ UTC+7.

## Build

Không cần Gradle, chỉ cần Android SDK (build-tools 35.0.1, platform android-35) và JDK:

```sh
./build.sh           # tạo build/am-lich.apk
./build.sh install   # build rồi cài qua adb
```

## Giấy phép

[MIT](LICENSE)
