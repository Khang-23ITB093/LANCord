# WORKLOG — LANCord

> **Nhật ký từng bước**, để phiên sau biết đang dở ở đâu khi phiên trước bị ngắt (mất mạng, hết token, crash).
> Quy tắc: chỉ **nối thêm** block mới ở cuối; không sửa block của host khác. Khi worklog mâu thuẫn với git thì **git thắng**.
> Đọc file này trước khi sửa code — xem `.agents/rules/70-resume-protocol.md`.
> Format 1 block: `host · thời gian · task` / `status` / `doing` / `files` / `next` / `verify` / `ngoài-repo`.
> `status`: `in-progress` (đang làm dở) · `done` (bước xong, đã verify) · `broken` (code đang hỏng — **đừng build rồi kết luận**).
> Dọn dẹp: khi block chuyển `done`, tóm tắt 1 dòng vào `PROGRESS.md`; giữ tối đa ~10 block gần nhất (lịch sử cũ đã có trong git).

---

## dsh · 2026-11-04T22:20+07:00 · task: dot0-charter + dot1-fix
status: in-progress
doing: Đợt 1 mới xong phần 1 (server/protocol/DB/build/docs). Phần 2 (UI) chưa làm.
files: đã sửa 15 file (ServerManager, ClientHandler, TCPConnection, JsonUtil, User, DatabaseManager, FileRepo, MessageRepo, module-info, main.fxml, schema.sql, README, PROGRESS, .gitignore) + tạo 22 file (.agents/, AGENTS.md, CLAUDE.md, docs/flows/, specs/_TEMPLATE/)
next:
  1. `MainController:679-683` — `onAcceptCall` không reset context → lộ tin nhắn DM cũ + "In call with <tên cũ>". Gom thành `openConversation(type,id)`.
  2. `MainController:358-372` — thiếu `case ERROR` sau login → mọi lỗi server im lặng. Thêm `case ERROR -> showError(...)`.
  3. `ChatFileMessageController:133-142`, `ChatAudioMessageController:194`, `ChatImageMessageController:66,76,94`, `MainController:891-922` — `Files.write`/`readAllBytes`/`ImageIO.read` đang chạy trên FX thread → chuyển sang `Task`/thread riêng.
  4. `MainController` — nối `TCPConnection.setOnDisconnected` (đã có ở tầng network) để hiện cảnh báo "mất kết nối".
  5. `client_downloads` → `client_downloads/{username}` (6 chỗ dùng chung, 3 client cùng máy sẽ lẫn file).
  6. Dọn 5 `catch {}` rỗng + 33 `printStackTrace` còn lại.
  7. Verify: chạy kịch bản 3 client trong `.agents/rules/60-verify-protocol.md` (chưa chạy được vì cần GUI + MySQL).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS, chạy 2 lần: sau nhóm server/protocol và sau khi hạ giới hạn file). **Chưa có test tự động → "xanh" chỉ là compile + đóng gói.**
ngoài-repo: cần nạp lại `schema.sql` vào MySQL vì đã thêm 2 index (`idx_messages_type_receiver_time`, `idx_files_context_time`). Chưa chạy.
note: việc ⑨ (đổi khoá kênh DM sang 10000+userId) **hoãn** — client gửi `STREAM_STOP` bằng `otherUserId` nên sửa 1 phía sẽ kẹt trạng thái live; xem decision #5 trong `.agents/context/architecture.md`.

## dsh · 2026-11-04T22:26+07:00 · task: resume-protocol
status: done
doing: thêm Resume Protocol (WORKLOG + rule 70) và cập nhật skill project-charter ở skills-repo
files: WORKLOG.md (mới) · .agents/rules/70-resume-protocol.md (mới) · AGENTS.md · 00-project-protocol.md · 40-git-workflow.md · .agents/context/charter.md
next: không đổi — vẫn là 7 việc UI của Đợt 1 phần 2 nêu ở block trên
verify: validator PASS (2 warning không chặn: 40-dòng rule + 3 câu hỏi mở). Không sửa code Java nên không cần build lại.
ngoài-repo: skills-repo/skills/project-charter — SKILL.md 309→354 dòng (thêm Phase R, hard rule 9, anti-patterns), references/templates.md 285→410 dòng. Chưa commit trong repo skill.

## dsh · 2026-11-06T14:10+07:00 · task: server-console (specs/002)
status: in-progress
doing: Bước 0 — ghi decision #9/#10 + sửa charter/rule 10 + tạo specs/002-server-console. **Chưa sửa code Java.**
files: .agents/context/architecture.md · .agents/context/charter.md · .agents/rules/10-architecture.md · specs/002-server-console/{spec,plan,tasks,verify}.md
next:
  1. Bước 1: `server/observe/` — `EventKind`, `ServerEvent`, `ServerEventBus` (queue 5.000, `offer`, đếm `dropped`)
  2. Bước 2: `server/core/ServerRuntime` (`start(port)`/`stop()`) + `ServerMain` (`--headless`, `--port`, fallback console)
  3. Bước 3: bám sự kiện `ClientHandler`/`ServerManager` + `getRemoteAddress()`/`getConnectedAt()` + `user` volatile + `snapshotOnline()`/`resetForRestart()`
  4. Bước 4: `server/ui` (`server-console.fxml`, `ServerConsoleController`, `ActivityLogView`, `OnlineUsersView`, `StatusBarView`, `server-console.css`) + `module-info` exports/opens
  5. Bước 5: `login.fxml` + `LoginController` nhận port (mặc định 8888, prefs `lastServerPort`)
  6. Bước 6: docs (`AGENTS.md`, `README.md`, `docs/flows/00-overview.md`, `60-verify-protocol.md`, `PROGRESS.md`) + build cuối
