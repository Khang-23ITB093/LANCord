# Spec — Server Console

> `specs/002-server-console/spec.md` · tạo **2026-11-06** trước khi viết code.
> Duyệt: Khang (plan trình ngày 2026-11-06). Skill dùng khi lập plan: `change-impact`.

## 1. Vì sao

Server hiện chỉ in `System.out` và không có cách nào thấy client đang làm gì: ai đăng nhập, chat gì, có đang gọi/live không, lỗi gì.
Khi demo và viết báo cáo phải mở nhiều terminal mới đoán được chuyện gì đang xảy ra trên server.
Cần một cửa sổ giám sát chạy ngay trên máy server.

## 2. Phạm vi

**Trong phạm vi**
- Cửa sổ JavaFX (FXML + controller) mở khi chạy `java -jar LANCord.jar server`; `server --headless` giữ nguyên hành vi console cũ.
- Bảng hoạt động realtime: kết nối/ngắt, login/logout (kể cả login sai), đăng ký, chat DM/Group (kèm nội dung 120 ký tự), upload/download file, Go Live, call, lỗi server.
- Lọc theo nhóm sự kiện + ô tìm text; checkbox **ẩn/hiện nội dung tin nhắn**; tạm dừng cuộn; xoá log.
- Bảng user đang online (id, tên, IP, giờ vào) + thanh đếm (login, tin nhắn, call, live, file, lỗi, uptime, số sự kiện bị bỏ).
- Chọn **port TCP** trước khi Start; nút Start/Stop server trên UI.
- Client có ô nhập port ở màn login (mặc định 8888) để dùng được server ở port khác.

**Ngoài phạm vi**
- Kick user, ghi log ra file, bảng lịch sử hoạt động trong MySQL.
- Relay/ghi lại media UDP, xem nội dung hình/tiếng của client.
- Đăng nhập / phân quyền admin cho cửa sổ server.
- Đổi `MessageType`, đổi `schema.sql`, đổi multicast `9999`, đổi layout header UDP.

## 3. Kịch bản chấp nhận (Given/When/Then)

```gherkin
Scenario: Thấy đăng nhập
  Given server console đang chạy và đã Start ở port 8888
  When  client alice đăng nhập
  Then  bảng Hoạt động có dòng LOGIN_OK cho alice và bảng Online có alice

Scenario: Ẩn nội dung tin nhắn
  Given checkbox "Ẩn nội dung tin nhắn" đang bật
  When  alice gửi DM cho bob
  Then  dòng CHAT_DM hiện khang → bob nhưng nội dung là "(nội dung đang ẩn)"

Scenario: Đổi port
  Given server đã Stop
  When  chọn port 8890 rồi Start, client nhập 127.0.0.1 + port 8890
  Then  client kết nối được, console hiện CLIENT_CONNECT và LOGIN_OK

Scenario: Port bị chiếm
  Given đã có 1 server đang chạy ở port 8888
  When  mở server thứ hai và Start ở port 8888
  Then  console hiện SERVER_ERROR "Port 8888 đang bị chiếm", app không thoát, nút Start bật lại

Scenario: Không flood khi upload lớn
  Given 3 client đang online
  When  alice upload file 5 MB
  Then  bảng chỉ có FILE_UPLOAD_START và FILE_UPLOAD_DONE, UI vẫn phản hồi, dropped = 0

Scenario: Stop rồi Start lại
  Given server đang chạy với 2 client online
  When  bấm Stop rồi Start lại cùng port
  Then  bảng Online rỗng ngay sau Stop, client login lại được, không còn user ma
```

## 4. Ảnh hưởng protocol / dữ liệu

- `MessageType` mới hoặc đổi nghĩa: **không**
- Field JSON mới: **không**
- Đổi `schema.sql`: **không** — log hoạt động chỉ nằm trong RAM (tối đa 5.000 dòng)
- Port TCP: **có** — mặc định 8888, chọn được khi khởi chạy
- Module boundary: **có** — thêm `server.observe` + `server.ui`
- Vì thế **phải** thêm dòng Decision log vào `.agents/context/architecture.md`: **có — đã thêm #9 và #10 ngày 2026-11-06, trước khi sửa code**

## 5. Câu hỏi mở

- Có cần log bền (file hoặc bảng DB) để trích vào báo cáo sau này không? Hiện chốt **không**; nếu cần thì là feature riêng.
- Upload dở dang / file "ma" (open question của charter) — không thuộc feature này.
