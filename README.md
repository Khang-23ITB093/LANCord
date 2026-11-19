# LANCord - Phase 1

LANCord là một ứng dụng nhắn tin và chia sẻ màn hình theo mô hình Discord, xây dựng bằng JavaFX kết hợp kiến trúc Client-Server và Peer-to-Peer sử dụng TCP, UDP Multicast cho đồ án môn học Network Programming.

## Cấu trúc dự án
- `edu.vku.lancord.server`: Server đa luồng xử lý TCP connections và Database (MySQL).
- `edu.vku.lancord.client`: Client UI bằng JavaFX, kết nối TCP tới server và hỗ trợ UDP Multicast để xem/phát Screen Streaming.
- `edu.vku.lancord.common`: Chứa Model và Protocol chia sẻ giữa Client và Server.

## Yêu cầu môi trường
- Java 17+ (`JAVA_HOME` trỏ tới JDK 17)
- MySQL 8.0+

Dự án dùng **Maven wrapper** — máy này không cần cài `mvn`. Mọi lệnh dùng `.\mvnw.cmd` (Windows) hoặc `./mvnw` (Linux/macOS).

## Hướng dẫn cài đặt

1. **Khởi tạo Database**:
   - Chạy MySQL server.
   - Chạy script `schema.sql` ở thư mục gốc để tạo bảng + index.
   - Mặc định `DatabaseManager` kết nối `localhost:3306`, database `lancord`, user `root`, mật khẩu rỗng. Muốn khác thì đặt biến môi trường, **không sửa code**:
     ```powershell
     $env:LANCORD_DB_URL  = "jdbc:mysql://localhost:3306/lancord?allowPublicKeyRetrieval=true&useSSL=false"
     $env:LANCORD_DB_USER = "root"
     $env:LANCORD_DB_PASSWORD = "..."
     ```

2. **Build**:
   ```powershell
   .\mvnw.cmd clean package
   ```
   Kết quả: `target\LANCord.jar` (đã gồm JavaFX, chạy được ngoài IDE).

3. **Chạy Server** (cách 1 — không cần IDE):
   ```powershell
   java -jar target\LANCord.jar server
   ```
   (cách 2: chạy class `edu.vku.lancord.server.ServerMain` trong IDE)

   Lệnh trên mở **cửa sổ giám sát server** (Server Console): bấm **▶ Start** để server nhận client,
   xem realtime đăng nhập/đăng xuất, tin nhắn, gọi, Go Live, upload file và lỗi.
   Server lắng nghe TCP port `8888` (đổi được ngay trên cửa sổ trước khi Start), UDP multicast port `9999`, lưu file upload ở `server_storage/`.

   Máy không có GUI (hoặc muốn log ra console):
   ```powershell
   java -jar target\LANCord.jar server --headless            # console, port 8888
   java -jar target\LANCord.jar server --headless --port 8890
   ```

   Thứ tự ưu tiên port: `--port` → biến môi trường `LANCORD_PORT` → giá trị nhớ trong cửa sổ → `8888`.

4. **Chạy Client**:
   ```powershell
   java -jar target\LANCord.jar
   ```
   hoặc `.\mvnw.cmd javafx:run`. Màn login có 2 ô: **SERVER IP** và **PORT** (để trống port = `8888`).
   Muốn test nhiều máy: chạy client trên từng máy và nhập **IP LAN của server** (không dùng `127.0.0.1`).

   **Khởi chạy Giao diện Mới (UI v2 Modern Experience):**
   ```powershell
   java -Dlancord.ui=v2 -jar target\LANCord.jar
   ```
   *Ghi chú:* UI v1 và UI v2 đồng tồn tại song song. Chạy không cờ mặc định mở UI v1; cờ `-Dlancord.ui=v2` kích hoạt toàn bộ hệ thống giao diện mới (Friends, Groups, Rooms, Account Settings, Calls, Unread tracking).

   **Chạy Bộ Kiểm thử Snapshot & Verification Suites (P8 - P11):**
   ```powershell
   java -Dlancord.ui=v2 -Dlancord.shot=all -jar target\LANCord.jar
   ```

## Checklist trước khi demo trên LAN

- [ ] Hai máy cùng subnet, `ping` được nhau.
- [ ] **Firewall Windows**: cho phép `java.exe` ở mạng **Private** trên **cả server và client**.
      Cổng cần mở: `8888/TCP` (control — hoặc port đã chọn trong Server Console) và `9999/UDP` (media).
- [ ] Client nhập IP LAN của server, không phải `127.0.0.1`.
- [ ] Nếu máy có VPN / VirtualBox / Hyper-V: kiểm tra app đang dùng đúng card mạng LAN.
- [ ] Một số Wi-Fi có "AP isolation" hoặc IGMP snooping → multicast bị chặn. Dùng cáp LAN nếu Go Live không hiện hình.

## Kiến trúc Mạng
- **TCP Socket**: Dùng cho Client-Server control plane. Tất cả tín hiệu (Login, Chat, Tạo Group, Upload File metadata) đều truyền qua TCP dưới dạng Newline-delimited JSON (UTF-8).
- **UDP Multicast**: Dùng riêng cho tính năng Screen Sharing ("Go Live") và call. Khi một user stream, Server chỉ cấp phát IP Multicast. Client dùng `java.awt.Robot` để chụp ảnh màn hình, nén JPEG, chia nhỏ thành các gói UDP và bắn trực tiếp vào Multicast Group. Các client khác join group này để nhận ảnh mà không đi qua server.

## Tài liệu
- `AGENTS.md` — quy ước làm việc với agent (đọc trước khi sửa code).
- `docs/flows/00-overview.md` — sơ đồ luồng hoạt động (client ↔ server ↔ UDP).
- `docs/flows/message-catalog.md` — 35 loại message: ai gửi, ai xử lý.
- `specs/002-server-console/` — spec/plan/verify của Server Console.
- `SYSTEM_ARCHITECTURE.md`, `UDP_P2P_FLOW.md` — phân tích kiến trúc chi tiết (dùng thuyết trình).
- `PROGRESS.md` — tiến độ và backlog.

## Tiến độ Dự án & Backlog

### ✅ Tính năng đã làm
- **Hệ thống tin nhắn cơ bản**: Gửi tin nhắn văn bản (Text) realtime trong Nhóm và DM.
- **Quản lý Tài khoản & Bảo mật**: Đăng nhập / Đăng ký, hash mật khẩu bằng BCrypt.
- **Truyền tải tệp tin (File Transfer)**: gửi/nhận file (ảnh, audio, video, tệp chung), cache cục bộ.
- **Kiến trúc mạng P2P Media**: Audio, Webcam, Screen Sharing qua UDP Multicast, ghép nối `FragmentBuffer`.
- **Thiết kế UI/UX Discord-like**: dark theme, 3-layer layout, Call bar, Group Live bar.
- **Server Console**: cửa sổ giám sát hoạt động server (login/logout, chat, call, live, file, lỗi), Start/Stop, chọn port.

### 🚧 Backlog / Đang Phát Triển
1. **Quản lý Nhóm và Kênh**: tạo nhóm, mời người, phân quyền, phân kênh (protocol đã có `CREATE_GROUP`/`GROUP_INVITE` nhưng **chưa có UI**).
2. **Nâng cấp UX/UI**: trạng thái online realtime, typing indicator, unread badge.
3. **Download theo chunk** cho file lớn (hiện đọc cả file vào RAM; trước demo giới hạn 10 MB).

> Chi tiết phân công và tiến độ cụ thể vui lòng tham khảo file [PROGRESS.md](./PROGRESS.md).
