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
