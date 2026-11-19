# BRIEF — LANCord UI v2 (bàn giao & phản biện)

- **Ngày:** 2026-11-18 · **Rev 2** (đã tích hợp review bên ngoài)
- **Người viết:** dsh (agent) · **Chủ dự án:** Khang
- **Mục đích:** tài liệu **tự chứa** để (a) AI khác phản biện, (b) agent khác tiếp nhận thực thi. Không cần lịch sử chat.
- **Trạng thái:** plan đã duyệt; **chưa có dòng code Java nào của UI v2**. Mốc an toàn: tag **`v1-working`** tại commit `95c8637`.

---

## 0. Bản đồ tài liệu

| File | Vai trò |
|---|---|
| `BRIEF.md` (file này) | bối cảnh, quyết định, kế hoạch, phụ lục |
| `contracts.md` | **hợp đồng JSON + DB đã freeze** — không được lệch |
| `AGENT-HANDOFF.md` | hướng dẫn agent thực thi: luật cứng, prompt từng phase, DoD, bẫy |
| `design-system.md` | token, typography, kích thước, style control |
| `components.md` | 25 component + API + states |
| `screens-map.md` | 13 route, điều hướng, ma trận state |
| `wireframes.md` | ASCII từng màn + bảng `fx:id`/copy/hành vi |
| `tasks.md` | task theo phase (execution list) |
| `mockup-prompts.md` | *(optional)* prompt sinh ảnh — **không** dùng làm cổng duyệt |
| `spec.md` / `plan.md` / `verify.md` | spec, plan kỹ thuật, biên bản verify |

---

## 1. Bối cảnh dự án

LANCord: ứng dụng **chat + chia sẻ màn hình kiểu Discord chạy trong mạng LAN**, đồ án Network Programming (VKU). JavaFX client ↔ TCP server ↔ MySQL; media (webcam/mic/màn hình) đi thẳng P2P qua **UDP multicast**; server chỉ cấp IP multicast + tín hiệu điều khiển, **không** relay media.

| Hạng mục | Giá trị |
|---|---|
| Stack | Java 17 · JavaFX 21 · JPMS (`module-info.java`) · Maven wrapper (`.\mvnw.cmd`, **không** có `mvn` trên PATH) · MySQL 8 (JDBC thuần) |
| Thư viện | Jackson 2.17 · jBCrypt · webcam-capture 0.3.12 · AtlantaFX 2.0.1 · javafx-media/swing · slf4j-nop |
| Build | `.\mvnw.cmd clean package` → `target\LANCord.jar` |
| Chạy | `java -jar target\LANCord.jar` (client) · `… server` (server + console GUI) · `… server --headless --port N` |
| Test tự động | **Không có** (`src/test` trống) → verify = build + kịch bản tay |
| Git | HEAD `95c8637`; tag `v1-working`; working tree sạch (chỉ docs P0) |

---

## 2. Hiện trạng — đã làm được gì

### 2.1 Wire protocol & dữ liệu (đang đóng băng)

- TCP **newline-delimited JSON** UTF-8, port **mặc định 8888** (đổi được: `--port` > `LANCORD_PORT` > ô PORT ở client qua `Preferences` > 8888).
- **35 `MessageType`** (danh sách §11.1); tên field JSON là hợp đồng.
- UDP multicast `230.0.0.x:9999`, **header 12 byte**, `MAX_PAYLOAD` 1388.
- File: chunk **512 KiB**, trần **10 MB**.
- MySQL `lancord` — 6 bảng (`users`, `chat_groups`, `group_members`, `channels`, `messages`, `files`). File ở `server_storage/`, client tải về `client_downloads/{username}/`.

### 2.2 Server

`ServerMain` → `ServerRuntime` (start/stop/port) → `ServerManager` (online users, **cấp IP multicast theo channel**, `senderId`) → `ClientHandler` (1 thread/client, dispatch theo `MessageType`) → 4 `Repo` → MySQL.
Server Console (JavaFX): Start/Stop, ô port, chip `● MySQL OK`, bảng online, activity log 5.000 sự kiện / 24 `EventKind`, toggle ẩn nội dung tin, `--headless`. Quan sát qua `ServerEventBus` (queue chặn-trên) — `server.ui` không mở Socket, không gọi `Repo`.

### 2.3 Client (đang chạy được — v1)

