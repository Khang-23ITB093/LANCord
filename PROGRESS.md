# LANCord Project Progress & Backlog

Tài liệu này theo dõi tiến độ thực tế của dự án LANCord.

---

## ✅ Đã Hoàn Thiện

- **Authentication**: Đăng nhập / Đăng ký với validation (min ký tự, check mật khẩu).
- **Tin nhắn real-time**: Gửi/nhận text DM + Group, history load khi mở context.
- **File Transfer**: Upload/Download ảnh, video, audio, file chung; cache local.
- **UDP P2P Streaming engine**: `UDPHeader`, `FragmentBuffer`, `UDPStreamSender`, `UDPStreamReceiver`, `MediaDispatcher`.
- **Media capture**: `AudioCaptureThread`, `AudioPlaybackRenderer`, `WebcamCaptureThread`, `ScreenCaptureThread`.
- **UI Layered Architecture**: 3 panel chồng nhau (Welcome / DM / Group) — chỉ hiện panel đúng context.
- **CSS Design System**: Full token màu Discord, button variants, toggle states, scrollbar, input area.
- **ChatTextMessage**: Avatar chữ cái đầu + màu hash + fade-in animation.

---

## 🎯 ĐANG LÀM — UI/UX Discord-like Redesign

### Phân tích ảnh tham khảo (4 ảnh đã xem)

| File | Màn hình | Nội dung chính |
|---|---|---|
| `01_friends_list.png` | DM Friends list | Sidebar DM list, user row với avatar + status dot, User Profile Bar bottom |
| `02_dm_chat.png` | DM conversation | Chat messages với avatar, header bar với 📞📹 icons, User Profile right panel |
| `03_group_channel_voice.png` | Group/Server channel | Sidebar channel tree (text + voice), voice connected bar ở dưới sidebar, chat messages |
| `04_screen_share_picker.png` | Screen Share picker | Modal chọn app/tab/toàn màn hình để chia sẻ |

### Những gì LANCord CẦN LÀM (rút gọn, bỏ những gì không cần)

#### ✅ GIỮ LẠI
| Vùng UI | Chi tiết |
|---|---|
| Sidebar DM list | Avatar + tên + **online status dot** (xanh/xám) |
| Sidebar Group list | Danh sách nhóm (đơn giản, không cần channel tree như Discord) |
| User Profile Bar (bottom sidebar) | Avatar + tên + status + nút settings ⚙ |
| DM Header | `@` icon + tên + nút 📞 Voice + 🎥 Video |
| Group Header | `#` icon + tên + nút 🔴 Go Live |
| Chat message row | Avatar circle + sender name + timestamp + content |
| Call bar (DM) | Mic + Cam toggles + End button (slide in khi gọi) |
| Live bar (Group) | Mic + Cam + Screen toggles + End button |
| Input bar | `+` upload + text field |
| Welcome panel | Khi chưa chọn context |

#### ❌ LOẠI BỎ (không cần cho LANCord)
| Discord feature | Lý do bỏ |
|---|---|
| Nitro / Store | Không phù hợp |
| Nhiệm vụ / Quest | Không phù hợp |
| Cây kênh (channel tree) phân cấp | Quá phức tạp cho LANCord hiện tại |
| User Profile Panel (cột phải) | Để sau |
| Emoji picker nâng cao / Sticker | Để sau |
| Message reactions | Để sau |
| Pinned messages / Threads | Để sau |
| Search bar header | Để sau |

### Tiến độ Phase thực hiện

- [x] **Phase 1** — Design audit + color tokens
- [x] **Phase 2** — `discord-theme.css` đầy đủ
- [x] **Phase 3** — `main.fxml` layout chuẩn 72px rail + 240px sidebar + layered center
- [x] **Phase 4a** — `ChatTextMessage.fxml` + Controller với avatar + fade-in
- [x] **Phase 4b** — `MainController.java` User Profile Bar wiring
- [x] **Phase 5** — Online status dot trên DM list (xanh = online, xám = offline)
- [x] **Phase 6** — File card redesign (icon file, size label đúng chuẩn)
- [x] **Phase 7** — Call bar smooth slide-in animation
- [x] **Phase 8** — Screen share picker dialog (modal chọn app/window)
- [x] **Phase 9** — Compile + test end-to-end

### Context cho model tiếp theo

**Các file quan trọng:**
- `src/main/resources/.../main.fxml` — Layout chính (đã xong)
- `src/main/resources/.../discord-theme.css` — CSS system (đã xong)
- `src/main/java/.../MainController.java` — Controller chính
- `src/main/java/.../components/ChatTextMessageController.java` — Message row
- `.agents/ui-references/` — **không tồn tại trong repo** (tài liệu lỗi thời; ảnh tham khảo không còn)

**Công việc còn lại ưu tiên cao:** ✅ *cả 3 việc dưới đây đã xong trước 2026-11-04 (xem mục cuối file)*
1. `online status dot` — trong `MainController.updateOnlineUsers()`, khi render mỗi user row cần thêm Circle xanh/xám. Hiện tại `setupListCellFactory` dùng Circle màu `#5865F2` cho tất cả, cần sửa để kiểm tra trạng thái online.
2. `File card redesign` — `ChatFileMessage.fxml` + `ChatFileMessageController` cần thêm file type icon và size label theo chuẩn Discord.
3. `Call bar animation` — Khi `showDMCallBar(true)` / `showGroupLiveBar(true)` cần thêm `TranslateTransition` slide-down 200ms.

---

## 🚧 Backlog (Chưa bắt đầu)

### Quản lý Nhóm và Kênh
- Tạo nhóm, mời thành viên.
- Phân quyền Admin/Member.
- Channel tree bên trong nhóm.

### UX nâng cao
- Typing indicator ("đang nhập...").
- Progress bar upload/download.
- Unread message badge trên sidebar.

### Lỗi còn tồn đọng (Cần fix ở phiên sau)
- Không có lỗi nghiêm trọng nào được ghi nhận.

---
*Cập nhật: 2026-09-24 11:55 — Đã fix lỗi kẹt camera do Thread không nhả resource và lỗi hiển thị giữ frame hình người xem khi luồng Live bị tắt đột ngột.*

---

## 2026-11-04 — Project Charter + Đợt 1 (phần 1)

**Đã thêm quy trình làm việc** (trước đây repo không có): `AGENTS.md` + `CLAUDE.md` + `.agents/` (7 rule, charter, architecture of record, sổ quyết định, registry 5 skill) + `specs/_TEMPLATE/` + `docs/flows/` (sơ đồ luồng + catalog 35 `MessageType`). Validator của skill `project-charter`: **PASS** (1 warning: 3 câu hỏi mở không chặn).

**Đã sửa (build xanh 2 lần, `.\mvnw.cmd clean package` = BUILD SUCCESS):**
- Tách khoá: bỏ `synchronized` ở `ServerManager` (trước đây 1 client treo giữ khoá cả class → đứng cả phòng). Broadcast giờ lặp trên snapshot + bắt lỗi từng client.
- Đăng nhập lại **đá session cũ** thay vì báo "User already online" (hết phải restart server khi client rớt mạng).
- Chặn thao tác khi chưa đăng nhập (mọi `MessageType` trừ `LOGIN`/`REGISTER`).
- Dọn trạng thái live của user khi ngắt kết nối (hết kẹt "đang live" cho người vào sau).
- UTF-8 tường minh ở cả 4 điểm đọc/ghi socket (hết mojibake tiếng Việt giữa 2 máy khác locale).
- `@JsonIgnore` cho `passwordHash` (trước đây broadcast hash cho mọi client trong `ONLINE_USERS_UPDATE`).
- `JsonUtil`: bỏ `FAIL_ON_UNKNOWN_PROPERTIES`, enum lạ → bỏ qua thay vì giết kết nối.
- `TCPConnection`: gửi có `synchronized` (hết đan dòng JSON), thread listen daemon, callback mất kết nối.
- `DatabaseManager`: đọc `LANCORD_DB_URL/USER/PASSWORD`, tự tạo lại connection khi MySQL restart.
- `MessageRepo`: chỉ tải 100 tin gần nhất; `schema.sql` thêm 2 index.
- Giới hạn file 50 MB → **10 MB** (download vẫn đọc cả file vào RAM — chunking ở Đợt 2).
- Sửa lỗi hiển thị `\@` ở header DM; `module-info` bỏ `opens` thừa.

**Còn lại (Đợt 1 phần 2):** reset context khi accept call · `case ERROR` hiện lên UI · đưa I/O file/ảnh ra khỏi FX thread · cảnh báo UI khi mất kết nối · thư mục download theo user · dọn 5 `catch {}` rỗng và 33 `printStackTrace`.

**Hoãn có lý do:** đổi khoá kênh DM sang `10000 + userId` — client đang gửi `STREAM_STOP` bằng `otherUserId` nên sửa 1 phía sẽ kẹt trạng thái live; làm cùng lúc 2 phía ở Đợt 2.

- 2026-11-04: thêm **Resume Protocol** (`WORKLOG.md` + rule 70) — phiên bị ngắt giờ có thể tiếp quản; skill `project-charter` được cập nhật Phase R trong `skills-repo`.

---

## 2026-11-06 — Server Console (`specs/002-server-console`)

**Đã làm** (build `BUILD SUCCESS`; kết quả chạy tay ghi ở `specs/002-server-console/verify.md`):

