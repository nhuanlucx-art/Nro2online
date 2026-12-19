# Nro2online

Mã nguồn máy chủ Java, bộ kiểm thử và tài nguyên trò chơi. Điểm khởi chạy là `nro.models.server.ServerManager`.

## Chạy trên Windows

1. Cài JDK 27 và MariaDB 10.11. Đặt `JAVA_HOME` trỏ tới thư mục JDK.
2. Tạo cơ sở dữ liệu trống tên `game` với bộ ký tự `utf8mb4`. Chọn cơ sở dữ liệu đó rồi nhập [database/init.sql](database/init.sql). Bản khởi tạo gồm cấu trúc 43 bảng và dữ liệu trò chơi tĩnh. Các bảng tài khoản, nhân vật và giao dịch ban đầu để trống.
3. Trong thư mục dự án, sao chép cấu hình mẫu nếu chưa có cấu hình riêng.

   ```powershell
   if (!(Test-Path .\Config.properties)) {
       Copy-Item .\Config.example.properties .\Config.properties
   }
   ```

4. Mở `Config.properties` và điền `database.user`, `database.pass` cùng thông tin kết nối phù hợp. Đặt `server.ip` và `server.port` theo môi trường chạy. Git bỏ qua file này.
5. Chạy `run.bat` để biên dịch và khởi động máy chủ. Nếu chỉ cần biên dịch, chạy lệnh sau từ PowerShell.

   ```powershell
   powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\compile-src.ps1 -JavacPath "$env:JAVA_HOME\bin\javac.exe"
   ```

## Cấu trúc dự án

- `src/` chứa mã nguồn Java. Các lớp kiểm thử trong `test/` có hàm `main` riêng.
- `lib/` chứa thư viện cần cho quá trình biên dịch và chạy.
- `data/` chứa bản đồ, hình ảnh, hiệu ứng và dữ liệu máy chủ đọc theo đường dẫn tương đối. File `data/map/eff_map/eff_map.rar` lưu các hiệu ứng bổ sung chưa giải nén trong bản gốc.
- [Tài liệu về sức mạnh và tiềm năng](TNSM-danh-quai.md) giải thích cách tính điểm khi đánh quái.