Đăng nhập · đăng ký · chat General · DM · danh sách online · nhắn tin · gửi file/ảnh/audio/video · gọi thoại/video DM · share màn hình "Go Live" · nhiều luồng video trong DM.
UI v1: `login.fxml` (gộp login + register) · `main.fxml` 310 dòng · `MainController` **1.294 dòng** · `discord-theme.css` 461 dòng (**dark Discord**) · 5 component message + `MediaViewer`.

### 2.4 Tài liệu & quy trình

`AGENTS.md` · `.agents/context/{charter,architecture}.md` (Decision log #1–#23) · `.agents/rules/10…70` · `docs/flows/*` · `SYSTEM_ARCHITECTURE.md` · `UDP_P2P_FLOW.md` · `PROGRESS.md` · `WORKLOG.md` · `specs/002-server-console/`.
Quy trình: **plan → duyệt → code → verify bằng lệnh thật → báo cáo**; đổi schema/protocol/boundary phải ghi Decision log **trước**.

---

## 3. Nợ kỹ thuật đã biết

| # | Vấn đề | Bằng chứng |
|---|---|---|
| 1 | `MainController` 1.294 dòng; UI 1 file; không router/component | Decision #6 |
| 2 | Sidebar group hard-code `"General Channel"`; client chưa từng gửi `CREATE_GROUP`/`CREATE_CHANNEL`/`GROUP_INVITE` | grep `client/` = 0 match |
| 3 | Không có display name/avatar/email | `schema.sql` |
| 4 | DM call dùng `userId` làm `channelId` khi cấp multicast → trùng dải group | Decision #5 |
| 5 | Không heartbeat; session chết phát hiện bằng "login mới đá session cũ" | Decision #8 |
| 6 | Cấp IP multicast wrap 1→254, không thu hồi trong 1 phiên | `ServerManager.getMulticastIpForChannel` |
| 7 | UI gọi thẳng hạ tầng: `LoginController.connection.sendMessage(new Message(...))` | ~15 chỗ `MainController` |
| 8 | UI tĩnh trộn với logic — không xem được giao diện khi thiếu server | `initialize()` gọi network ngay |

---

## 4. Yêu cầu của chủ dự án

1. Đổi giao diện sang **trắng-xanh kiểu Zalo**.
2. **Đúng chuẩn JavaFX + FXML**: nhiều trang, component nhỏ, không file quá dài.
3. **UI tĩnh trước** — chưa nối logic; duyệt giao diện + luồng UI rồi mới thêm logic.
4. **Group**: tạo; join (chủ duyệt **hoặc** tự do); kick; kênh chat chung + **room riêng** (chat/share màn hình); giữ **General** cho mọi người.
5. **Bạn bè**: tìm group, tìm bạn, kết bạn; xem tin cũ; gửi tin cho người **offline**; online lại nhận **thông báo có tin mới**.
6. **Chat**: emoji, **sticker**, **ghi âm thoại**.
7. **User**: đổi tên + avatar, thêm mail, đổi mật khẩu — server gửi **mã qua mail**.
8. **Quên mật khẩu** → gửi mã tới mail **đã xác thực** → đặt mật khẩu mới.

---

## 5. Đã chốt (không bàn lại)

| Chủ đề | Chốt |
|---|---|
| Triển khai | UI v2 **song song** `client/ui/v2/**`, cờ `-Dlancord.ui=v2`; UI v1 đóng băng tới P11 |
| Bố cục | **3 cột**: rail 72 + sidebar 280 + content |
| Ngôn ngữ UI | **Tiếng Anh** (không ResourceBundle) |
| Theme | AtlantaFX light + token Zalo (`#0068FF`, `#E8ECF1`, `#DBEBFF`) |
| Font | Nhúng **Be Vietnam Pro** 4 weight (OFL) |
| Asset | **Placeholder** (logo "LC", sticker SVG/emoji) |
| DB | `migration/001_ui_v2.sql` **và** cập nhật `schema.sql`; ưu tiên migration, **không** DROP DB |
| Avatar | PNG/JPG ≤ 2 MB, **center-crop 1:1** (không dialog crop tương tác), server lưu `server_storage/avatars/` 256×256 |
| Room & media | Room = `channels.kind='ROOM'`, **1 IP multicast riêng** theo channel |
| SMTP | Gmail **App Password**, cấu hình trong **server console** + nút **Test connection**, lưu `Preferences`, env `LANCORD_SMTP_*` ưu tiên hơn |
| Gửi mail | **Tự viết SMTP `SSLSocket`** — không thêm dependency (ADR #21) |
| `--ui-shot` | Giữ **bản tối giản** (dev tool) để có ảnh bằng chứng mỗi phase |
| Ảnh mockup AI | **Không** dùng làm cổng duyệt; `mockup-prompts.md` chỉ để tham khảo |
| Typing / reaction | **Backlog** (không làm trong 12 phase) |
| Nhịp duyệt | Mỗi phase: build xanh + ảnh + **dừng chờ duyệt** |
| Mốc an toàn | Tag **`v1-working`** tại `95c8637` |

---

## 6. Kế hoạch

### 6.1 Nguyên tắc

| Nguyên tắc | Cách thực hiện |
|---|---|
| **UI-first** | P1–P7 chỉ `.fxml` + `.css` + controller + `MockBackend`; **0 dòng** TCP/MySQL/protocol mới |
| **Không phá v1** | UI mới ở `ui/v2`, bật bằng cờ; v1 nguyên vẹn để demo/chấm |
| **Không tái diễn 1.300 dòng** | Router + mỗi vùng 1 controller ≤ 250 dòng + component `fx:root` |
| **Seam 2 chiều** | request–response **và** `EventSubscription` (server push) + `onDispose()` |
| **Hợp đồng freeze** | `contracts.md` là nguồn duy nhất; lệch = ADR trước |
| **Mỗi phase một cổng** | Build + chạy từ JAR + ảnh + route churn 10× + chờ duyệt |

### 6.2 Decision log (đã ghi trong `.agents/context/architecture.md`)

| # | Quyết định |
|---|---|
| 11 | UI v2 song song + cờ `-Dlancord.ui=v2` |
| 12 | Service seam `api/*` (callback trên FX thread) + `MockBackend`/`NetworkBackend` |
| 13 | `ViewRouter` + `StackPane` host, `push/pop` |
| 14 | Room = `channel.kind='ROOM'`, IP multicast theo channel, header UDP không đổi |
| 15 | UI tiếng Anh, không i18n |
| 16 | *(đã bị #21 thay)* ~~jakarta.mail + angus-mail~~ |
| 17 | Cờ dev `--ui-shot` → PNG trong `build/ui-shots/` |
| 18 | Cấu hình SMTP trong server console, thao tác qua `ServerRuntime` |
| 19 | Reaction + typing → backlog |
| 20 | `api/*` thêm `EventSubscription` + `onDispose()` |
| 21 | SMTP tự viết `SSLSocket`, không dependency |
| 22 | Multicast pool `BitSet(255)` + thu hồi + namespace `DM:`/`CH:` |
| 23 | Cắt scope: 13 màn, gộp Settings/Group page, bỏ wizard 3 bước, bỏ P12 |

### 6.3 Phase (12 phase)

| # | Nội dung | Loại | Ảnh duyệt |
|---|---|---|---|
| **P0** | Tài liệu: brief, contracts, handoff, design-system, components, screens-map, wireframes, tasks, verify | docs | — (đã xong) |
| **P1** | `contracts.md` áp vào code: `api/*` 2 chiều + `MockData`/`MockBackend` + token CSS + font + `Icon` + 10 component nền + styleguide + `--ui-shot` + `ClientMain` cờ | UI/nền | `style-guide.png` |
| **P2** | Auth **3 trang** (Sign in · Sign up · Reset password 3 state) | UI | 3 ảnh |
| **P3** | Shell: router + rail + 5 sidebar variant + welcome + loading/empty/disconnected | UI | 4 ảnh |
| **P4** | Chat: DM · group text · room; bubble · composer · emoji/sticker/attach/voice bar | UI | 4 ảnh |
| **P5** | **Friends** (All/Online/Pending + Add dialog) · Search (people+groups) · Notifications · Toast/Badge | UI | 5 ảnh |
| **P6** | **Groups**: Discover · Create dialog 1 bước · Group page 5 tab · Channel/Room rows · Create room | UI | 6 ảnh |
| **P7** | **Settings 3 pane** (Profile/Security/Preferences) + center-crop avatar + IncomingCall/CallWindow | UI | 4 ảnh |
| — | **Hết P7 = UI tĩnh hoàn chỉnh → chờ duyệt mới sang P8** | | |
| P8 | Account logic: migration · protocol account · `MailService` SSLSocket · tab SMTP console · profile/email/password/forgot | logic | kịch bản |
| P9 | Friends + unread + thông báo khi online lại + seen | logic | kịch bản |
| P10 | Groups/rooms/kick + **allocator multicast (ADR #22)** + media theo room | logic | kịch bản |
| P11 | Ghi âm WAV thật + sticker thật + **retire UI v1** + docs/báo cáo | logic | kịch bản |
| — | Backlog: reaction thả tim, typing indicator, dark mode, i18n, upload resume | — | — |

### 6.4 Cấu trúc thư mục

Xem `AGENT-HANDOFF.md` §4 (đầy đủ, kèm `module-info` cần thêm).

### 6.5 Design token (rút gọn — chi tiết ở `design-system.md`)

`-zc-blue #0068FF` · `-zc-blue-soft #DBEBFF` · `-zc-bubble-ink #14223A` · `-zc-canvas #FFFFFF` · `-zc-backdrop #E8ECF1` · `-zc-surface-1/2 #F4F5F7/#EBEDF0` · `-zc-divider #E4E6EB` · `-zc-ink #1A1A1A` / `-zc-ink-2 #6B7280` / `-zc-ink-3 #9AA0AA` · `-zc-danger #F5325B` · `-zc-success #18A957` · `-zc-warning #FF9500`.

---

## 7. Hợp đồng sẽ thay đổi (P8–P11)

**Nguồn duy nhất: [`contracts.md`](contracts.md).** Tóm tắt:

- **Schema**: 5 bảng ALTER (`users`, `chat_groups`, `group_members`, `channels`, `messages`) + 3 bảng mới (`verification_codes`, `friendships`, `conversation_reads`) + 1 index unread. Bảng `message_reactions` để sẵn cho backlog.
- **Protocol**: ~28 `MessageType` **mới** (Group / Friends / Chat-unread / Account). 35 hằng cũ **không đổi**. `CREATE_GROUP` mở rộng additive.
- **DTO**: 13 loại (`User`, `ProfileView`, `GroupSummary`, `GroupDetail`, `ChannelItem`, `ConversationItem`, `ChatMessage`, `MemberItem`, `JoinRequestItem`, `FriendItem`, `FriendRequestItem`, `NotificationItem`, `RoomState`).
- **Unread**: `conversation_reads.last_read_message_id` + `COUNT(messages WHERE type=? AND receiver_id=? AND sender_id<>me AND id>last_read_id)` — **không** dùng counter.
- **Multicast**: namespace `"DM:min_max"` / `"CH:channelId"`, pool 254, thu hồi khi rời/ngắt.

---

## 8. Rủi ro

| Rủi ro | Chặn |
|---|---|
| **Rò rỉ listener / nhân đôi tin nhắn khi chuyển route** | `onDispose()` bắt buộc; DoD "chuyển route 10× không nhân đôi" |
| **Rò rỉ media** (mic/multicast socket không đóng khi rời room) | dispose đóng `TargetDataLine`/`MulticastSocket`; test rời room 5 lần |
| **Resource không load trong fat JAR** (font/CSS/FXML/SVG) | chỉ dùng `getResource`/`getResourceAsStream`; DoD chạy `java -jar` mỗi phase |
| **OOM khi decode ảnh/avatar** | `new Image(url, w, h, true, true, true)`; avatar 96 → decode 96 |
| Ảnh mockup ≠ CSS thật | **Bỏ** ảnh làm cổng duyệt; wireframe + token là chuẩn |
| Emoji JavaFX render xấu | test P1; fallback Twemoji PNG nếu có bằng chứng |
| Jakarta Mail + JPMS | **đã loại** bằng ADR #21 |
| IP multicast wrap 254 / trùng DM | ADR #22 bắt buộc ở P10 |
| UI v2 phình | controller ≤ 250 dòng; review số dòng mỗi phase |
| Mất dữ liệu khi migration | chỉ `ALTER`/`CREATE IF NOT EXISTS`; `mysqldump` trước khi chạy |

---

## 9. Các điểm từng tranh luận — nay đã chốt

| Điểm | Kết luận | Áp dụng |
|---|---|---|
| ① Service seam | **Giữ**, nhưng phải **2 chiều** (thêm `EventSubscription` + `onDispose`) | ADR #20; task P1 |
| ② P0 riêng hay gộp P1 | **P0 riêng** (đã xong); **bỏ** bước sinh 32 ảnh mockup | P1 bắt đầu ngay sau khi docs cập nhật |
| SMTP | `SSLSocket` thuần thay `jakarta.mail` | ADR #21 |
| Cắt scope | 24 → 13 màn, gộp settings/group page, bỏ wizard 3 bước, bỏ P12 | ADR #23 |
| `--ui-shot` | **Giữ** bản tối giản (~60 dòng) vì cần ảnh bằng chứng mỗi phase | ADR #17 (thu hẹp phạm vi) |
| Mốc an toàn | Tag `v1-working` | đã tạo, trỏ `95c8637` |

---

## 10. Kết quả phản biện bên ngoài (đã tích hợp)

| # | Câu hỏi | Kết luận của reviewer | Áp dụng |
|---|---|---|---|
| 1 | UI v2 song song? | Đáng làm, an toàn hơn branch/refactor trực tiếp | giữ #11 |
| 2 | Seam + threading? | Callback trên FX thread; **phải thêm subscribe/onEvent** | ADR #20 |
| 3 | VBox vs ListView? | **VBox + 50 tin + "Load older"**; ListView dễ lỗi cuộn/chiều cao | P4 |
| 4 | `channels.kind='ROOM'`? | Hợp lý, tái dùng multicast + history; đảm bảo không trộn tin room vào kênh text | contracts §4 |
| 5 | Multicast? | Không đổi header; `BitSet` pool + thu hồi + namespace DM/CH | ADR #22 |
| 6 | App Password trong `Preferences`? | Chấp nhận cho đồ án; env ưu tiên; dev-mode in OTP | ADR #18/#21 |
| 7 | Mail: jakarta vs tự viết? | **Tự viết `SSLSocket`** | ADR #21 |
| 8 | Unread? | `conversation_reads` + `COUNT` (thêm điều kiện ngữ cảnh) | contracts §2.3 |
| 9 | Thứ tự phase? | **Friends trước Groups** | P5/P6 và P9/P10 |
| 10 | Tiêu chí done? | Thêm route-churn 10× + test chạy từ JAR | `verify.md` §DoD |

**Rủi ro reviewer bổ sung** (đã vào §8): rò rỉ listener/media khi chuyển route; resource trong fat JAR; OOM decode ảnh.
**Điểm reviewer đề nghị cắt** (đã cắt): 32 ảnh mockup, wizard 3 bước, 3 màn settings riêng, 4 màn group riêng, crop tương tác, P12.

---

## 11. Phụ lục

### 11.1 35 `MessageType` hiện có

`LOGIN, LOGIN_RESP, REGISTER, REGISTER_RESP, ONLINE_USERS_UPDATE, CREATE_GROUP, CREATE_GROUP_RESP, GROUP_INVITE, GROUP_INVITE_RESP, CREATE_CHANNEL, CREATE_CHANNEL_RESP, SEND_DM, SEND_GROUP_MSG, NEW_MESSAGE_NOTIFY, UPLOAD_FILE_INIT, UPLOAD_FILE_RESP, FILE_CHUNK, FILE_UPLOAD_COMPLETE, DOWNLOAD_FILE_REQ, DOWNLOAD_FILE_RESP, STREAM_START, STREAM_STARTED, ERROR, GET_CHAT_HISTORY, CHAT_HISTORY_RESP, FILE_UPLOAD_NOTIFY, GET_FILES_IN_CONTEXT, FILES_IN_CONTEXT_RESP, CALL_REQUEST, CALL_INCOMING, CALL_ACCEPT, CALL_REJECT, CALL_REJECTED, STREAM_STOP, STREAM_STOPPED`

### 11.2 Schema hiện tại (trước migration)

```sql
users(id, username UNIQUE, password_hash, created_at)
chat_groups(id, name, created_by, created_at)
group_members(group_id, user_id, joined_at)            -- PK(group_id, user_id)
channels(id, group_id, name, created_at)
messages(id, sender_id, type ENUM('DM','GROUP'), receiver_id, content, created_at)
files(id, uploader_id, context_type, context_id, original_name, stored_name, file_size, created_at)
```

### 11.3 Lệnh kiểm chứng hiện trạng

```powershell
.\mvnw.cmd -q compile                     # exit 0 (2026-11-18 16:35)
git log --oneline -3                      # 95c8637, 482f53d, 669ea06
git rev-list -n 1 v1-working              # 95c8637861b5c3ce2655504221b8e0362c2a0406
Select-String -Path src\main\java\edu\vku\lancord\client\**\*.java -Pattern 'CREATE_GROUP'   # 0 match
(Select-String -Path src\main\java\edu\vku\lancord\common\protocol\MessageType.java `
   -Pattern '^\s+[A-Z][A-Z0-9_]+').Count  # 35
```
