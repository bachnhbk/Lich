# Ứng dụng Lịch (Lịch Bloc & Thời Tiết) - Galaxy S24 Ultra

Dự án Android đóng gói ứng dụng **Lịch** với tên hiển thị **Lịch**, biểu tượng lịch và Widget màn hình chờ, tích hợp sẵn giao diện Lịch Dương - Lịch Âm - Thời tiết - Châm ngôn - Ghi chú tự ẩn.

## Cách tự động đóng gói file APK trên GitHub (không cần cài Android Studio)

1. Giải nén file `Lich_Android_Project.zip`.
2. Tạo một Repository mới trên GitHub (ví dụ: `lich-android`).
3. Đưa **toàn bộ** nội dung bên trong thư mục `Lich_Android_Project` lên Repository đó (lưu ý phải có thư mục `.github/workflows/build-apk.yml` ở thư mục gốc của repo):
   ```bash
   cd Lich_Android_Project
   git init
   git add .
   git commit -m "Dong goi ung dung Lich"
   git branch -M main
   git remote add origin https://github.com/<TEN_TAI_KHOAN>/lich-android.git
   git push -u origin main
   ```
4. Vào tab **Actions** trên GitHub → chọn workflow **Build Lich APK** (tự động chạy sau khi push, hoặc bấm **Run workflow**).
5. Khi chạy xong (dấu tích xanh), kéo xuống mục **Artifacts** → tải về **Lich-APK**, giải nén lấy file `Lich.apk` và cài trực tiếp lên Samsung Galaxy S24 Ultra.