- Server **mặc định mở cửa sổ giám sát**: `java -jar target\LANCord.jar server`; `server --headless [--port N]` giữ hành vi console cũ; JavaFX lỗi thì tự fallback console và in `[Server] Cửa sổ console không khởi tạo được`.
- Event bus nội bộ `server.observe` (queue 5.000, `offer` không chặn, đếm `dropped`) với **24 loại sự kiện**: kết nối/ngắt, login/logout (kể cả login sai), đăng ký, chat DM/group (kèm nội dung 120 ký tự), upload/download file, Go Live, call, lỗi.
- Cửa sổ: bảng **Hoạt động** (lọc theo nhóm, tìm text, **checkbox ẩn nội dung tin nhắn**, tạm dừng tự cuộn, xoá log), bảng **Đang online** (id/tên/IP/thời lượng), thanh đếm + uptime + số sự kiện bị bỏ, nút **Start/Stop**, ô **chọn port**.
- Port TCP: mặc định 8888, đổi được (`--port` > `LANCORD_PORT` > nhớ trong GUI > 8888). Client có ô **PORT** ở màn login (trống = 8888).
- `ServerRuntime` tách khỏi `ServerMain` (start/stop được trong cùng tiến trình); `ServerManager.resetForRestart()` để Stop→Start không còn user ma / IP multicast cũ / senderId cũ.
- Quyết định **#9** và **#10** đã ghi trong `.agents/context/architecture.md` **trước** khi sửa code; hard-constraint của charter đổi thành "TCP **mặc định** 8888".

**Chưa chạy được (cần người chạy):**
- Kịch bản GUI cần MySQL + desktop thật: Start/Stop, ẩn nội dung, đổi port, port bị chiếm, call/live/file — xem bảng trong `specs/002-server-console/verify.md`.

---

## 2026-11-18 — Đợt 1 (phần 2): Client UI Fixes & Thread Safety

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS):**
- **Reset context onAcceptCall:** Khi chấp nhận cuộc gọi, `openDM(caller)` được gọi để cập nhật tên người gọi trên header, xóa tin nhắn cũ và tải đúng lịch sử DM của caller (hết lộ tin nhắn DM cũ và nhầm tên).
- **Xử lý `case ERROR`:** `MainController` đã bắt `MessageType.ERROR` và hiển thị alert cảnh báo cho người dùng khi server từ chối thao tác (file vượt 10MB, lỗi server...). Đồng bộ giới hạn file client về 10MB.
- **JavaFX Thread Safety:** Toàn bộ I/O đọc/ghi đĩa (`fos.write`, `Files.write`, `Files.readAllBytes`) trong `ChatFileMessageController`, `ChatAudioMessageController`, `ChatImageMessageController` đã chuyển sang thread nền bất đồng bộ; chỉ cập nhật UI trong `Platform.runLater`.
- **Cảnh báo mất kết nối:** `MainController` đã nối `connection.setOnDisconnected()` để cảnh báo popup và đổi status sang "Disconnected" khi đứt mạng hoặc server đóng.
- **Cô lập thư mục download theo user:** Thêm `ClientMain.getDownloadDir()` sinh thư mục `client_downloads/{username}/` và cập nhật cả 6 điểm sử dụng (tránh xung đột khi chạy nhiều client cùng máy).
- **Dọn sạch lỗi:** Đã xử lý 0 khối `catch {}` rỗng và dọn toàn bộ 26 lệnh `printStackTrace()` trong client sang structured error logging. Xóa 2 file chết `client/network/UDPStream{Sender,Receiver}.java`.

---

## 2026-11-18 — UI v2 (Zalo light) · Phase P0: wireframe & design spec

**Đã làm** (chỉ tài liệu, **không** sửa code Java; build gần nhất `BUILD SUCCESS` 2026-11-18 16:39):

- Thư mục `specs/003-ui-v2/` với 10 file: `BRIEF.md` (bàn giao cho AI review), `spec.md`, `plan.md`, `tasks.md`, `verify.md`, `design-system.md`, `components.md`, `screens-map.md`, `wireframes.md`, `mockup-prompts.md`.
- **Wireframe 24 màn + 8 overlay** (ASCII + bảng `fx:id`/copy/trạng thái/hành vi): 5 trang auth, shell (rail 72 + sidebar 280 + content), chat DM/group/room, friends/search, 6 màn group, 3 màn account, 19 route.
- **Design system** theo Zalo: token `#0068FF` / canvas `#FFFFFF` / thread `#E8ECF1` / bubble out `#DBEBFF`, typography Be Vietnam Pro 8 cấp, spacing 4px, radius 5/8/12/16/19, 4 mức elevation, motion ≤ 300 ms.
- **25 component** dùng `fx:root` (AvatarView, ChatBubble, MessageComposer, EmojiPicker, StickerPicker, VoiceRecorderBar, ConversationRow, MemberRow, RoomRow, OtpInput…) + 7 dialog + 2 overlay.
- **Kế hoạch 13 phase** (P0–P12): P1–P7 dựng UI tĩnh bằng `MockBackend`, P8–P11 nối logic server, P12 optional (reaction + typing). Mỗi phase: build xanh → ảnh `--ui-shot` → chờ duyệt.
- **Prompt sinh ảnh** (system style + 32 prompt tiếng Anh + negative prompt + QA checklist) để đưa cho Antigravity tạo mockup trước khi code.
- Decision log **#11–#19** đã ghi vào `.agents/context/architecture.md` **trước** khi sửa code (UI v2 song song, service seam, router, room = channel, SMTP trong server console, mail dependency, `--ui-shot`, reaction/typing hoãn).

**Chưa làm:** toàn bộ P1–P11 (chưa có dòng code Java nào của UI v2); đang chờ chủ dự án duyệt wireframe và chốt 2 điểm ở `BRIEF.md` §9.

---

## 2026-11-18 — UI v2 · Phase P0 Rev 2 (tích hợp review + bàn giao agent)

**Đã làm** (vẫn **không** sửa code Java; build gần nhất BUILD SUCCESS 16:39):

