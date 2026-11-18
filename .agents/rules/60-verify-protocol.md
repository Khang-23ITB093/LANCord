---
name: 60-verify-protocol
description: >-
  Kịch bản verify thủ công nhiều client trên LAN, checklist trước demo, và quy tắc
  cập nhật sơ đồ luồng khi đổi protocol.
trigger: model_decision
---

# Verify protocol

Không có test tự động (`src/test` chưa tồn tại). Vì vậy "xong" phải được chứng minh bằng **build + kịch bản chạy tay**.

## 1. Build (mọi thay đổi)

```powershell
.\mvnw.cmd clean package          # phải BUILD SUCCESS, không warning mới
java -jar target\LANCord.jar      # client mở được màn login
java -jar target\LANCord.jar server            # server mở CỬA SỔ CONSOLE, trạng thái "Đã dừng"
java -jar target\LANCord.jar server --headless --port 8890   # console-only, không cửa sổ
```

## 1b. Server Console (kịch bản đầy đủ: `specs/002-server-console/verify.md`)

1. Cửa sổ console mở, hiện `● MySQL OK` (hoặc `● MySQL chưa kết nối` nếu DB tắt), Port `8888`.
2. Bấm **Start** → `SERVER_START`; client login → `LOGIN_OK` + user xuất hiện ở bảng "Đang online"; tắt client → `CLIENT_DISCONNECT`.
3. Chat DM/Group → `CHAT_DM`/`CHAT_GROUP` đúng người gửi→nhận; bật **Ẩn nội dung tin nhắn** → `(nội dung đang ẩn)`.
4. Upload file 5 MB → **đúng 2 dòng** (`FILE_UPLOAD_START`, `FILE_UPLOAD_DONE`), UI không đứng, `bỏ 0`.
5. Login sai mật khẩu → `LOGIN_FAIL`; login trùng tài khoản đang online → `SESSION_REPLACED`.
6. **Stop** rồi **Start** lại cùng port → bảng online rỗng ngay sau Stop, client login lại được.
7. Đổi port (vd 8890) + client nhập port 8890 → vào được; client để trống port → 8888.
8. Mở server thứ hai cùng port → `SERVER_ERROR` "Port ... đang bị chiếm", app không thoát.

## 2. Kịch bản 3 client (1 máy)

1. Chạy server (MySQL đã bật, `schema.sql` đã nạp).
2. Mở 2 cửa sổ client, login `alice` / `bob`.
3. Chat General: alice gửi "xin chào" → bob thấy trong ≤1s, **giữ nguyên dấu tiếng Việt**.
4. DM: alice → bob, gửi 1 tin + 1 ảnh → bob thấy đúng thứ tự, ảnh mở được.
5. File: upload 1 file ~5MB → cả 2 tải về được, UI **không đứng** trong lúc tải.
6. Go Live: alice share màn hình → bob thấy hình; alice stop → bob hết thấy, không kẹt "đang live".
7. Call: alice gọi bob → bob accept → thấy camera 2 chiều; alice end → cả 2 về trạng thái sạch, **không lộ tin nhắn DM cũ**.
8. Đóng 1 client đột ngột (Task Manager) → client kia vẫn chat được; login lại **không** báo "already online".

## 3. Kịch bản 2 máy LAN (gate trước demo)

- [ ] Cùng subnet, ping được nhau.
- [ ] Firewall: cho phép `java.exe` ở mạng **Private** trên **cả 2 máy** (TCP 8888, UDP 9999).
- [ ] Client nhập IP LAN của server ở màn login (không dùng `127.0.0.1`).
- [ ] Nếu mạng có VPN/VirtualBox/Hyper-V: kiểm tra client đang bind đúng NIC LAN (log tên NIC khi join multicast).
- [ ] Wi-Fi có "AP isolation" / IGMP snooping → multicast không qua được; ghi nhận và thử cáp LAN.
- [ ] Kết quả ghi vào `PROGRESS.md` kèm ngày + commit.

## 4. Quy tắc flow doc (không lệch code)

- Mọi thay đổi `MessageType`, `ClientHandler`, `MainController` → cập nhật `docs/flows/message-catalog.md` **trong cùng commit**.
- Trong flow doc chỉ ghi `Class.method`, **không** ghi số dòng (số dòng trôi ngay sau 1 commit).
- Đầu mỗi file flow ghi `Kiểm tra lần cuối: YYYY-MM-DD @ sha`.
- Điều chưa đúng (message dùng nhiều nghĩa, type chết) ghi vào `docs/flows/message-catalog.md` mục **Đã biết là sai**, không vẽ sơ đồ theo ý định.
- Kiểm tự động: số dòng bảng catalog phải bằng số hằng của enum —

```powershell
(Select-String -Path src\main\java\edu\vku\lancord\common\protocol\MessageType.java -Pattern '^\s+[A-Z][A-Z0-9_]+').Count
```

## 5. Trước khi báo xong

- [ ] `BUILD SUCCESS`
- [ ] Kịch bản 1 (hoặc lý do không chạy được)
- [ ] Server console mở được, `--headless` vẫn chạy (kịch bản 1b)
- [ ] Flow doc/catalog cập nhật nếu có đổi protocol
- [ ] `PROGRESS.md` cập nhật nếu tiến độ đổi
- [ ] Không có `catch {}` mới, không hard-code mới
