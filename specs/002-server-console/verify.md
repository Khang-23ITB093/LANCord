# Verify — Server Console

> `specs/002-server-console/verify.md`. Điền **bằng kết quả thật**, không điền sau khi đã "chắc là chạy được".

- **Ngày:** 2026-11-06
- **Commit:** chưa commit (working tree, HEAD `669ea06`)
- **Người chạy:** agent (DSH) — không có màn hình, nên các bước cần nhìn/thao tác GUI đánh dấu **chưa chạy**

## Build

```text
$ .\mvnw.cmd clean package
[INFO] Replacing E:\Program Files\Network Programming\LANCord\target\LANCord.jar with ...-shaded.jar
[INFO] BUILD SUCCESS
[INFO] Total time:  7.506 s
[INFO] Finished at: 2026-11-06T14:44:40+07:00
```

Kết quả: **BUILD SUCCESS**. Warning chỉ là `maven-shade-plugin` báo trùng `MANIFEST.MF`/`reflectionconfig.json` giữa các jar — có từ trước, không phải warning của code mới (không có warning compiler).

## Khởi tạo GUI (không cần chuột)

| Kiểm tra | Thực tế | Đạt |
|---|---|---|
| `java -jar target\LANCord.jar server --port 8894` | process sống 9 s, stderr **không** có `Exception`/`LoadException` → FXML + CSS + `initialize()` chạy được | ✅ |
| `java -jar target\LANCord.jar` (client) | process sống 9 s, stderr không có `Exception` → `login.fxml` (thêm ô PORT) load được | ✅ |

## Kịch bản đã chạy

| # | Kịch bản | Kỳ vọng | Thực tế | Đạt |
|---|---|---|---|---|
| 1 | `java -jar target\LANCord.jar server --port 8892` | cửa sổ mở, MySQL báo đúng trạng thái, chưa listen | process sống sau 10 s, **không** có `Exception in Application start method`, port 8892 chưa LISTENING; không thấy được cửa sổ vì agent không có màn hình | 🟡 một phần |
| 2 | Bấm Start, 2 client login | `SERVER_START`, 2 `LOGIN_OK`, bảng online có 2 user | chưa chạy (cần click GUI + MySQL) | ❌ |
| 3 | Chat + checkbox ẩn nội dung | `CHAT_DM`/`CHAT_GROUP`, che `(nội dung đang ẩn)` | chưa chạy | ❌ |
| 4 | Upload 5 MB | đúng 2 dòng, UI không đứng, `bỏ 0` | chưa chạy | ❌ |
| 5 | Go Live + Call video | `LIVE_START/STOP`, `CALL_REQUEST/ACCEPT` | chưa chạy | ❌ |
| 6 | Login sai / login trùng | `LOGIN_FAIL` / `SESSION_REPLACED` | chưa chạy | ❌ |
| 7 | Stop → Start lại | bảng online rỗng, không user ma | chưa chạy | ❌ |
| 8 | Server port 8890 + client port 8890 | vào được; trống = 8888 | chưa chạy (mới kiểm phần server bind) | ❌ |
| 9 | 2 server cùng port | `SERVER_ERROR` "Port ... đang bị chiếm" | chưa chạy | ❌ |
| 10 | `server --headless --port 8890` | chỉ console, vẫn nhận client | **Đạt**: `netstat` có `0.0.0.0:8890 LISTENING`, `TcpClient.Connect` = True, console in `Khởi động · server · port 8890 · tối đa 50 client` (tiếng Việt UTF-8 đúng) | ✅ |
| 11 | Client giả gửi `LOGIN` khi MySQL tắt | `CLIENT_CONNECT` + `INTERNAL_ERROR`, client nhận `ERROR` | **Đạt**: console in `[..] Kết nối · 127.0.0.1` và `[..] Lỗi xử lý · chưa đăng nhập · type=LOGIN · com.mysql.cj.jdbc.exceptions.CommunicationsException...`; client nhận `{"type":"ERROR","payload":"Internal server error"}` | ✅ |

## Chưa kiểm được

- Toàn bộ thao tác chuột trên GUI (Start/Stop, đổi port, checkbox ẩn nội dung, lọc, xoá log) — agent không có màn hình.
- Mọi kịch bản cần MySQL sống (login thật, chat, call, live, upload) — máy chạy kiểm tra không có MySQL.
- 2 máy LAN thật (multicast) — chưa có máy thứ 2.

## Ghi chú / lỗi phát hiện thêm

- Console Windows mặc định không phải UTF-8 → tiếng Việt trong chế độ `--headless` bị in thành `?`. Đã sửa bằng `ServerMain.forceUtf8Console()`.
- `Preferences` không ghi được registry trong môi trường bị hạn chế (`error code 5`) → đọc/ghi port được bọc `try/catch`, chỉ log cảnh báo, không làm kẹt nút Start.
- JavaFX in `WARNING: Unsupported JavaFX configuration: classes were loaded from 'unnamed module'` — có từ trước (chạy từ shade jar trên classpath), không phải warning mới.