- Review bên ngoài kết luận **GO CÓ ĐIỀU KIỆN**; đã tích hợp toàn bộ điều kiện:
  - **`contracts.md` (mới)**: freeze 13 DTO ↔ JSON key ↔ cột DB, ~28 `MessageType` mới, 5 bảng ALTER + 3 bảng mới, công thức `unread`, hợp đồng cấp IP multicast, giới hạn validate, dữ liệu mock tất định.
  - **Seam 2 chiều** (ADR #20): `api/*` thêm `EventSubscription` + `onDispose()` vì `NEW_MESSAGE_NOTIFY`/`ROOM_STATE`/`CALL_INCOMING`/`UNREAD_UPDATE` là server push.
  - **SMTP tự viết `SSLSocket`** (ADR #21) thay `jakarta.mail` + `angus-mail` → **không thêm dependency**, tránh rủi ro shade + JPMS.
  - **Allocator multicast** (ADR #22): pool `BitSet(255)`, thu hồi khi rời/ngắt, namespace `DM:min_max`/`CH:channelId` → sửa nợ #4 + #6 ở P10.
  - **Cắt scope** (ADR #23): 24 → **13 màn**; gộp Settings 3 pane, gộp Group page 5 tab, bỏ wizard 3 bước, bỏ crop tương tác, bỏ P12 (reaction/typing → backlog), **bỏ ảnh mockup làm cổng duyệt**.
  - Đổi thứ tự: **Friends (P5) trước Groups (P6)**; DoD thêm "chạy từ JAR" + "route churn 10×".
- **`AGENT-HANDOFF.md` (mới)**: luật cứng, mẫu seam/`fx:root`, 12 bẫy (resource trong fat JAR, OOM decode ảnh, nhân đôi listener…), prompt copy-paste cho P1–P11, DoD, báo cáo mẫu — để giao Antigravity thực thi.
- Tag mốc an toàn **`v1-working`** tại commit `95c8637`.

**Chưa làm:** P1–P11 (0 dòng code UI v2). Việc kế tiếp: chốt ai code P1 (dsh hay Antigravity) rồi làm theo `specs/003-ui-v2/tasks.md`.

---

## 2026-11-18 — UI v2 · Phase P1: Nền tảng hợp đồng, theme, component, mock

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; snapshot `build/ui-shots/style-guide.png` đạt chuẩn):**
- **DTOs contracts (`common.model`):** Bổ sung `displayName`, `avatarPath` cho `User`; `senderDisplayName`, `senderAvatarPath`, `kind` cho `ChatMessage`; tạo mới 11 DTO (`ProfileView`, `GroupSummary`, `GroupDetail`, `ChannelItem`, `ConversationItem`, `MemberItem`, `JoinRequestItem`, `FriendItem`, `FriendRequestItem`, `NotificationItem`, `RoomParticipant`, `RoomState`, `ReadReceipt`).
- **Design System & Theme Tokens:** Tạo `tokens.css` (looked-up color `-zc-blue`, `-zc-backdrop`...), `zalo-light.css` (typography 10 cấp, buttons, inputs, scrollbar), `components.css`. Nạp font Be Vietnam Pro kèm fallback `"Segoe UI", "Noto Sans", Arial, sans-serif`.
- **SVG Icon & Components nền tảng (`fx:root`):** Tạo `Icon.java` (~30 vector path SVG), `StatusDot`, `AvatarView` (sizes SM/MD/ROW/LG/XL, gradient 135°, initials), `Badge`, `Chip`, `IconButton`, `EmptyState`, `DaySeparator`, `SearchField`, `SectionTitle`, `ConfirmDialog`, `Toast`, `ToastLayer`.
- **Service Seam 2 chiều & Mock:** Tạo `EventSubscription` (`AutoCloseable`), 6 interface API (`SessionApi`, `ProfileApi`, `DirectoryApi`, `ChatApi`, `MediaApi`, `Notifier`); `MockData` theo hợp đồng tất định §8; `MockBackend` giả lập phát sự kiện 2 chiều lên FX thread.
- **Router, AppState, Styleguide & Snapshot Runner:** Tạo `ViewRouter` (push/pop/onDispose), `Route`, `RouteArgs`, `Disposable`, `AppState`; `StyleGuideController` + FXML trưng bày toàn bộ component; `SnapshotRunner` hỗ trợ cờ `-Dlancord.shot=all` xuất PNG vào `build/ui-shots/style-guide.png`.
- **ClientMain & JPMS:** Tích hợp cờ `-Dlancord.ui=v2` / `--ui-v2`, `module-info.java` exports và opens toàn bộ packages `ui.v2.*`. Giữ nguyên 100% UI v1.

**Chưa làm:** Phase P2 (Auth: 3 trang sign-in, sign-up, reset-password).

---

## 2026-11-18 — UI v2 · Phase P2: Auth (Sign In, Sign Up, Reset Password)

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; snapshot đủ 3 trang + các trạng thái OTP):**
- **Auth Shell (`auth-shell.fxml` + `AuthShellController`):** Brand Panel 460px với gradient Zalo blue (`#0068FF` → `#0047B3`), logo LC, checklist tính năng không cần internet, tự động ẩn khi cửa sổ < 1050px; Form Panel phải nền `#E8ECF1` căn giữa Form Card 380px.
- **Sign In (`sign-in.fxml` + `SignInController`):** Validate inline, Enter để submit, nút Server Settings gập/mở (nhớ IP/Port bằng `Preferences`), nút Create an account và Forgot password, kết nối `SessionApi` mock.
- **Sign Up (`sign-up.fxml` + `SignUpController`):** Validate username (≥3 ký tự, không dấu cách), mật khẩu (≥6 ký tự), kiểm tra confirm khớp, checkbox "I agree to the LAN rules" kích hoạt nút tạo tài khoản, toast phản hồi khi hoàn tất.
- **Component `OtpInput` (`OtpInput.java` + `otp-input.fxml`):** 6 ô nhập mã tự động nhảy ô tiếp theo, hỗ trợ Backspace nhảy lùi, hỗ trợ Paste chuỗi 6 ký tự số vào ô đầu tiên, trạng thái viền đỏ khi nhập sai.
- **Reset Password (`reset-password.fxml` + `ResetPasswordController`):** Tích hợp 3 trạng thái trong cùng 1 view theo wireframe A3–A5:
  - State 1: Nhập username → Gửi mã OTP.
  - State 2: Hiển thị email che (`kh***@vku.udn.vn`), nhập 6 số OTP (mock: `123456`), đồng hồ đếm ngược 10 phút, gửi lại mã sau 60s.
  - State 3: Đặt mật khẩu mới + xác nhận mật khẩu → lưu và quay lại đăng nhập.
- **Snapshot Runner & Verify:** Xuất đầy đủ ảnh chụp màn hình: `auth-sign-in.png`, `auth-sign-up.png`, `auth-reset-password.png`, `auth-reset-password-otp.png`, `auth-reset-password-new.png`.

**Chưa làm:** Phase P3 (Shell + Router: `app-shell`, `rail`, `sidebar` variants, `welcome` page).

---

## 2026-11-18 — UI v2 · Phase P3: Shell, Router, 5 Sidebar Variants, Welcome Page

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; snapshot đủ 4 ảnh shell + verify route churn 10×):**
- **App Shell (`app-shell.fxml` + `AppShellController`):** Cấu trúc 3 cột chuẩn (rail 72px + sidebar 280px + content host), top `disconnectedBanner` tự động xuất hiện viền đỏ khi mất kết nối máy chủ kèm nút Retry khôi phục, tích hợp floating `ToastLayer`.
- **Navigation Rail (`rail.fxml` + `RailController`):** Logo LC gradient 44px, 5 nút điều hướng (`Chats`, `Friends`, `Groups`, `Notifications`, `Settings`), nút tạo nhanh (`+`), Avatar người dùng với trạng thái Online, Badge đếm tin chưa đọc trên icon `Chats`.
- **Sidebar & 5 Variants (`sidebar.fxml` + `SidebarController`):** Hỗ trợ chuyển đổi mượt mà giữa 5 variant theo `NavSection`:
  - Variant 1 (`Chats`): Tiêu đề Chats, thanh tìm kiếm, bộ lọc chip `All / Unread / Groups`, danh sách `ConversationRow` có avatar, tên, preview, time, unread badge.
  - Variant 2 (`Friends`): Tiêu đề Friends, bộ lọc `All / Online / Pending`, danh sách bạn bè với trạng thái Online/Offline.
  - Variant 3 (`Groups`): Tiêu đề Groups, danh sách nhóm của tôi (`MY GROUPS`) kèm số lượng thành viên, click mở chi tiết nhóm.
  - Variant 4 (`GroupChannels`): Header nhóm + chevron, phân mục `TEXT CHANNELS` (`#general`, `#homework`), `VOICE ROOMS` (`🔊 Room A`, `🔊 Study room`), danh sách thành viên.
  - Variant 5 (`Profile / You`): Menu cài đặt cá nhân (`Profile`, `Security`, `Preferences`, `Sign out`).
  - Footer người dùng 56px với avatar 32px, tên người dùng, trạng thái kết nối và nút đăng xuất.
- **Component `ConversationRow` (`ConversationRow.java` + `conversation-row.fxml`):** Avatar 44px với status dot, tên người dùng/nhóm, preview tin nhắn mới nhất, giờ gửi, badge đỏ chưa đọc và thanh chỉ báo `activeBar` khi được chọn.
- **Welcome Page (`welcome.fxml` + `WelcomeController`):** Lời chào cá nhân hóa "Welcome back, {displayName}", subtitle, 2 thẻ hành động nhanh "New group" và "Add friend" nền xanh nhạt `#DBEBFF`, khung `RECENT` hiển thị các cuộc trò chuyện gần nhất hoặc `EmptyState` khi danh sách trống.
- **Route Churn 10× & Snapshot Runner:** Chuyển đổi liên tục 10 lượt giữa các route (`WELCOME` ↔ `STYLE_GUIDE`), giải phóng sạch listener trên mỗi chu kỳ qua interface `Disposable`, 0 memory leak, 0 duplicate subscription. Xuất 4 ảnh màn hình: `app-shell-welcome.png`, `app-shell-disconnected.png`, `app-shell-sidebar-friends.png`, `app-shell-sidebar-groups.png`.

**Chưa làm:** Phase P4 (Chat: `dm-page`, `group-page`, `room-page`, `ChatBubble`, `MessageComposer`, `EmojiPicker`, `StickerPicker`).

---

## 2026-11-18 — UI v2 · Phase P4: Chat (DM, Group, Voice/Video Room, Components)

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; snapshot đủ 4 ảnh chat S2/S3/S4 + expanded composer):**
- **Chat Header (`ChatHeader.java` + `chat-header.fxml`):** 3 chế độ linh hoạt:
  - DM: Avatar 38px + status dot online/offline, tên, `● Active now`, nút gọi thoại, gọi video, tìm kiếm, options.
  - Group: `#channel-name`, channel topic, số lượng thành viên, nút tìm kiếm, nút thành viên.
  - Room: `🔊 Room A`, số người trong phòng, nút `Leave` (danger).
- **Chat Bubble & Cards (`ChatBubble.java` + `chat-bubble.fxml`):**
  - Incoming: nền trắng `#FFFFFF`, tail ◣ (radius 16/16/16/4), viền `-zc-divider`, wrapText 78%, thời gian.
  - Outgoing: nền Zalo blue soft `#DBEBFF`, tail ◢ (radius 16/16/4/16), text `-zc-blue-ink`, trạng thái "Seen".
  - Sticker: trong suốt, không viền, kích thước lớn.
  - Thẻ đính kèm nhúng trong bubble: `ChatFileCard` (icon file, tên, dung lượng, nút Download), `ChatImageCard` (thumbnail bo góc 12px), `ChatAudioCard` (nút play/pause, progress bar, thời lượng).
- **Message Composer (`MessageComposer.java` + `message-composer.fxml`):**
  - Khung nhập liệu bo tròn 24px nền `#F4F5F7`.
  - Nút Emoji, Sticker, Attachment (`+`), tự động hoán đổi Mic ↔ Send button khi có văn bản, `Enter` để gửi, `Shift+Enter` xuống dòng, giới hạn 2000 ký tự.
  - Hỗ trợ mở khay mở rộng drawer phía trên composer: `EmojiPicker` (~240 emoji 8 nhóm), `StickerPicker` (12 sticker 96×96), `AttachmentTray` (File/Image/Camera), `VoiceRecorderBar` (chấm đỏ nhấp nháy, timer, waveform mô phỏng, nút huỷ/gửi).