verify: build cuối gần nhất `.\mvnw.cmd -q compile` exit 0 (2026-11-06, trước khi sửa doc). Chưa build lại sau bước 0 vì chỉ đổi markdown.
ngoài-repo: cần MySQL đang chạy + `schema.sql` đã nạp (2 index của Đợt 1) và desktop thật để chạy kịch bản verify GUI.
note: Đợt 1 phần 2 (7 việc UI client) **tạm gác** theo yêu cầu — vẫn nằm ở block `dsh · 2026-11-04T22:20`.

## dsh · 2026-11-06T14:42+07:00 · task: server-console (specs/002) — kết thúc
status: done
doing: Xong phần code + docs của Server Console (6 bước trong `specs/002-server-console/plan.md`): GUI mặc định, `--headless`, chọn port, event bus 24 loại sự kiện, bảng hoạt động + online, Start/Stop, ô PORT ở client.
files: tạo `server/observe/{EventKind,ServerEvent,ServerEventBus}.java` · `server/core/ServerRuntime.java` · `server/ui/{ServerConsoleApp,ServerConsoleController,ActivityLogView,OnlineUsersView,StatusBarView}.java` · `resources/.../server/ui/{server-console.fxml,server-console.css}` · `specs/002-server-console/{spec,plan,tasks,verify}.md`
  sửa: `ServerMain` · `ClientHandler` · `ServerManager` · `module-info` · `LoginController` · `login.fxml` · `architecture.md` · `charter.md` · `10-architecture.md` · `AGENTS.md` · `README.md` · `docs/flows/00-overview.md` · `60-verify-protocol.md` · `PROGRESS.md`
next:
  1. Chạy kịch bản **2–9** trong `specs/002-server-console/verify.md` (cần MySQL + desktop thật + chuột).
  2. Quay lại **Đợt 1 phần 2** của client — 7 việc ở block `dsh · 2026-11-04T22:20` (onAcceptCall reset context, `case ERROR`, I/O ra khỏi FX thread, nối `setOnDisconnected`, `client_downloads/{username}`, 5 `catch {}` + 33 `printStackTrace`, kịch bản 3 client).
  3. Còn treo: xoá 2 file chết `client/network/UDPStream{Sender,Receiver}.java` (QĐ #3 ghi đã xoá nhưng file vẫn còn) — **cần duyệt trước khi xoá**.
verify: `.\mvnw.cmd clean package` = **BUILD SUCCESS** (2026-11-06 14:40:57, không warning compiler). Chạy thật: `server --headless --port 8890` → `netstat` LISTENING + `TcpClient` connect True; client giả gửi `LOGIN` khi MySQL tắt → console in `Kết nối · 127.0.0.1` + `Lỗi xử lý · type=LOGIN · CommunicationsException`, client nhận `{"type":"ERROR",...}`; GUI server (port 8894) và GUI client sống 9 s, không exception FXML.
ngoài-repo: cần MySQL đang chạy + `schema.sql` đã nạp để chạy kịch bản 2–9. **Chưa commit gì** — HEAD vẫn `669ea06`.


## antigravity · 2026-11-18T16:17+07:00 · task: checkpoint-server-console
status: done
doing: checkpoint git cho Server Console (specs/002) + xoá 2 file chết UDPStreamSender/Receiver
files: xoá 2 file (client/network/UDPStream{Sender,Receiver}.java) · commit toàn bộ đợt Server Console + Charter + Đợt 1 baseline
next: bắt đầu Đợt 1 phần 2 (Client UI fixes) — 7 việc ở block 2026-11-04
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS, target/LANCord.jar)
ngoài-repo: none


## antigravity · 2026-11-18T16:22+07:00 · task: dot1-part2-client-ui-fixes
status: in-progress
doing: Đợt 1 phần 2 (Client UI fixes) — reset context onAcceptCall, bắt ERROR, I/O ra khỏi FX thread, cảnh báo mất kết nối, client_downloads/{username}, dọn 5 catch rỗng + printStackTrace
files: ClientMain.java, MainController.java, ChatFileMessageController.java, ChatAudioMessageController.java, ChatImageMessageController.java, ScreenCaptureThread.java, WebcamCaptureThread.java, UDPStreamReceiver.java
next:
  1. Thêm ClientMain.getDownloadDir() và refactor 6 điểm dùng
  2. Đưa I/O file/image ra background thread trong message controllers
  3. Sửa MainController (onAcceptCall, case ERROR, setOnDisconnected)
  4. Dọn 5 catch rỗng + printStackTrace
  5. Verify build package
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T16:39+07:00 · task: dot1-part2-client-ui-fixes — kết thúc
status: done
doing: Hoàn thành toàn bộ Đợt 1 phần 2 (Client UI fixes & Thread Safety).
files: sửa ClientMain.java, MainController.java, ChatFileMessageController.java, ChatAudioMessageController.java, ChatImageMessageController.java, ScreenCaptureThread.java, WebcamCaptureThread.java, UDPStreamReceiver.java, MediaViewer.java, LoginController.java, PROGRESS.md, WORKLOG.md
next:
  1. Kiểm thử thực tế đa client trên mạng LAN (hoặc localhost) cùng Server Console.
  2. Tạo commit cho đợt fix Client UI khi được yêu cầu.
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS, 9.748 s, 0 compiler warnings/errors, tạo `target/LANCord.jar`). Đã kiểm tra 0 catch rỗng, 0 printStackTrace ở client, 0 hardcode client_downloads.
ngoài-repo: none
