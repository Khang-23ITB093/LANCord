# Spec — UI v2 (Zalo light theme) + nhóm/room, bạn bè, tài khoản

> `specs/003-ui-v2/spec.md` · viết **trước** khi code · thay thế dần UI Discord-dark hiện tại.

## 1. Vì sao

UI hiện tại là dark theme kiểu Discord, dồn trong `main.fxml` (310 dòng) + `MainController` (1.294 dòng), không có router/component tái dùng nên không thể mở rộng thêm group/room/bạn bè. Đồng thời sản phẩm còn thiếu: tạo & join group có duyệt, kick, room riêng, bạn bè, thông báo tin nhắn khi online lại, emoji/sticker/ghi âm, đổi tên/avatar/mail/mật khẩu, quên mật khẩu.

Mục tiêu của feature này: **giao diện trắng-xanh kiểu Zalo, nhiều trang, component nhỏ, chạy được bằng dữ liệu giả trước**, rồi mới cắm logic server ở các phase sau.

## 2. Phạm vi

**Trong phạm vi**
- UI v2 song song: `client/ui/v2/**` (FXML + CSS + controller + mock), bật bằng `-Dlancord.ui=v2`.
- **13 màn + 8 overlay + 6 dialog** (Rev 2, ADR #23): Auth (3), Shell/Welcome (1), Chat (3: DM/group/room), Friends/Search/Notifications (3), Groups (2: Discover + Group page 5 tab), Settings (1: 3 pane). Chi tiết `screens-map.md`.
- Design system: token Zalo, font Be Vietnam Pro, icon SVGPath, 25 component tái dùng.
- Router + `AppState` + service seam **2 chiều** (`api/*` request–response **và** `EventSubscription`) + `MockBackend` + `onDispose()`.
- **`contracts.md` freeze** trước khi viết `MockData`: 13 DTO, ~28 `MessageType` mới, 5 ALTER + 3 bảng mới.
- Hợp đồng dữ liệu/protocol cho P8–P11: group join policy/role/kick, room = channel, friends, unread/offline notify, profile/email/password/forgot, voice/sticker.
- Migration `migration/001_ui_v2.sql` + cập nhật `schema.sql`; allocator multicast mới (ADR #22); SMTP tự viết `SSLSocket` (ADR #21).

**Ngoài phạm vi**
- Dark mode, i18n/ResourceBundle, reaction + typing (P12 optional), threads/reactions/pinned/search-trong-tin-nhắn, E2E, mobile/web, voice N–N mesh, >10 client.
- Xoá UI cũ (`MainController`, `main.fxml`, `discord-theme.css`) — chỉ làm ở P11 **sau khi có duyệt xoá**.
- Đổi layout header UDP 12 byte, `MAX_PAYLOAD`, chunk 512 KiB, multicast `230.0.0.x:9999`.

## 3. Kịch bản chấp nhận (Given/When/Then)

```gherkin
Scenario: Xem giao diện không cần server
  Given client chạy với -Dlancord.ui=v2 và không có server/MySQL
  When  mở app
  Then  màn Sign in hiển thị đúng theme trắng-xanh, không có exception FXML
  And   đăng nhập bằng tài khoản demo (mock) vào được App shell
  And   mọi danh sách có dữ liệu mẫu, có chip "MOCK" trên title bar

Scenario: Gửi tin trong UI tĩnh
  Given đang mở hội thoại DM với "bob"
  When  gõ "hello" và Enter
  Then  bubble của mình xuất hiện ngay, màu #DBEBFF, tail góc dưới-phải 5px
  And   ô nhập rỗng, thread auto-scroll xuống cuối
  And   không có lời gọi TCP nào (log không có kết nối)

Scenario: Join group cần duyệt
  Given group "VKU Network" có join_policy = APPROVAL, tôi chưa là member
  When  bấm "Request to join"
  Then  nút đổi thành "Requested" và card hiện chip "Pending"
  And   ở góc chủ nhóm, màn Join requests có row của tôi
  When  chủ nhóm bấm "Approve"
  Then  row biến khỏi Join requests và xuất hiện trong Members với role MEMBER

Scenario: Kick thành viên
  Given tôi là OWNER của group
  When  mở menu ⋯ của một member và chọn "Kick"
  Then  hiện dialog xác nhận
  When  xác nhận
  Then  row member biến mất, toast "kicked", số member giảm 1

Scenario: Thông báo tin nhắn khi online lại (P9)
  Given bob offline, tôi gửi 2 tin DM cho bob
  When  bob đăng nhập
  Then  bob thấy banner/toast "You have 2 new messages"
  And   badge đỏ trên rail và trên row hội thoại
  When  bob mở hội thoại
  Then  badge về 0 và người gửi thấy "Seen"

Scenario: Quên mật khẩu (P8)
  Given tài khoản đã có email đã xác thực
  When  chọn "Forgot password" và nhập username
  Then  server gửi mã 6 số tới email, màn OTP hiện đếm ngược 10 phút
  When  nhập đúng mã và mật khẩu mới
  Then  đăng nhập bằng mật khẩu mới thành công, mã cũ không dùng lại được

Scenario: Room riêng
  Given group có room "Room A"
  When  tôi join room và bật share màn hình
  Then  client khác cùng room thấy stream, người ở kênh text không thấy
  And   mỗi room dùng một IP multicast riêng
```

## 4. Ảnh hưởng protocol / dữ liệu

- **`MessageType` mới:** ~28 hằng, chia 4 nhóm — Group (`GROUP_SEARCH_*`, `GROUP_JOIN_*`, `GROUP_MEMBERS_*`, `GROUP_KICK*`, `GROUP_LEAVE`, `GROUP_SETTINGS_UPDATE`, `CHANNEL_LIST_*`, `ROOM_JOIN/LEAVE/STATE`), Friends (`USER_SEARCH_*`, `FRIEND_*`), Chat/unread (`GET_CONVERSATIONS`, `CONVERSATIONS_RESP`, `MARK_READ`, `UNREAD_UPDATE`, `READ_RECEIPT`), Account (`PROFILE_UPDATE*`, `AVATAR_SET`, `EMAIL_BIND_*`, `PASSWORD_CHANGE_*`, `FORGOT_PASSWORD_*`). Chi tiết ở `plan.md` §3.
- **Field JSON mới:** `joinPolicy`, `isPublic`, `role`, `status`, `kind`, `unreadCount`, `lastMessage`, `displayName`, `avatarPath`, `email`, `emailVerified`, `code`, `newPassword`, `stickerId`, `durationMs`.
- **Đổi `schema.sql`:** có — 5 bảng ALTER + 3–4 bảng mới (`verification_codes`, `friendships`, `conversation_reads`, `message_reactions`). Migration `migration/001_ui_v2.sql`; **không** DROP DB.
- **Vì thế phải thêm Decision log** vào `.agents/context/architecture.md`: **có** — #11–#19 (xem `plan.md` §3).

## 5. Câu hỏi mở (đã chốt hết — Rev 2)

| Câu hỏi cũ | Chốt |
|---|---|
| ① Giữ service seam? | **Giữ**, nhưng phải **2 chiều** (`EventSubscription` + `onDispose`) — ADR #20 |
| ② P0 riêng hay gộp P1? | **P0 riêng** (xong); P1 làm ngay sau |
| Multicast wrap 254 | Pool `BitSet(255)` + thu hồi + namespace DM/CH — ADR #22 |
| App Password trong `Preferences` | Chấp nhận; env ưu tiên; dev-mode in OTP — ADR #18/#21 |
| `schema_version`? | **Không** thêm bảng version; chạy tay `migration/001_ui_v2.sql` theo hướng dẫn trong file |
| Ảnh mockup có phải cổng duyệt? | **Không** — bỏ (ADR #23) |
| P12 reaction/typing? | **Backlog**, không thuộc 12 phase |