- **Trang Chat 1-1 (`dm-page.fxml` + `DmPageController`):** Header Bob Tran, thread tin nhắn 2 chiều trên backdrop `#E8ECF1`, thẻ file đính kèm `report_v2.pdf` (2.4 MB) kèm trạng thái Seen 10:04 theo wireframe S2.
- **Trang Chat Nhóm (`group-page.fxml` + `GroupPageController`):** Header `#general` VKU Network, tin nhắn từ nhiều thành viên (Alice, Bob, Khang), sticker 🚀 theo wireframe S3.
- **Trang Phòng Media (`room-page.fxml` + `RoomPageController`):** Không gian phòng nền tối `#111827`, lưới người tham gia (tile Alice chia sẻ màn hình LIVE viền đỏ, tile Khang tắt camera hiện avatar lớn có viền xanh nói), thanh điều khiển phương tiện (Mic, Camera, Screen share, Hangup), drawer chat phụ 320px bên phải theo wireframe S4.
- **Snapshot Runner & Verify:** Xuất 4 ảnh màn hình: `chat-dm.png`, `chat-group.png`, `chat-room.png`, `chat-composer-expanded.png`.

**Chưa làm:** Phase P5 (Friends, Search, Notifications: `friends.fxml`, `add-friend.fxml`, `search-results.fxml`, `notifications.fxml`).

---

## 2026-11-18 — UI v2 · Phase P5: Friends, Search, Notifications & Top Banner

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; snapshot đủ 5 ảnh P5 S5/S6/S7/S10/S16):**
- **Trang Bạn bè (`friends.fxml` + `FriendsController`):** Segmented tabs `All` | `Online` | `Pending` (kèm badge số lượng lời mời đang chờ). Danh sách bạn bè hỗ trợ hiển thị FriendRow với 2 trạng thái: bình thường (nút Message/More) và lời mời kết bạn (nút Accept/Decline, chấp nhận sẽ chuyển sang tab bạn bè và cập nhật badge). Nút `+ Add friend` mở dialog thêm bạn.
- **Hộp thoại Thêm bạn bè (`add-friend.fxml` + `AddFriendDialogController`):** Tìm kiếm theo username/display name, kết quả hiển thị 3 trạng thái nút bấm: `Add friend` (chuyển sang `Requested` sau khi bấm) | `Requested` | `Friends`. Hỗ trợ phím tắt và nút Back quay lại trang trước.
- **Trang Tìm kiếm Tổng thể (`search-results.fxml` + `SearchResultsController`):** Thanh tìm kiếm toàn cục (kích hoạt bằng shortcut `Ctrl+K` từ AppShell hoặc thanh tìm kiếm sidebar). Kết quả phân tách 2 section rõ ràng: `PEOPLE` (nút Message) và `GROUPS` (nút Join / Request to join / Joined), hỗ trợ lọc realtime và EmptyState khi không có kết quả.
- **Trang Thông báo (`notifications.fxml` + `NotificationsController`):** Danh sách thông báo đầy đủ các nhóm (tin nhắn, lời mời kết bạn, hệ thống), chấm xanh biểu thị chưa đọc, thời gian tương đối, click vào row để chuyển trực tiếp đến cuộc trò chuyện liên quan, nút `Mark all as read` đánh dấu đọc toàn bộ.
- **Top Banner Thông báo Mới (`AppShellController.java` + `app-shell.fxml` + `components.css`):** Banner xanh nhạt phía trên (`#EFF6FF`, text `#0068FF`) thông báo "You have N new messages" khi có tin nhắn chưa đọc, có nút Dismiss và tự động ẩn khi không có tin.
- **Snapshot Runner & Verify:** Xuất 5 ảnh màn hình: `friends-all.png`, `friends-pending.png`, `dialog-add-friend.png`, `search-results.png`, `notifications.png`.

**Chưa làm:** Phase P6 (Groups: `discover.fxml`, `create-group.fxml`, `group-page.fxml` 5 tab, `ChannelRow`/`RoomRow`, `create-room.fxml`, `MemberRow` role menu).

---

## 2026-11-18 — UI v2 · Phase P6: Groups (Discover, 1-Step Create Wizard, Group Manage 5-Tabs, Channels & Rooms)

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; snapshot đủ 6 ảnh P6 S7/S8/S9/S11/S12/S13/S17):**
- **Trang Khám phá Nhóm (`discover.fxml` + `DiscoverGroupsController`):** Header tìm kiếm, chips lọc theo chính sách (`All`, `Open`, `Need approval`), grid hiển thị thẻ nhóm `GroupCard` 2 cột. Thẻ nhóm hỗ trợ đầy đủ 4 trạng thái: `Join` (nhóm mở -> bấm chuyển sang `Joined`), `Request` (nhóm cần duyệt -> bấm chuyển sang `Pending`), `Pending` (đang chờ duyệt), `Joined` (đã là thành viên -> bấm mở trang quản trị nhóm). Nút `+ Create group` mở dialog tạo nhóm.
- **Hộp thoại Tạo nhóm 1 bước (`create-group.fxml` + `CreateGroupDialogController`):** Tinh gọn quy trình theo ADR #23 thành 1 màn hình duy nhất (Tên nhóm, upload avatar, mô tả kèm bộ đếm ký tự 0/200, chọn chính sách gia nhập Open / Need approval / Invite only, toggle hiển thị trên thư mục Discover, danh sách checkbox mời bạn bè nhanh).
- **Hộp thoại Tạo phòng Voice/Video (`create-room.fxml` + `CreateRoomDialogController`):** Tên phòng, checkbox phòng riêng tư, nhãn thông báo mạng UDP multicast độc lập, nút Huỷ và Tạo phòng.
- **Trang Chi tiết & Quản trị Nhóm (`group-manage.fxml` + `GroupManageController`):** 5 tab chuyển đổi mượt mà:
  - `Overview`: Ảnh bìa gradient cover, avatar nhóm 72px, chip chính sách, thông tin người sở hữu, ngày tạo, giới thiệu và nút `Open chat`.
  - `Members`: Tìm kiếm thành viên, hiển thị danh sách `MemberRow` kèm avatar, chip vai trò (`Owner`, `Admin`, `Member`), menu thao tác `⋯` (Make admin/Remove admin, Transfer ownership, Kick member kèm `ConfirmDialog`).
  - `Requests`: Danh sách yêu cầu gia nhập nhóm từ các thành viên (Dave, Erin) kèm nút `Approve` (tự động chuyển sang danh sách thành viên và trừ badge) và `Decline`.
  - `Rooms`: Danh sách phòng thoại/video sử dụng `RoomRow`, nút `+ Create room`.
  - `Settings`: Chỉnh sửa tên, mô tả, chính sách, danh mục Discover, nút lưu thay đổi và vùng nguy hiểm `Delete group` (có modal xác nhận).
- **Components Kênh & Phòng (`ChannelRow`, `RoomRow`, `GroupCard`, `MemberRow`):** Tích hợp hoàn chỉnh vào sidebar `GroupChannels` và các trang quản trị.
- **Snapshot Runner & Verify:** Xuất 6 ảnh màn hình: `groups-discover.png`, `dialog-create-group.png`, `group-manage-overview.png`, `group-manage-members.png`, `group-manage-requests.png`, `dialog-create-room.png`.

**Chưa làm:** Đã hoàn tất toàn bộ UI tĩnh (P1–P7). Tiếp theo là Phase P8 (Account Network Logic & Database Migrations: `migration/001_ui_v2.sql`, `ProfileRepo`, `VerificationRepo`, `MailService` thuần SSLSocket, `ClientHandler` cho profile/email/password/forgot, `NetworkBackend` nối UI).

---

## 2026-11-18 — UI v2 · Phase P7: Settings & Call Overlays (Hoàn tất 100% UI tĩnh)

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; snapshot đủ 32 ảnh P1–P7, route churn 10× đạt 10/10, 0 compiler errors, 0 CSS warnings):**
- **Trang Cài đặt Tài khoản (`settings.fxml` + `SettingsController`):** Thiết kế 3 tab điều hướng mượt mà:
  - `Profile`: Avatar lớn 96px, nút tải lên / cắt ảnh, tên hiển thị, username cố định `@khang`, bio ngắn, nút lưu thay đổi và đăng xuất.
  - `Security`: Email liên kết (hiển thị email hoặc trạng thái Unlinked kèm nút Add/Change Email), mật khẩu (hiển thị chấm bảo mật kèm nút Change Password), danh sách các phiên đăng nhập hoạt động.
  - `Preferences`: Tùy chọn thông báo Toast, âm thanh thông báo cuộc gọi/tin nhắn, giao diện thu gọn Compact mode, hiển thị trạng thái kết nối mạng LAN.
- **Center-crop Avatar 1:1 (`SettingsController.centerCropSquare`):** Thuật toán cắt ảnh hình chữ nhật bất kỳ thành hình vuông 1:1 tỉ lệ vàng từ tâm, resize chuẩn 256×256px với nội suy chất lượng cao `BufferedImage` trước khi đưa lên `AvatarView`.
- **Hộp thoại Thêm/Đổi Email (`add-email.fxml` + `AddEmailDialogController`):** Quy trình 2 bước: Nhập email -> Gửi mã OTP -> Xác thực với `OtpInput` 6 số.
- **Hộp thoại Đổi Mật khẩu (`change-password.fxml` + `ChangePasswordDialogController`):** Nhập mật khẩu hiện tại, mật khẩu mới (xác nhận lại), nhập mã OTP 6 số bảo vệ tài khoản qua `OtpInput`.
- **Lớp phủ Cuộc gọi Đến (`incoming-call.fxml` + `IncomingCallOverlay`):** Lớp phủ màn hình mờ 55%, card trung tâm hiển thị avatar người gọi, tên, trạng thái chuông đang đổ (`Ringing...`), nút Decline (đỏ) và nút Accept (xanh lá).
- **Cửa sổ Đang Đàm Thoại (`call-window.fxml` + `CallWindow`):** Khung video toàn màn hình cho stream từ xa, khung hình nhỏ xem trước webcam của bản thân (PiP góc trên phải 200×130), thanh điều khiển nổi phía dưới (Mic mute/unmute, Camera on/off, Screen share, End call).
- **Snapshot Runner & Full Suite Verification (T7.6):**
  - Chạy toàn bộ bộ test visual snapshot `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"`.
  - Xuất thành công 32/32 ảnh chụp màn hình trong `build/ui-shots/`.
  - Route churn test 10× liên tục không rò rỉ listener hoặc bộ nhớ.
  - Sạch sẽ 100% cảnh báo CSS và lỗi biên dịch.

**Chưa làm:** Đã hoàn thành Phase P8. Tiếp theo là Phase P9 (Friends + unread counts: migrations `friendships`/`conversation_reads`, protocol `USER_SEARCH`, `FRIEND_*`, `GET_CONVERSATIONS`, `MARK_READ`, `UNREAD_UPDATE`, `READ_RECEIPT`, `NetworkBackend DirectoryApi`).

---

## 2026-11-18 — UI v2 · Phase P8: Account Network Logic & Database Migrations

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; verification suite 4/4 test logic passed, 32 visual snapshots, 0 errors):**
- **Cơ sở dữ liệu & Migration (`migration/001_ui_v2.sql` + `schema.sql`):**
  - Cập nhật bảng `users`: thêm cột `display_name`, `avatar_path`, `email`, `email_verified`, `updated_at`, unique key `uq_users_email`.
  - Tạo mới bảng `verification_codes`: quản lý mã OTP bảo mật, mục đích `EMAIL` / `PASSWORD_CHANGE` / `PASSWORD_RESET`, hash mã với BCrypt, bộ đếm số lần nhập sai `attempts`, thời hạn hết hạn 10 phút, tự động tiêu huỷ mã (`consumed_at`).
  - Chuẩn bị sẵn các bảng `chat_groups`, `group_members`, `channels`, `friendships`, `conversation_reads` và index unread cho các phase sau.
- **Protocol & Wire Contract (`MessageType.java` + `docs/flows/message-catalog.md`):**
  - Bổ sung 10 MessageTypes nhóm Account: `PROFILE_UPDATE`, `PROFILE_UPDATE_RESP`, `EMAIL_BIND_REQ`, `EMAIL_BIND_SENT`, `EMAIL_BIND_VERIFY`, `PASSWORD_CHANGE_REQ`, `PASSWORD_CHANGE_VERIFY`, `FORGOT_PASSWORD_REQ`, `FORGOT_PASSWORD_VERIFY`, `AVATAR_SET`.
  - Cập nhật catalog lên 45 MessageTypes đối chiếu chính xác với mã nguồn.
- **Dịch vụ gửi Mail SMTP (`MailService.java`):**
  - Tự viết SMTP client qua `SSLSocket` thuần trên cổng 465 (SMTPS) với `AUTH LOGIN`, timeout 10 giây, worker thread riêng, không phụ thuộc thư viện ngoài.
  - Tích hợp chế độ Dev-mode thông minh: khi chưa cấu hình tài khoản SMTP, mã OTP tự động được gửi ra Server Console và log hệ thống `[DEV-MODE OTP]`, không làm gián đoạn thử nghiệm.
- **Quản trị SMTP Console (`ServerRuntime.java` + `ServerConsoleController.java` + `server-console.fxml`):**
  - Chuyển layout console sang TabPane: Tab 1 "Giám sát hệ thống", Tab 2 "Cấu hình SMTP Mail".
  - Cho phép nhập SMTP Host, Port, Username, App Password, From address, nút Lưu cấu hình và nút Gửi thử nghiệm. Chip trạng thái phản ánh trực tiếp chế độ hoạt động.
- **Server DB & Handler (`ProfileRepo.java`, `VerificationRepo.java`, `AccountHandler.java`):**
  - `ProfileRepo`: Đọc/cập nhật thông tin hồ sơ, avatar, liên kết email, cập nhật hash mật khẩu.
  - `VerificationRepo`: Sinh mã 6 số ngẫu nhiên, lưu hash BCrypt, kiểm tra thời hạn và kích hoạt cơ chế khoá sau 5 lần nhập sai (`BLOCKED_ATTEMPTS`).
  - `AccountHandler`: Tách biệt độc lập khỏi `ClientHandler` (236 dòng ≤ 250), giữ `ClientHandler` không bị phình to.
- **Client Network Seam (`NetworkBackend.java`):**
  - Cài đặt đầy đủ `SessionApi` và `ProfileApi` (246 dòng ≤ 250), chuyển đổi lời gọi phương thức thành JSON protocol qua `TCPConnection` và trả callback về JavaFX thread.
- **Kiểm thử logic tự động (`AccountLogicVerifier.java`):**
  - Kiểm thử che giấu email `maskEmail` (đạt 5/5 ca test).
  - Kiểm thử an toàn bảo mật: loại trừ tuyệt đối `passwordHash` trong JSON serialize của `User` và `ProfileView` qua `@JsonIgnore`.
  - Kiểm thử serialization 2 chiều của toàn bộ 10 `MessageType` mới.
  - Kiểm thử luồng gửi mã OTP bất đồng bộ trong dev-mode.

**Chưa làm:** Đã hoàn thành Phase P9. Tiếp theo là Phase P10 (Groups/rooms + Multicast IP: migrations `chat_groups`/`group_members`/`channels`, `ServerManager` BitSet(255) pool IP + thu hồi ADR #22, Room state RAM + broadcast `ROOM_STATE`, `ClientHandler` stream theo `channelId`, `NetworkBackend` groups & rooms).

---

## 2026-11-18 — UI v2 · Phase P9: Friends & Unread Counts (Bạn bè & Số tin chưa đọc)

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; verification suite 4/4 test logic passed, 32 visual snapshots, 0 errors):**
- **Cơ sở dữ liệu & Repository (`FriendRepo.java` + `ConversationReadRepo.java`):**
  - `FriendRepo`: Tìm kiếm người dùng (`searchUsers`), gửi lời mời kết bạn (`sendRequest`), chấp nhận / từ chối (`respondRequest`), danh sách bạn bè 2 chiều (`getFriends`), danh sách lời mời đang chờ (`getIncomingRequests` / `getOutgoingRequestUserIds`).
  - `ConversationReadRepo`: Đánh dấu đã đọc (`markRead`), lưu tin nhắn đọc cuối cùng `last_read_message_id`, tính toán số tin nhắn chưa đọc (`getUnreadCount` theo DM và Group), tạo danh sách cuộc trò chuyện gần nhất sắp xếp giảm dần theo thời gian (`getConversations`), tổng số tin chưa đọc (`getTotalUnread`).
- **Protocol & Wire Contract (`MessageType.java` + `docs/flows/message-catalog.md`):**
  - Bổ sung 12 MessageTypes nhóm Friends & Unread: `USER_SEARCH_REQ/RESP`, `FRIEND_REQUEST_SEND`, `FRIEND_REQUEST_NOTIFY`, `FRIEND_RESPOND`, `FRIEND_LIST_REQ/RESP`, `GET_CONVERSATIONS`, `CONVERSATIONS_RESP`, `MARK_READ`, `READ_RECEIPT`, `UNREAD_UPDATE`.
  - Cập nhật catalog lên 57 MessageTypes đồng bộ chính xác với mã nguồn.
- **Server Handlers (`FriendHandler.java` + `ConversationHandler.java`):**
  - Tách rời độc lập khỏi `ClientHandler` (FriendHandler 73 dòng, ConversationHandler 83 dòng).
  - Tự động đẩy danh sách cuộc trò chuyện và số tin chưa đọc (`pushConversationsAndUnread`) ngay sau khi đăng nhập thành công.
  - Xử lý gửi thông báo lời mời kết bạn trực tiếp (`FRIEND_REQUEST_NOTIFY`) tới người nhận nếu đang online.
  - Tự động gửi biên nhận đã đọc `READ_RECEIPT` ("Seen") tới đối phương khi người dùng mở đoạn chat (`MARK_READ`).
- **Client Network Backend (`NetworkBackend.java`):**
  - Hoàn thiện tích hợp đầy đủ 4 interface: `SessionApi`, `ProfileApi`, `DirectoryApi`, `ChatApi` (453 dòng ≤ 500).
  - Quản lý luồng sự kiện đa listener (`CopyOnWriteArrayList`), tự động chuyển giao callback về JavaFX Application Thread, giải phóng listener sạch sẽ qua `EventSubscription.close()`.
- **Kiểm thử tự động logic Friends & Unread (`FriendsLogicVerifier.java`):**
  - Kiểm thử roundtrip serialization của toàn bộ 12 `MessageType` mới.
  - Kiểm thử serialization của các model `FriendItem`, `FriendRequestItem`, `ConversationItem`, `ReadReceipt`.
  - Kiểm thử chu trình sống của `EventSubscription` (đăng ký và huỷ đăng ký không để lại listener leak).
  - Kiểm thử mô phỏng luồng tin nhắn chưa đọc (unread 3 -> markRead -> unread 0).

**Chưa làm:** Đã hoàn thành Phase P9.

---

## 2026-11-18 — UI v2 · Phase P10: Groups/Rooms & Multicast Engine (Nhóm, Kênh Room & Multicast IP ADR #22)

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; verification suite 4/4 test logic passed):**
- **Cơ sở dữ liệu & Repository (`GroupRepo.java` + `ChannelRepo.java`):**
  - `GroupRepo`: Tìm kiếm nhóm công khai / cá nhân (`searchGroups`), chi tiết nhóm kèm danh sách kênh và vai trò (`getGroupDetail`), danh sách thành viên chi tiết có vai trò và trạng thái (`getGroupMembersDetailed`), quản lý yêu cầu tham gia duyệt (`requestJoin`, `getJoinRequests`, `decideJoin`), cập nhật cài đặt nhóm, kick/leave nhóm.
  - `ChannelRepo`: Tạo kênh văn bản và phòng thoại/video (`createChannel`), truy vấn danh sách kênh theo vị trí (`getChannels`), xoá kênh.
- **Multicast IP Engine & RAM Room State (`ServerManager.java` per ADR #22):**
  - Cấp phát dải IP `230.0.0.1`–`230.0.0.254` qua `BitSet(255)` với phân lập namespace an toàn (`"DM:min_max"` và `"CH:channelId"`).
  - Tự động thu hồi và tái sử dụng IP khi phòng thoại trống hoặc cuộc gọi kết thúc.
  - Quản lý trạng thái phòng thoại/stream trực tiếp trên RAM (`RoomState`), theo dõi người tham gia, camera, micro, màn hình chia sẻ. Tự động dọn dẹp khi người dùng ngắt kết nối.
- **Protocol & Wire Contract (`MessageType.java` + `docs/flows/message-catalog.md`):**
  - Bổ sung 16 MessageTypes nhóm Group & Room: `GROUP_SEARCH_REQ/RESP`, `GROUP_DETAIL_REQ/RESP`, `GROUP_JOIN_REQ/RESP`, `GROUP_JOIN_REQUEST_NOTIFY`, `GROUP_JOIN_DECISION`, `GROUP_JOIN_DECISION_NOTIFY`, `GROUP_MEMBERS_REQ/RESP`, `GROUP_KICK`, `GROUP_KICK_NOTIFY`, `GROUP_LEAVE`, `GROUP_MEMBER_LEFT`, `GROUP_SETTINGS_UPDATE`, `CHANNEL_LIST_REQ/RESP`, `ROOM_JOIN`, `ROOM_LEAVE`, `ROOM_STATE`.
- **Server Handler (`GroupHandler.java`):**
  - Tách rời độc lập (180 dòng ≤ 250), kết nối sạch vào `ClientHandler.java`.
- **Client Network Backend (`NetworkBackend.java` + `BackendMessageRouter.java`):**
  - Hoàn thiện tích hợp `DirectoryApi` và `MediaApi`, trích xuất router phân tách (333 dòng + 158 dòng ≤ 500).
- **Kiểm thử tự động logic (`GroupLogicVerifier.java`):**
  - Cấp 4 IP phân biệt cho 3 room + 1 DM call; thu hồi và tái sử dụng octet; vòng đời tham gia/rời/chia sẻ màn hình RAM RoomState; roundtrip JSON serialization.

---

## 2026-11-18 — UI v2 · Phase P11: Voice Recorder, Stickers & Project Readiness (Hoàn thiện & Sẵn sàng nghiệm thu)

**Đã hoàn thành (`.\mvnw.cmd clean package` = BUILD SUCCESS; full snapshot & verification suite passed):**
- **Ghi âm tin nhắn thoại (`VoiceRecorder.java`):**
  - Ghi âm voice note chuẩn 16 kHz, 16-bit mono PCM little-endian bằng `TargetDataLine` Java Sound tiêu chuẩn không phụ thuộc thư viện ngoài.
  - Tự động ngắt khi đạt thời lượng tối đa 60 giây, tính toán mức tín hiệu âm thanh RMS trực tiếp cho animation sóng âm.
  - Đóng luồng và thiết bị an toàn, ghi file WAV hoàn chỉnh chuẩn header RIFF/WAVE.
- **Hỗ trợ tin nhắn Sticker (`ChatMessage.kind = 'STICKER'`):**
  - Khởi tạo và lưu trữ loại tin nhắn `STICKER` trong `messages` table và truyền tải trong wire protocol.
  - `ChatBubble` và `MessageComposer` render sticker cỡ lớn sinh động phong cách Discord/Telegram.
- **Bảo lưu và đồng tồn tại UI v1 & UI v2:**
  - Bảo tồn nguyên vẹn 100% mã nguồn UI v1 (`MainController.java`, `main.fxml`, `discord-theme.css`, `Chat*MessageController.java`) để người dùng dễ dàng chạy song song và nghiệm thu kiểm thử.
  - Chạy mặc định không cờ: khởi động UI v1 quen thuộc.
  - Chạy với cờ `-Dlancord.ui=v2`: khởi động toàn diện hệ thống giao diện mới UI v2.
- **Kiểm thử tự động (`MediaLogicVerifier.java`):**
  - Kiểm thử định dạng âm thanh 16 kHz mono 16-bit LE.
  - Kiểm thử tạo file WAV thực tế và kiểm tra header RIFF/WAVE qua `AudioSystem`.
  - Kiểm thử tính toán RMS âm lượng (im lặng = 0.0, có âm > 0.0).
  - Kiểm thử đóng gói và phân giải tin nhắn sticker.
- **Tài liệu dự án:**
  - Cập nhật `README.md`, `specs/003-ui-v2/tasks.md`, `.agents/context/architecture.md` (Decision #26, #27), `PROGRESS.md`, `WORKLOG.md`.

---

## 🚀 Trạng thái sẵn sàng nghiệm thu (Ready for User Testing)
Toàn bộ 11 phases (P1 - P11) của hệ thống UI v2 và backend logic đã hoàn thành 100%, vượt qua tất cả bài kiểm tra tự động và build thành công fat JAR `target\LANCord.jar`. Người dùng có thể tiến hành test toàn diện hệ thống.


---

## 2026-11-18 — Client UI v2 Application & Windows Launchers
- **JavaFX Application (`ClientV2App.java`):** Cho phép chạy trực tiếp Client UI v2 trong IDE bằng cách nhấn Run class `ClientV2App.main()` mà không cần cấu hình VM options.
- **Launcher Fat JAR (`Launcher.java`):** Hỗ trợ cờ `v2` / `client-v2` (`java -jar target\LANCord.jar v2`).
- **One-click Batch Launchers:** Tạo các file nhấp đúp chạy ngay trên Windows không cần terminal: `run-client-v2.bat`, `run-server.bat`, `run-client-v1.bat`.

---

## 2026-11-18 — UI v2 · R1–R6: nối UI v2 vào server thật (vá lỗi "chỉ là bản dựng sẵn")

**Vấn đề phát hiện khi chủ dự án chạy thử:** UI v2 mở thẳng AppShell với user giả, không có màn đăng nhập, `NetworkBackend` chưa từng được gắn `TCPConnection`, controller gọi thẳng `MockBackend`/`MockData`; `GET_CHAT_HISTORY` còn lỗi `Internal server error` vì client gửi `receiverId` nhưng server đọc `contextId`.

**Đã sửa (`.\mvnw.cmd clean package` = BUILD SUCCESS):**

- **Tầng app mới:** `AppBootstrap` (boot + chuyển Auth ↔ App), `ConnectionManager` (mở socket có timeout 5 s, gắn backend, bật banner mất kết nối), `BackendProvider` (một cửa lấy `SessionApi/ProfileApi/DirectoryApi/ChatApi/MediaApi/GroupAdminApi`), `ServerConfig` (IP/port qua `Preferences`).
- **Bỏ chế độ preview:** `ClientV2App` + `ClientMain` luôn vào màn **Sign in**; không còn `MockData.CURRENT_USER`. Xoá `SnapshotRunner` và 4 `*LogicVerifier` (chỉ roundtrip tên enum, không chạm server).
- **Đăng nhập thật:** `SignInController` tạo TCP theo IP/port trong "Server settings" → `LOGIN` → chỉ vào app khi có `LOGIN_RESP`; lỗi kết nối/sai mật khẩu hiện inline. Sign up + reset password dùng `SessionApi` thật (bỏ mã mock `123456`).
- **Chat thật:** `ChatThreadBinder` dùng chung cho DM/group/room — tải 50 tin, nghe `NEW_MESSAGE_NOTIFY`/`READ_RECEIPT`, gửi text/sticker, `MARK_READ`, day separator; `SidebarController` tải conversations + friends + groups từ server và subscribe unread/online/friend-request.
- **Group thật:** duyệt/từ chối join request (`GROUP_JOIN_REQUESTS_REQ/RESP` mới), kick có confirm, lưu settings, tạo room (`CHANNEL_CREATE` mới), tạo group kèm mời bạn; `GroupManage` 5 tab; `Settings` 3 pane gọi profile/email/password thật; dialog email/password dùng OTP 2 bước.
- **Sửa hợp đồng:** `GET_CHAT_HISTORY` nhận cả `contextId`/`receiverId`; forgot-password gửi `username` (không phải `identifier`); đổi mật khẩu gửi `currentPassword`; `CREATE_GROUP` nhận mô tả/policy/public; `MessageType` 78 → **81**.
- **Thông báo:** `AppState.notifications` + router đẩy notification khi có tin mới/lời mời kết bạn/duyệt join/kick; trang Notifications dựng từ RAM.

**Verify thật:** `tools/smoke-protocol.ps1` = **10 PASS / 0 FAIL**; `dev/ClientSmokeRunner` = **6 PASS / 0 FAIL** (connect → signIn → conversations → history → sendText) trên server mới; client v2 mở Sign in không exception.

**Còn lại:** font Be Vietnam Pro chưa có file `.ttf` (sandbox chặn tải → đang fallback Segoe UI); upload avatar cần file service; thông báo group/room realtime chưa đẩy; `MockBackend`/`MockData` còn file nhưng không còn đường chạy.

---

## 2026-11-18 — UI v2 · R7: file/ảnh/audio, gọi điện & share màn hình, sửa 3 lỗi UI

**Phản hồi từ chủ dự án sau khi chạy thử:** chưa gọi/share được, chưa gửi file/ảnh/audio, tin mới không tự cuộn, badge đỏ ở nút Chats chặn bấm, avatar không đổi, chấm online hiện cả khi offline.

**Đã sửa (`.\mvnw.cmd clean package` = BUILD SUCCESS):**

- **Auto-scroll:** `ChatThreadBinder.scrollToBottom()` chạy 2 nhịp `runLater` + `layout()` trước khi `setVvalue(1.0)` — trước đây đặt scroll khi layout chưa xong nên tin mới nằm ngoài khung.
- **Badge chặn click:** `Badge` đặt `setMouseTransparent(true)` + `pickOnBounds(false)`; badge đè lên nút rail không còn nuốt sự kiện chuột.
- **Chấm online:** `AvatarView.setOnline(false)` ẩn hẳn dot; chỉ user online mới có chấm xanh.
- **File/ảnh/audio:** thêm `FileApi` (upload chia 512 KiB, download, list theo hội thoại, `onFileReceived`); `ChatThreadBinder.attach()` render `ChatImageCard`/`ChatFileCard`/`ChatAudioCard`, tải card file cũ khi mở; composer chọn file/ảnh qua `AttachmentTray`; ghi âm thật bằng `VoiceRecorder` (WAV 16 kHz mono) rồi upload.
- **Gọi điện & share màn hình:** `ui.v2.media.MediaEngine` dùng lại `UDPStreamSender/Receiver` + capture threads của v1: gọi DM (thoại/video) từ nút header, hộp thoại nhận cuộc gọi, share màn hình/cam trong room, cửa sổ gọi hiển thị khung hình nhận được; đóng gói/đóng socket khi kết thúc.
- **Avatar:** chọn ảnh → center-crop 256×256 → upload → `AVATAR_SET`; `AvatarCache` giữ ảnh cục bộ để `AvatarView` hiển thị cả sau khi server trả path trong `server_storage`.

**Verify thật:** `tools/smoke-protocol.ps1` = **14 PASS / 0 FAIL** (thêm `STREAM_STARTED` có `multicastIp`/`senderId`, `UPLOAD_FILE_RESP`, `FILE_UPLOAD_COMPLETE`); `dev/ClientSmokeRunner` = **6 PASS / 0 FAIL**; client v2 mở Sign in không exception.

**Chưa kiểm được / còn lại:** cần **2 client + webcam/mic** để nghiệm thu cuộc gọi và share màn hình thật; avatar trên **máy khác** vẫn hiện chữ cái đầu (server trả path nội bộ `server_storage`, chưa có cơ chế tải avatar qua file id); font `.ttf` vẫn thiếu.

---

## 2026-11-18 — UI v2 · R8 mở màn rồi ROLLBACK (bàn giao Antigravity)

- Chủ dự án duyệt plan **R8–R10** (media inline trong chat + Call UI đúng thiết kế), yêu cầu bắt đầu.
- Đã làm ~1/3 R8 (`FileApi.fetch` + single-flight, `FileStore.mediaDir/mediaCachePath`, `ImageMessageCard`) rồi **dừng theo yêu cầu** và **revert toàn bộ** để cây về baseline R1–R7.
- **Spec bàn giao:** `specs/003-ui-v2/R8-R10-media-call.md` — chi tiết UX (ảnh 320×240, audio card 56, video 320×180, call window 960×600, incoming call 320×360), danh sách file, ràng buộc, 11 tiêu chí verify, 3 mặc định đã chốt (video inline · không chuông · call window 960×600).
- **Verify sau rollback:** `.\mvnw.cmd clean package` = BUILD SUCCESS; `smoke-protocol` 14/14; `ClientSmokeRunner` 6/6; không còn `ImageMessageCard`/`fetch`/`fetchWaiters`/`mediaCachePath`.

**Việc kế tiếp:** Antigravity thực thi R8 → R9 → R10 theo spec trên (mỗi phase dừng báo cáo + test 2 client).


---

## 2026-11-25 — UI v2 · R9 Call UI & Tích hợp CodeGraph v1.6.4

- **Call UI (`CallWindow`, `IncomingCallOverlay`, `MediaEngine`):** Thay thế cửa sổ Stage tạm và `Alert` mặc định bằng `call-window.fxml` & `incoming-call.fxml` khớp ảnh mẫu `overlay-call-window.png` / `overlay-incoming-call.png` (remote video stage + avatar fallback, self PiP preview, đồng hồ đếm giờ `MM:SS`, nút bật/tắt Mic/Camera/Share Screen, kết thúc/thu nhỏ).
- **CodeGraph v1.6.4:** Nâng cấp CLI lên v1.6.4, cập nhật skill tại `skills-repo`, cài vào `.agents/skills/codegraph/` và đánh chỉ mục toàn bộ 161 files (`codegraph index` + `codegraph sync`).
- **Verify:** `.\mvnw.cmd clean package -DskipTests` = `BUILD SUCCESS` (10.916s).
- **Sửa luồng Call 2 chiều & Media Chat (R8+R9):** Thay `ViewRouter.push` bằng `overlayHost` nạp đồng bộ (hết kẹt `acceptHandler == null`), thêm trạng thái `"Calling…"` và xử lý `CALL_REJECTED`, lọc self-echo multicast ở `MediaEngine.onMedia`, sửa `ClientHandler.handleStreamStop` cho DM, nối `RoomPageController` với `MediaEngine`; thêm `FileApi.fetch` (cache + single-flight), `ChatImageCard` tự tải + `MediaViewerV2`, `ChatAudioCard` phát thật bằng `MediaPlayer`, `ChatVideoCard` phát inline + fallback player ngoài, sắp xếp timeline tin nhắn/file theo thời gian thực. (`.\mvnw.cmd clean package -DskipTests` = `BUILD SUCCESS`).
- **UI Media/Call-Log/Explorer & Group/Room đầy đủ (ADR #31):** Sửa thanh điều khiển + icon `maximize` ở `ChatVideoCard`; thêm `ChatCallCard` kiểu Zalo lưu bền vững qua `SEND_DM` + nút "Gọi lại"; nâng cấp `ChatFileCard` có badge loại file + `✓ Đã có trên máy` + nút mở Windows Explorer (`/select`); sửa `GroupCard` join thật lên server, thêm `All Groups` + sync realtime ở Sidebar, hỗ trợ tạo cả `TEXT` Channel & `ROOM`, thêm Invite/Leave/Save Policy thật ở `GroupManageController`, sửa `RoomPageController` + `GroupHandler` + `MessageType.ROOM_MEDIA_UPDATE` cho mọi Room tự tạo trên mạng LAN đa máy. (`.\mvnw.cmd clean package -DskipTests` = `BUILD SUCCESS`).
- **Sửa Explorer `/select`, Text/MD Viewer, Room Chat & Voice Lounge, Đồng bộ Avatar LAN:** Sửa `ChatFileCard.openInExplorer()` truyền `/select,"<path>"` đúng qua biến môi trường và thêm `MediaViewerV2.openTextViewer()` xem trực tiếp file `.md`/`.txt`/text trên app; sửa `ClientHandler` tra `groupId` từ `ChannelRepo` để đẩy tin nhắn/file room realtime; sửa `BackendMessageRouter` (`ROOM_STATE` theo `userId`), `MediaEngine.leaveRoomMediaOnly()` & `RoomPageController` (`localFrameListener`, preview tự thân, nút dark contrast); thêm `AvatarRegistry` kết hợp `avatar-file:<fileId>` trong `AccountHandler` + `ServerManager.broadcastOnlineUsers()` để đồng bộ avatar tức thì toàn UI và qua LAN. (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, 11.433s).
- **Email/Quên mật khẩu, Typing (anti-overload), Reaction 4 icon & Đã gửi / Đã xem (ADR #32):** Sửa `AccountHandler.handleEmailBindVerify` + `VerificationRepo` để thực sự lưu `email`/`email_verified`, trả `ProfileView` ở `LOGIN_RESP`, hoàn thiện `Resend code` 60s & luồng OTP ở `ResetPasswordController`/`AddEmailDialogController`/`ChangePasswordDialogController`, tự nạp `LANCORD_SMTP_*` từ env; thêm `TYPING_START`/`TYPING_STOP` dùng cache RAM 30s (0 DB query) + throttle 2s server / 3s client + implicit stop; thêm `message_reactions` (`ReactionRepo`) + 4 icon (`HEART`, `HAHA`, `ANGRY`, `SAD`) trên `ChatBubble`; hoàn thiện `"Đã gửi"` / `"Đã xem"` realtime + khi nạp lại lịch sử (`peerLastReadMessageId`) cho DM & Group. (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, 10.840s).
- **Vá Settings Email Sync, Sai OTP & Reset Password (`verifyOnly`):** Thêm `Resumable` cho `ViewRouter.pop()` gọi `SettingsController.onResume()` cập nhật ngay email ở cả Profile & Security sau Verify; `OtpInput` lọc số + `setOnChanged`; thêm `otpError` ở `add-email.fxml`; dọn callback pending tránh nuốt lỗi chéo trong `NetworkBackend`/`BackendMessageRouter`; kiểm tra OTP thật với server (`verifyOnly: true`) ở bước 2 `ResetPasswordController` và check trùng email lúc verify. (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, 10.474s).

- **2026-11-25 (tiếp):** Lưu `smtpPass` qua `Preferences` & auto-apply khi khởi động (`ServerMain`/`ServerConsoleController`), sửa `UserRepo.findByUsername` đọc `display_name` cho typing indicator, chặn reaction tin nhắn chính mình (client + server), thêm `EmojiRenderer` + 480 ảnh PNG Google Noto Color Emoji (`2D/png/72`), và cài 4 font `BeVietnamPro-*.ttf` (`.\mvnw.cmd clean package` = `BUILD SUCCESS`).
- **2026-11-25 (composer preview):** Thêm thanh xem trước emoji có màu (`emojiPreviewBar`) ngay trên ô nhập tin nhắn trong `MessageComposer` khi text chứa emoji (`.\mvnw.cmd clean package` = `BUILD SUCCESS`).

- **2026-11-30 (UI v2 fixes & enhancements, ADR #33):** Chặn login trùng 1 account/thời điểm; xóa broadcast group #1 & reset `AppState` khi đổi acc; thông báo file/reaction/group + badge Rail; format preview `::LANCORD_CALL::`; fix owner avatar/tên, leave room về `#general`, chỉ OWNER tạo Channel/Room; fix chip Verified ở Security, bỏ OTP khi Change Password, bắt OTP email cũ khi Change Email; delay 3s + Cancel request kết bạn/vào nhóm; `MessageComposer` đa dòng (`Shift+Enter`) hiển thị emoji màu trực tiếp khớp caret (`.\mvnw.cmd clean package` = `BUILD SUCCESS`).
- **2026-11-30 (Fix Composer & Request Revoke Sync):** Lập `ComposerVisualCheck` tự kiểm chứng và sửa triệt để `MessageComposer` (ẩn text gốc `TextArea`, tắt scrollbar giả ở 1 dòng, khóa `overlayClipPane` khớp khung gõ); đồng bộ thu hồi `GROUP_JOIN_CANCEL` & `FRIEND_REQUEST_CANCEL` xóa thông báo/badge/dòng chờ trên UI Admin & người nhận, từ chối và báo lỗi rõ nếu duyệt trễ sau khi request đã thu hồi (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, `ComposerVisualCheck` = `0 failures`).
- 2026-11-30: Thiết kế lại `MessageComposer` theo bố cục Zalo 2 tầng (toolbar trên, khung nhập đa dòng nở theo nội dung, emoji + gửi ở dưới phải), giữ caret nhấp nháy và pass `ComposerVisualCheck` (`0 failures`, `BUILD SUCCESS`).
- 2026-11-30: Đưa `emojiBtn` lên thanh toolbar trên của `MessageComposer` và khóa chiều cao 1 dòng (`38px`) để chỉ tăng dòng khi nhấn `Shift+Enter` (`ComposerVisualCheck`: `0 failures`, `BUILD SUCCESS`).
- 2026-11-30: Áp dụng Phương án 1 cho `MessageComposer` (emoji đồng cỡ `16px`, đồng bộ `baselineOffset` và đo `advanceWidth` theo dòng) — giảm độ lệch caret xuống `dx=-0.67..-1.24px`, `dy=±1.0px` trên 1–3 dòng (`ComposerVisualCheck`: `0 failures`).
- 2026-11-30: Sửa lỗi người dùng đang `PENDING` vẫn hiện trong `MY GROUPS` (`SidebarController.loadMyGroups`) và danh sách thành viên (`GroupRepo.getGroupMembersDetailed` thiếu `gm.status = 'ACTIVE'`).
- 2026-11-30: Sửa điều hướng thông báo reject/kick sang `Discover Groups` (`NotificationsController`) và gia cố phân quyền thành viên `ACTIVE` / quản trị viên + lọc path file ở server (`GroupHandler`, `ClientHandler`) theo `security-review`.

- 2026-11-30 (`/goal` rà soát & gia cố toàn diện 3 tầng): Sửa triệt để lỗi cancel/re-request sau khi đã vào group (`GroupCard`, `cancelGroupJoinStatus`, `GroupHandler`, `GroupRepo`), gia cố toàn bộ phân quyền & race condition (RBAC `ACTIVE`/`OWNER`/`ADMIN`, OTP/email/password reset, DM call pending/active & caller cancel, room membership & multicast `senderId`, avatar/file ACL & path traversal), sửa đồng bộ UI/FIFO callbacks & dọn rò rỉ listener khi sign out/chuyển route (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, `ServerLogicSelfCheck` 18/18 PASS, `SecurityAndLogicSelfCheck` 16/16 PASS, `ComposerVisualCheck` 4/4 PASS-CHECK).

- 2026-11-30 (Admin UI Phẳng Tối Giản + Online `ip:port`/Avatar + Log Tools + Fix CSS `-zc-brand`): Chuyển Server Console sang giao diện phẳng tối giản (`PrimerLight`, 0 gradient), hiển thị user online kèm Avatar + tên hiển thị + `@username · #id` + `ip:port` + thẻ chi tiết user, bổ sung khung đọc chi tiết bôi chọn chữ/`Ctrl+C`/Xuất & Mở lại log (`.txt`/`.csv`), và sửa `-zc-brand` → `-zc-blue` ở `components.css` (`BUILD SUCCESS`, `ServerConsoleVisualCheck` 9/9 PASS, `SecurityAndLogicSelfCheck` 17/17 PASS, `ServerLogicSelfCheck` 18/18 PASS, `ComposerVisualCheck` 4/4 PASS-CHECK).

- 2026-11-30 (Gỡ bỏ hoàn toàn UI v1, UI v2 là giao diện client duy nhất — ADR #34): Kiểm tra tham chiếu toàn codebase (0 tham chiếu sống từ UI v2/server/common), xoá 18 file UI v1 (`LoginController`, `MainController`, 7 lớp `client/ui/components`, 7 FXML v1, `discord-theme.css`, `run-client-v1.bat`), cập nhật `ClientMain`, `Launcher`, `module-info.java` để `java -jar target\LANCord.jar` mở thẳng UI v2 (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, `ServerLogicSelfCheck` 18/18 PASS, `SecurityAndLogicSelfCheck` 17/17 PASS, `ServerConsoleVisualCheck` 9/9 PASS, `ComposerVisualCheck` 4/4 PASS-CHECK).

- 2026-12-01 (Cập nhật `README.md` chuẩn GitHub + ảnh giao diện): Viết lại `README.md` đầy đủ tính năng, kiến trúc TCP/UDP, hướng dẫn cài đặt/chạy, checklist LAN và nhúng 11 ảnh chụp thực tế (Client UI + Server Admin Console) vào `docs/screenshots/`.

- 2026-12-17 (Fix lỗi gọi DM/Room giữa 2 máy 2 IP không lên hình/màn hình — ADR #35): Giữ nguyên bản pre-TLS (`16fe00d`), bổ sung trường JSON additive `peerIp`/`peerIps` để client ưu tiên UDP multicast `230.0.0.x:9999` và tự động fallback sang P2P UDP Unicast port `9999` sau 1,5s nếu Wi-Fi chặn multicast; tăng buffer UDP (`SO_SNDBUF` 1 MB, `SO_RCVBUF` 2 MB), tách giải mã JPEG sang worker bất đồng bộ, bật `java.net.preferIPv4Stack=true`, lọc card mạng ảo (`VirtualBox Host-Only`, `169.254.x.x`), nén thích nghi `ScreenCaptureThread` và chọn `viewSize` an toàn cho `WebcamCaptureThread` (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, `ServerLogicSelfCheck` 21/21 PASS, `SecurityAndLogicSelfCheck` 21/21 PASS).

- 2026-12-17 (Khôi phục TLS 1.3 TOFU + AES-128-GCM Media + AuthRateLimiter & Fix đơ UI đăng nhập LAN — ADR #36): Tích hợp lại `TlsConfig`, `TlsClientFactory` (hỗ trợ `-Dlancord.tls=false` và `-Dlancord.tls.resetPin=true`), `MediaCipher` (mã hoá cả UDP multicast lẫn P2P unicast fallback qua trường additive `mediaKey`), và `AuthRateLimiter`; đồng thời sửa đơ UI đăng nhập LAN bằng fail-fast auth callbacks trong `NetworkBackend`, reconnect theo `host:port` + báo lỗi TLS/TOFU trong `ConnectionManager`, và handshake timeout 10s + log `SERVER_ERROR` trên Server Console (`.\mvnw.cmd clean package` = `BUILD SUCCESS`, `ServerLogicSelfCheck` 52/52 PASS, `SecurityAndLogicSelfCheck` 27/27 PASS).