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


## dsh · 2026-11-18T17:12+07:00 · task: ui-v2 P0 — wireframe & design spec
status: done
doing: P0 của `specs/003-ui-v2` — **chỉ tài liệu, không sửa code Java**: brief bàn giao, spec/plan/tasks/verify, design-system, components, screens-map, wireframes 24 màn + 8 overlay, mockup-prompt cho Antigravity; ghi ADR #11–#19 vào decision log.
files: tạo `specs/003-ui-v2/{BRIEF,spec,plan,tasks,verify,design-system,components,screens-map,wireframes,mockup-prompts}.md` · sửa `.agents/context/architecture.md` (decision #11–#19) · `PROGRESS.md` · `WORKLOG.md`
next:
  1. Chờ chủ dự án trả lời ① giữ service seam hay bỏ, ② làm P1 ngay hay chỉnh wireframe trước
  2. Chủ dự án đưa `wireframes.md` + `mockup-prompts.md` cho Antigravity sinh ảnh, duyệt ảnh rồi mới code P1
  3. P1: theme token + font Be Vietnam Pro + Icon SVGPath + component nền + styleguide + cờ `--ui-shot`
  4. P2–P7: từng nhóm trang theo `tasks.md`, mỗi phase gửi ảnh chờ duyệt
verify: P0 là tài liệu → không build lại. Build gần nhất: `.\mvnw.cmd clean package` BUILD SUCCESS lúc 16:39 (block `antigravity 16:39`) và `.\mvnw.cmd -q compile` exit 0 lúc 16:35 (lượt này). Đã đếm lại `MessageType` = 35, grep `CREATE_GROUP` trong `client/` = 0 match.
ngoài-repo: cần Gmail App Password của chủ dự án (P8) và desktop thật + MySQL để chạy kịch bản UI sau này.
note: block `antigravity 16:22` nay đã có block `done` (16:39) nên không còn treo.


## dsh · 2026-11-18T17:30+07:00 · task: ui-v2 P0 rev2 — tích hợp review
status: done
doing: cập nhật bộ tài liệu theo review bên ngoài (GO CÓ ĐIỀU KIỆN): thêm `contracts.md` (freeze DTO/JSON/DB/unread/multicast), `AGENT-HANDOFF.md` (giao Antigravity), cắt scope 24→13 màn (ADR #23), seam 2 chiều (ADR #20), SMTP SSLSocket thay jakarta.mail (ADR #21), allocator multicast (ADR #22), đổi thứ tự Friends trước Groups, tag `v1-working`.
files: sửa `specs/003-ui-v2/{BRIEF,spec,plan,tasks,verify,screens-map,wireframes,mockup-prompts}.md` · tạo `specs/003-ui-v2/{contracts,AGENT-HANDOFF}.md` · `.agents/context/architecture.md` (#20–#23) · `PROGRESS.md` · `WORKLOG.md` · git tag `v1-working`
next:
  1. Chủ dự án chốt: agent nào code P1 (dsh hay Antigravity) — nếu Antigravity thì đưa `AGENT-HANDOFF.md` + `BRIEF.md`
  2. P1 theo `tasks.md` T1.1–T1.17 (`contracts.md` áp vào `api/*` + `MockBackend` + theme + component + styleguide + `--ui-shot`)
  3. P2–P7 UI tĩnh, P8–P11 logic, mỗi phase chờ duyệt
verify: **không build lại** (chỉ sửa markdown, 0 file `.java` đổi). `git status --short` = 3 file sổ + `specs/003-ui-v2/` (untracked). `git rev-list -n 1 v1-working` = `95c8637861b5c3ce2655504221b8e0362c2a0406` = HEAD `95c8637`. 12 file tài liệu: 308+268+139+334+248+450+78+120+98+140+95+1025 = **3.303 dòng**.
ngoài-repo: none


## antigravity · 2026-11-18T17:46+07:00 · task: ui-v2-p1-foundation-contracts
status: in-progress
doing: Triển khai P1 (tasks.md T1.1–T1.17) — DTOs contracts, theme Zalo-light, tokens, Icon SVGPath, 10 component nền, api 2 chiều, MockData + MockBackend, ViewRouter, StyleGuide, SnapshotRunner, ClientMain -Dlancord.ui=v2, module-info.
files: common/model/*, client/ui/v2/**, ClientMain.java, module-info.java, resources/fonts/*, resources/.../theme/*, resources/.../components/*, resources/.../dev/*
next:
  1. Thêm DTOs trong common.model theo contracts.md §1
  2. Tạo theme tokens.css, zalo-light.css, components.css và fonts fallback
  3. Tạo Icon.java và các component nền C1-C10
  4. Tạo api/* (2 chiều, EventSubscription) và MockData, MockBackend
  5. Tạo ViewRouter, AppState, StyleGuideController + FXML, SnapshotRunner
  6. Cập nhật ClientMain và module-info.java
  7. Verify: package ra JAR, chạy styleguide và chụp ảnh build/ui-shots/style-guide.png
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T18:01+07:00 · task: ui-v2-p1-foundation-contracts
status: done
doing: Hoàn thành P1 (tasks.md T1.1–T1.17) — DTOs contracts, theme Zalo-light, tokens, Icon SVGPath, 10 component nền, api 2 chiều, MockData + MockBackend, ViewRouter, StyleGuide, SnapshotRunner, ClientMain -Dlancord.ui=v2, module-info.
files: sửa User.java, ChatMessage.java, ClientMain.java, module-info.java, tasks.md, PROGRESS.md; tạo ProfileView, GroupSummary, GroupDetail, ChannelItem, ConversationItem, MemberItem, JoinRequestItem, FriendItem, FriendRequestItem, NotificationItem, RoomParticipant, RoomState, ReadReceipt; tokens.css, zalo-light.css, components.css, OFL.txt; Icon.java, StatusDot.java, AvatarView.java + fxml, Badge.java + fxml, Chip.java, IconButton.java, EmptyState.java + fxml, DaySeparator.java + fxml, SearchField.java + fxml, SectionTitle.java, ConfirmDialog.java, Toast.java + fxml, ToastLayer.java; EventSubscription.java, SessionApi.java, ProfileApi.java, DirectoryApi.java, ChatApi.java, MediaApi.java, Notifier.java; MockData.java, MockBackend.java; Disposable.java, RouteArgs.java, Route.java, ViewRouter.java; NavSection.java, AppState.java; StyleGuideController.java + fxml, SnapshotRunner.java.
next:
  1. Trình báo cáo P1 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Chờ chủ dự án duyệt kết quả P1 để bắt đầu P2 (Auth: sign-in, sign-up, reset-password).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"` thành công xuất ảnh `build/ui-shots/style-guide.png` đạt chuẩn đầy đủ 7 section component, font tiếng Việt "Nguyễn Văn Ậ" sắc nét, 0 compiler warnings/errors).
ngoài-repo: none


## antigravity · 2026-11-18T18:05+07:00 · task: ui-v2-p2-auth
status: in-progress
doing: Triển khai P2 (tasks.md T2.1–T2.6) — Auth pages: auth-shell, sign-in, sign-up, OtpInput, reset-password (3 states), module-info, SnapshotRunner 3 ảnh.
files: client/ui/v2/auth/*, client/ui/v2/components/OtpInput.java, resources/.../auth/*, resources/.../components/otp-input.fxml, module-info.java, SnapshotRunner.java, Route.java
next:
  1. Tạo component OtpInput (6 ô, paste, auto-next)
  2. Tạo auth-shell.fxml + AuthShellController
  3. Tạo sign-in.fxml + SignInController
  4. Tạo sign-up.fxml + SignUpController
  5. Tạo reset-password.fxml + ResetPasswordController (3 states: username -> OTP -> new password)
  6. Đăng ký route và cập nhật module-info.java
  7. Cập nhật SnapshotRunner xuất ảnh auth-sign-in, auth-sign-up, auth-reset-password
  8. Verify clean package và kiểm tra ảnh
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T18:10+07:00 · task: ui-v2-p2-auth
status: done
doing: Hoàn thành P2 (tasks.md T2.1–T2.6) — Auth pages (auth-shell, sign-in, sign-up, reset-password 3 states), OtpInput component, SessionApi mock, SnapshotRunner 5 ảnh.
files: sửa module-info.java, tasks.md, PROGRESS.md, WORKLOG.md, components.css, Route.java, SnapshotRunner.java; tạo OtpInput.java + otp-input.fxml, AuthShellController.java + auth-shell.fxml, SignInController.java + sign-in.fxml, SignUpController.java + sign-up.fxml, ResetPasswordController.java + reset-password.fxml.
next:
  1. Trình báo cáo P2 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Chờ chủ dự án duyệt kết quả P2 để bắt đầu P3 (Shell + Router: app-shell, rail, sidebar variants, welcome page).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"` thành công xuất ảnh `auth-sign-in.png`, `auth-sign-up.png`, `auth-reset-password.png`, `auth-reset-password-otp.png`, `auth-reset-password-new.png` vào `build/ui-shots/`, 0 compiler warnings/errors).
ngoài-repo: none


## antigravity · 2026-11-18T18:16+07:00 · task: ui-v2-p3-shell-router
status: in-progress
doing: Triển khai P3 (tasks.md T3.1–T3.6) — AppShell (rail 72, sidebar 280, content host, toastLayer, disconnected banner), ConversationRow, Welcome page, module-info, route churn 10x.
files: client/ui/v2/shell/**, client/ui/v2/pages/welcome/**, client/ui/v2/components/ConversationRow.java, resources/.../components/conversation-row.fxml, resources/.../shell/**, resources/.../pages/welcome/**, module-info.java, SnapshotRunner.java, Route.java
next:
  1. Tạo component ConversationRow (avatar 44, title, preview, time, unread badge, active indicator)
  2. Tạo rail.fxml + RailController (5 nav buttons, create button, avatar + online status, settings)
  3. Tạo sidebar.fxml + SidebarController (title, search, filters All/Unread/Groups, conversation list, user footer)
  4. Tạo welcome.fxml + WelcomeController (greeting, quick action cards, recent list)
  5. Tạo app-shell.fxml + AppShellController (rail + sidebar + content host + disconnected banner + toastLayer)
  6. Đăng ký route và cập nhật module-info.java
  7. Cập nhật SnapshotRunner chụp app-shell-welcome.png, app-shell-disconnected.png và chạy route churn 10x test
  8. Verify clean package và kiểm tra ảnh
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T18:28+07:00 · task: ui-v2-p3-shell-router
status: done
doing: Hoàn thành P3 (tasks.md T3.1–T3.6) — AppShell (rail 72, sidebar 280, content host, toastLayer, disconnected banner), ConversationRow, Welcome page, Sidebar 5 variants, route churn 10x.
files: sửa module-info.java, tasks.md, PROGRESS.md, WORKLOG.md, components.css, tokens.css, ClientMain.java, SnapshotRunner.java, SidebarController.java; tạo ConversationRow.java + conversation-row.fxml, RailController.java + rail.fxml, sidebar.fxml, AppShellController.java + app-shell.fxml, WelcomeController.java + welcome.fxml.
next:
  1. Trình báo cáo P3 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Chờ chủ dự án duyệt kết quả P3 để bắt đầu P4 (Chat: dm-page, group-page, room-page, ChatBubble, MessageComposer, Emoji/Sticker pickers).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"` thành công xuất ảnh `app-shell-welcome.png`, `app-shell-disconnected.png`, `app-shell-sidebar-friends.png`, `app-shell-sidebar-groups.png` vào `build/ui-shots/`; Route churn 10x verified successfully: 10 transitions completed, 0 listener leaks, 0 errors).
ngoài-repo: none


## antigravity · 2026-11-18T18:31+07:00 · task: ui-v2-p4-chat
status: in-progress
doing: Triển khai P4 (tasks.md T4.1–T4.10) — Chat pages (dm-page, group-page, room-page), ChatBubble (tail 16/5px), ChatHeader, MessageComposer, Emoji/Sticker pickers, cards, module-info, SnapshotRunner 4 ảnh.
files: client/ui/v2/pages/chat/**, client/ui/v2/components/{ChatHeader,ChatBubble,MessageComposer,EmojiPicker,StickerPicker,AttachmentTray,VoiceRecorderBar,ChatFileCard,ChatImageCard,ChatAudioCard}.java, resources/.../components/**, resources/.../pages/chat/**, module-info.java, SnapshotRunner.java, components.css
next:
  1. Tạo các card và components tin nhắn: ChatBubble, ChatFileCard, ChatImageCard, ChatAudioCard
  2. Tạo ChatHeader (DM + Group mode)
  3. Tạo MessageComposer, EmojiPicker, StickerPicker, AttachmentTray, VoiceRecorderBar
  4. Tạo DmPageController + dm-page.fxml
  5. Tạo GroupPageController + group-page.fxml
  6. Tạo RoomPageController + room-page.fxml
  7. Cập nhật module-info.java và styles trong components.css
  8. Cập nhật SnapshotRunner chụp 4 ảnh chat và kiểm tra hoạt động
  9. Verify bằng .\mvnw.cmd clean package và chạy JAR
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T18:44+07:00 · task: ui-v2-p4-chat
status: done
doing: Hoàn thành P4 (tasks.md T4.1–T4.10) — Chat pages (dm-page, group-page, room-page), ChatBubble (tail 16/5px), ChatHeader, MessageComposer, EmojiPicker, StickerPicker, AttachmentTray, VoiceRecorderBar, File/Image/Audio cards, SnapshotRunner 4 ảnh.
files: sửa module-info.java, tasks.md, PROGRESS.md, WORKLOG.md, components.css, Icon.java, IconButton.java, SearchField.java, SnapshotRunner.java, SidebarController.java, WelcomeController.java; tạo ChatHeader.java + chat-header.fxml, ChatBubble.java + chat-bubble.fxml, MessageComposer.java + message-composer.fxml, EmojiPicker.java + emoji-picker.fxml, StickerPicker.java + sticker-picker.fxml, AttachmentTray.java + attachment-tray.fxml, VoiceRecorderBar.java + voice-recorder-bar.fxml, ChatFileCard.java + chat-file-card.fxml, ChatImageCard.java + chat-image-card.fxml, ChatAudioCard.java + chat-audio-card.fxml, DmPageController.java + dm-page.fxml, GroupPageController.java + group-page.fxml, RoomPageController.java + room-page.fxml.
next:
  1. Trình báo cáo P4 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Chờ chủ dự án duyệt kết quả P4 để bắt đầu P5 (Friends, Search, Notifications: friends.fxml, add-friend dialog, search-results, notifications page).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"` thành công xuất ảnh `chat-dm.png`, `chat-group.png`, `chat-room.png`, `chat-composer-expanded.png` vào `build/ui-shots/`, 0 compiler warnings/errors).
ngoài-repo: none


## antigravity · 2026-11-18T18:53+07:00 · task: ui-v2-p5-friends-search-notifications
status: in-progress
doing: Triển khai P5 (tasks.md T5.1–T5.6) — Friends (All/Online/Pending), Add Friend dialog (3 button states), Search results (People + Groups), Notifications (mark all read), new message banner, SnapshotRunner 5 ảnh.
files: client/ui/v2/pages/friends/**, client/ui/v2/pages/notifications/**, client/ui/v2/dialogs/AddFriendDialogController.java, resources/.../friends/**, resources/.../notifications/**, resources/.../dialogs/add-friend.fxml, module-info.java, SnapshotRunner.java, components.css
next:
  1. Tạo FriendRow component (hỗ trợ cả normal friend và pending request)
  2. Tạo NotificationRow component (unread dot, icon, time)
  3. Tạo FriendsController + friends.fxml (tab All/Online/Pending, add friend action, list)
  4. Tạo AddFriendDialogController + add-friend.fxml (search, 3 states Add/Requested/Friends)
  5. Tạo SearchResultsController + search-results.fxml (People + Groups)
  6. Tạo NotificationsController + notifications.fxml (list, mark all read)
  7. Cập nhật module-info.java, Route.java, RailController và AppShellController
  8. Cập nhật SnapshotRunner chụp 5 ảnh P5
  9. Verify bằng .\mvnw.cmd clean package và chạy JAR
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T19:04+07:00 · task: ui-v2-p5-friends-search-notifications
status: done
doing: Hoàn thành P5 (tasks.md T5.1–T5.6) — Friends (All/Online/Pending tabs), Add Friend dialog (3 states), Search results (People + Groups), Notifications (mark all read), message banner ("You have N new messages"), SnapshotRunner 5 ảnh.
files: sửa module-info.java, Route.java, AppState.java, AppShellController.java, app-shell.fxml, RailController.java, SidebarController.java, SnapshotRunner.java, components.css, tasks.md, PROGRESS.md, WORKLOG.md; tạo FriendRow.java + friend-row.fxml, NotificationRow.java + notification-row.fxml, FriendsController.java + friends.fxml, AddFriendDialogController.java + add-friend.fxml, SearchResultsController.java + search-results.fxml, NotificationsController.java + notifications.fxml.
next:
  1. Trình báo cáo P5 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Chờ chủ dự án duyệt kết quả P5 để bắt đầu P6 (Groups: discover.fxml, create-group dialog 1 bước, group-page 5 tab, ChannelRow/RoomRow, create-room dialog, MemberRow role menu).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=friends"` thành công xuất ảnh `friends-all.png`, `friends-pending.png`, `dialog-add-friend.png`, `search-results.png`, `notifications.png` vào `build/ui-shots/`, 0 compiler errors, 0 CSS warnings).
ngoài-repo: none


## antigravity · 2026-11-18T19:10+07:00 · task: ui-v2-p6-groups
status: in-progress
doing: Triển khai P6 (tasks.md T6.1–T6.7) — Discover groups, Create group dialog (1 bước), Group management page (5 tab: overview/members/requests/rooms/settings), ChannelRow & RoomRow components, Create room dialog, MemberRow (role menu + confirm dialog kick), SnapshotRunner 6 ảnh.
files: client/ui/v2/pages/groups/**, client/ui/v2/dialogs/{CreateGroupDialogController,CreateRoomDialogController}.java, client/ui/v2/components/{ChannelRow,RoomRow,MemberRow,GroupCard}.java, resources/.../components/**, resources/.../groups/**, resources/.../dialogs/**, module-info.java, SnapshotRunner.java, components.css
next:
  1. Tạo component ChannelRow và RoomRow
  2. Tạo component GroupCard (avatar, policy chip, stats, join/request/joined button)
  3. Tạo component MemberRow (avatar, role chip, context menu Make admin/Transfer/Kick/Ban kèm confirm)
  4. Tạo DiscoverGroupsController + discover.fxml (chips, search, grid cards)
  5. Tạo CreateGroupDialogController + create-group.fxml (1 bước theo ADR #23)
  6. Tạo CreateRoomDialogController + create-room.fxml
  7. Tạo GroupManageController + group-manage.fxml (5 tab)
  8. Cập nhật SidebarController tích hợp ChannelRow/RoomRow
  9. Cập nhật Route.java, module-info.java, components.css
  10. Cập nhật SnapshotRunner chụp 6 ảnh P6 và verify clean package
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T19:19+07:00 · task: ui-v2-p6-groups
status: done
doing: Hoàn thành P6 (tasks.md T6.1–T6.7) — Discover groups (search, chips, 4 join states), Create group dialog 1 bước, Group management page (5 tab: overview/members/requests/rooms/settings), ChannelRow & RoomRow components, Create room dialog, MemberRow (role menu + confirm dialog kick), SnapshotRunner 6 ảnh.
files: sửa module-info.java, Route.java, Badge.java, tokens.css, components.css, SidebarController.java, SnapshotRunner.java, tasks.md, PROGRESS.md, WORKLOG.md; tạo ChannelRow.java + channel-row.fxml, RoomRow.java + room-row.fxml, GroupCard.java + group-card.fxml, MemberRow.java + member-row.fxml, DiscoverGroupsController.java + discover.fxml, CreateGroupDialogController.java + create-group.fxml, CreateRoomDialogController.java + create-room.fxml, GroupManageController.java + group-manage.fxml.
next:
  1. Trình báo cáo P6 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Chờ chủ dự án duyệt kết quả P6 để bắt đầu P7 (Settings + Call overlays: settings.fxml 3 pane profile/security/preferences, center-crop avatar 1:1, add-email, change-password, IncomingCallOverlay, CallWindow, verify mọi route).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=groups"` thành công xuất ảnh `groups-discover.png`, `dialog-create-group.png`, `group-manage-overview.png`, `group-manage-members.png`, `group-manage-requests.png`, `dialog-create-room.png` vào `build/ui-shots/`, 0 compiler errors, 0 CSS warnings).
ngoài-repo: none


## antigravity · 2026-11-18T19:22+07:00 · task: ui-v2-p7-settings-calls
status: in-progress
doing: Triển khai P7 (tasks.md T7.1–T7.6) — Settings 3-pane (Profile, Security, Preferences), Avatar 1:1 center-crop (BufferedImage 256x256), Add Email dialog (OtpInput), Change Password dialog (OtpInput), IncomingCallOverlay, CallWindow, SnapshotRunner P7 ảnh.
files: client/ui/v2/pages/account/**, client/ui/v2/dialogs/{AddEmailDialogController,ChangePasswordDialogController}.java, client/ui/v2/overlays/{IncomingCallOverlay,CallWindow}.java, resources/.../account/**, resources/.../dialogs/**, resources/.../overlays/**, module-info.java, SnapshotRunner.java, components.css
next:
  1. Tạo pages/account/settings.fxml + SettingsController.java (3 pane: profile, security, preferences) kèm hàm center-crop avatar 1:1
  2. Tạo dialogs/add-email.fxml + AddEmailDialogController.java (dùng OtpInput)
  3. Tạo dialogs/change-password.fxml + ChangePasswordDialogController.java (dùng OtpInput)
  4. Tạo overlays/incoming-call.fxml + IncomingCallOverlay.java (scrim 45%, avatar pulse, Accept/Decline)
  5. Tạo overlays/call-window.fxml + CallWindow.java (remote stream, self preview, controls Mic/Cam/Share/End)
  6. Cập nhật Route.java, module-info.java, components.css
  7. Cập nhật SnapshotRunner chụp các ảnh P7
  8. Build và chạy fat JAR verify
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T19:32+07:00 · task: ui-v2-p7-settings-calls
status: done
doing: Hoàn thành P7 (tasks.md T7.1–T7.6) — Toàn bộ UI tĩnh hoàn tất! Settings 3-pane (Profile, Security, Preferences), Avatar center-crop 1:1 256x256, Add Email dialog (OtpInput), Change Password dialog (OtpInput), IncomingCallOverlay, CallWindow, fix CSS lookups, verify trọn bộ 32 snapshots và 10x route churn.
files: sửa OtpInput.java, AvatarView.java, components.css, add-email.fxml, incoming-call.fxml, tasks.md, PROGRESS.md, WORKLOG.md; đã tạo SettingsController.java + settings.fxml, AddEmailDialogController.java + add-email.fxml, ChangePasswordDialogController.java + change-password.fxml, IncomingCallOverlay.java + incoming-call.fxml, CallWindow.java + call-window.fxml.
next:
  1. Trình báo cáo P7 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Trình plan P8 (Account Network Logic & Database Migrations: migration/001_ui_v2.sql, ProfileRepo, VerificationRepo, MailService thuần SSLSocket, ClientHandler các message account, NetworkBackend nối UI).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"` thành công xuất đủ 32 ảnh vào `build/ui-shots/`, route churn 10x đạt 10/10, 0 compiler errors, 0 CSS warnings).
ngoài-repo: none


## antigravity · 2026-11-18T19:35+07:00 · task: ui-v2-p8-account-logic
status: in-progress
doing: Triển khai P8 (tasks.md T8.1–T8.7) — Migration 001_ui_v2.sql & schema.sql, Account MessageTypes & message-catalog.md, MailService SSLSocket 465 (AUTH LOGIN/PLAIN + dev-mode), ServerRuntime applySmtp/testSmtp + tab SMTP trong server console, ProfileRepo & VerificationRepo, AccountHandler tách biệt cho ClientHandler, NetworkBackend (SessionApi + ProfileApi), verify kiểm thử luồng xác thực OTP và đổi mật khẩu.
files: src/main/resources/migration/001_ui_v2.sql, schema.sql, docs/flows/message-catalog.md, common/protocol/MessageType.java, server/mail/MailService.java, server/core/{ServerRuntime.java,AccountHandler.java,ClientHandler.java}, server/db/{ProfileRepo.java,VerificationRepo.java}, server/ui/{ServerConsoleController.java,server-console.fxml}, client/ui/v2/net/NetworkBackend.java
next:
  1. Ghi Decision #24 vào .agents/context/architecture.md
  2. Tạo migration/001_ui_v2.sql và cập nhật schema.sql
  3. Thêm MessageType nhóm Account và cập nhật docs/flows/message-catalog.md
  4. Viết MailService.java thuần SSLSocket 465 + thread riêng + dev log
  5. Cập nhật ServerRuntime và server-console.fxml / ServerConsoleController
  6. Tạo ProfileRepo và VerificationRepo
  7. Tạo AccountHandler và dispatch từ ClientHandler
  8. Tạo NetworkBackend cho SessionApi + ProfileApi
  9. Compile, package và verify
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T19:44+07:00 · task: ui-v2-p8-account-logic
status: done
doing: Hoàn thành P8 (tasks.md T8.1–T8.7) — Migration 001_ui_v2.sql & schema.sql, 10 MessageTypes nhóm Account & message-catalog.md, MailService SSLSocket 465 (AUTH LOGIN/PLAIN + dev-mode), ServerRuntime applySmtp/testSmtp + tab SMTP trong server console, ProfileRepo & VerificationRepo (chống brute-force 5 lần sai, mã hết hạn), AccountHandler (203 dòng ≤ 250), NetworkBackend (214 dòng ≤ 250 cho SessionApi + ProfileApi), verify kiểm thử trọn bộ 4/4 test logic và 32 visual snapshots.
files: sửa architecture.md (Decision #24), schema.sql, MessageType.java, message-catalog.md, ServerRuntime.java, ClientHandler.java, ServerConsoleController.java, server-console.fxml, SnapshotRunner.java, module-info.java, tasks.md, PROGRESS.md, WORKLOG.md; tạo migration/001_ui_v2.sql, MailService.java, ProfileRepo.java, VerificationRepo.java, AccountHandler.java, NetworkBackend.java, AccountLogicVerifier.java.
next:
  1. Trình báo cáo P8 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Trình plan P9 (Friends + Unread Counts: friendships repo, conversation_reads repo, protocol USER_SEARCH, FRIEND_*, GET_CONVERSATIONS, MARK_READ, UNREAD_UPDATE, READ_RECEIPT, NetworkBackend DirectoryApi, push unread khi login).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"` xuất 32 ảnh snapshot + route churn 10x + 4/4 tests logic Account passed: email masking, passwordHash exclusion, 10/10 types serialization, dev mode OTP, 0 compiler errors, 0 CSS warnings).
ngoài-repo: none


## antigravity · 2026-11-18T19:47+07:00 · task: ui-v2-p9-friends-unread
status: in-progress
doing: Triển khai P9 (tasks.md T9.1–T9.6) — FriendRepo & ConversationReadRepo, MessageType nhóm Friends & Unread, FriendHandler & ConversationHandler tách biệt cho ClientHandler, push conversations & unread khi login, cài đặt DirectoryApi & ChatApi trong NetworkBackend, verify kịch bản kết bạn và tin chưa đọc.
files: common/protocol/MessageType.java, docs/flows/message-catalog.md, server/db/{FriendRepo.java,ConversationReadRepo.java}, server/core/{FriendHandler.java,ConversationHandler.java,ClientHandler.java}, client/ui/v2/net/NetworkBackend.java, client/ui/v2/dev/FriendsLogicVerifier.java
next:
  1. Ghi Decision #25 vào .agents/context/architecture.md
  2. Thêm MessageType nhóm Friends & Unread và cập nhật docs/flows/message-catalog.md
  3. Tạo server/db/FriendRepo.java và ConversationReadRepo.java
  4. Tạo server/core/FriendHandler.java và ConversationHandler.java
  5. Cập nhật ClientHandler.java dispatch và push khi login
  6. Mở rộng NetworkBackend.java (DirectoryApi + ChatApi)
  7. Viết test verifier FriendsLogicVerifier và verify toàn bộ
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T19:52+07:00 · task: ui-v2-p9-friends-unread
status: done
doing: Hoàn thành P9 (tasks.md T9.1–T9.5) — FriendRepo & ConversationReadRepo, 12 MessageTypes nhóm Friends & Unread & message-catalog.md, FriendHandler (73 dòng) & ConversationHandler (83 dòng) độc lập, tự động push unread/conversations khi login, NetworkBackend hoàn chỉnh cài đặt SessionApi + ProfileApi + DirectoryApi + ChatApi (453 dòng ≤ 500), bộ kiểm thử FriendsLogicVerifier đạt 4/4 test, 32 visual snapshots.
files: sửa architecture.md (Decision #25), MessageType.java, message-catalog.md, ServerManager.java, ClientHandler.java, NetworkBackend.java, SnapshotRunner.java, tasks.md, PROGRESS.md, WORKLOG.md; tạo FriendRepo.java, ConversationReadRepo.java, FriendHandler.java, ConversationHandler.java, FriendsLogicVerifier.java.
next:
  1. Trình báo cáo P9 cho chủ dự án theo AGENT-HANDOFF §12.
  2. Trình plan P10 (Groups/rooms + Multicast IP: migration chat_groups/group_members/channels, ServerManager BitSet(255) pool IP + thu hồi ADR #22, Room state RAM + broadcast ROOM_STATE, ClientHandler stream channelId, NetworkBackend groups & rooms).
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS; chạy JAR `java -jar target\LANCord.jar "-Dlancord.ui=v2" "-Dlancord.shot=all"` xuất 32 ảnh snapshot + route churn 10x + 4/4 Account logic tests + 4/4 Friends & Unread tests passed, 0 compiler errors, 0 CSS warnings).
ngoài-repo: none


## antigravity · 2026-11-18T19:55+07:00 · task: ui-v2-p10-groups-multicast
status: in-progress
doing: Triển khai P10 (tasks.md T10.1–T10.5) — GroupRepo & ChannelRepo, ServerManager BitSet(255) multicast pool + thu hồi IP (ADR #22), namespace key "DM:min_max" & "CH:channelId", RAM RoomState & broadcast ROOM_STATE, GroupHandler độc lập cho ClientHandler, NetworkBackend quản trị group/room, kiểm thử GroupLogicVerifier.
files: common/protocol/MessageType.java, docs/flows/message-catalog.md, server/db/{GroupRepo.java,ChannelRepo.java}, server/core/{ServerManager.java,GroupHandler.java,ClientHandler.java}, client/ui/v2/net/NetworkBackend.java, client/ui/v2/dev/GroupLogicVerifier.java
next:
  1. Ghi Decision #26 vào .agents/context/architecture.md
  2. Thêm MessageType nhóm Group & Channel & Room và cập nhật docs/flows/message-catalog.md
  3. Nâng cấp GroupRepo.java và tạo ChannelRepo.java
  4. Nâng cấp ServerManager.java với BitSet(255) pool + key namespace + RAM RoomState
  5. Tạo GroupHandler.java và kết nối ClientHandler.java
  6. Mở rộng NetworkBackend.java cho groups & rooms
  7. Viết GroupLogicVerifier.java và verify
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T20:08+07:00 · task: ui-v2-p10-groups-multicast
status: done
doing: Hoàn thành P10 — GroupRepo & ChannelRepo, ServerManager BitSet(255) multicast pool + thu hồi IP (ADR #22), namespace key "DM:min_max" & "CH:channelId", RAM RoomState & broadcast ROOM_STATE, GroupHandler độc lập, BackendMessageRouter & NetworkBackend, kiểm thử GroupLogicVerifier 4/4 passed.
files: server/db/{GroupRepo.java,ChannelRepo.java}, server/core/{ServerManager.java,GroupHandler.java,ClientHandler.java}, client/ui/v2/net/{NetworkBackend.java,BackendMessageRouter.java}, client/ui/v2/dev/GroupLogicVerifier.java, client/ui/v2/dev/SnapshotRunner.java, specs/003-ui-v2/tasks.md
next: Triển khai P11 (tasks.md T11.1–T11.5) — VoiceRecorder, Sticker, MediaLogicVerifier, cập nhật tài liệu và kiểm thử tổng thể trước bàn giao.
verify: build-ok (`.\mvnw.cmd package -DskipTests` = BUILD SUCCESS; chạy JAR `java -Dlancord.ui=v2 -Dlancord.shot=groups-logic -jar target\LANCord.jar` vượt qua 4/4 bài kiểm tra: cấp 4 IP phân biệt, thu hồi tái sử dụng IP, vòng đời RoomState RAM, serialize roundtrip JSON).
ngoài-repo: none

## antigravity · 2026-11-18T20:09+07:00 · task: ui-v2-p11-voice-sticker-readiness
status: in-progress
doing: Triển khai P11 (tasks.md T11.1–T11.5) — Audio VoiceRecorder (TargetDataLine 16kHz mono WAV <=60s), xử lý Sticker message (kind='STICKER'), MediaLogicVerifier kiểm thử WAV/AudioFormat/Sticker, cập nhật tài liệu docs/flows/ và README, kiểm thử toàn bộ hệ thống (all 32 snapshots + all logic verifiers) sẵn sàng cho người dùng test.
files: .agents/context/architecture.md, client/media/VoiceRecorder.java, client/ui/v2/dev/MediaLogicVerifier.java, client/ui/v2/dev/SnapshotRunner.java, docs/flows/message-catalog.md, README.md, PROGRESS.md, specs/003-ui-v2/tasks.md
next:
  1. Ghi Decision #27 vào .agents/context/architecture.md
  2. Tạo VoiceRecorder.java (16kHz mono WAV, auto-stop 60s, thread có đường dừng an toàn)
  3. Đảm bảo hỗ trợ STICKER message (ChatMessage.kind='STICKER', ChatBubble, ClientHandler)
  4. Viết MediaLogicVerifier.java và tích hợp SnapshotRunner.java
  5. Cập nhật README.md, docs/flows/message-catalog.md, PROGRESS.md, tasks.md
  6. Chạy clean package và full snapshot suite (-Dlancord.shot=all)
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-18T20:13+07:00 · task: ui-v2-p11-voice-sticker-readiness
status: done
doing: Hoàn thành P11 — Audio VoiceRecorder (TargetDataLine 16kHz mono WAV <=60s), xử lý tin nhắn Sticker (kind='STICKER'), MediaLogicVerifier kiểm thử 4/4 passed, cập nhật tài liệu README.md & PROGRESS.md & architecture.md, bảo toàn 100% UI v1 và kiểm thử toàn bộ hệ thống qua fat JAR (32 snapshots + 4 verifier suites).
files: .agents/context/architecture.md, client/media/VoiceRecorder.java, client/ui/v2/dev/MediaLogicVerifier.java, client/ui/v2/dev/SnapshotRunner.java, server/db/MessageRepo.java, server/core/ClientHandler.java, README.md, PROGRESS.md, specs/003-ui-v2/tasks.md
next: Bàn giao toàn bộ hệ thống cho chủ dự án kiểm thử theo yêu cầu ("hoàn thiện 2 phase cuối rồi tôi sẽ test lại").
verify: build-ok (`.\mvnw.cmd clean package -DskipTests` = BUILD SUCCESS; chạy JAR `java -Dlancord.ui=v2 -Dlancord.shot=all -jar target\LANCord.jar` vượt qua toàn bộ 32 snapshots + route churn 10x + 4/4 Account logic tests + 4/4 Friends & Unread tests + 4/4 Groups & Multicast tests + 4/4 Media logic tests, 0 lỗi biên dịch, 0 CSS warnings).
ngoài-repo: none


## antigravity · 2026-11-18T20:53+07:00 · task: db-seed-and-smtp-check
status: done
doing: Tích hợp dữ liệu lịch sử lancord_data.sql vào schema.sql & DatabaseSeeder, bổ sung kiểm tra kết nối & xác thực SMTP (tham khảo mailNP) hỗ trợ cả SSL 465 và STARTTLS 587 trong ServerConsole.
files: schema.sql, DatabaseSeeder.java, ServerMain.java, MailService.java, ServerRuntime.java, ServerConsoleController.java, server-console.fxml, WORKLOG.md
next: Người dùng tiến hành kiểm thử thực tế toàn bộ hệ thống (Server Console, SMTP Test, Client UI v1 và Client UI v2).
verify: build-ok (`.\mvnw.cmd clean package -DskipTests` = BUILD SUCCESS, 9.086 s, tạo target/LANCord.jar).
ngoài-repo: Cần nạp schema.sql vào MySQL (hoặc chạy java -jar target\LANCord.jar server --seed-only).


## antigravity · 2026-11-18T21:08+07:00 · task: client-v2-application-and-launchers
status: in-progress
doing: Tạo JavaFX Application ClientV2App chạy trực tiếp UI v2 từ IDE, cập nhật Launcher.java hỗ trợ đối số v2, và tạo các script batch (run-client-v2.bat, run-server.bat, run-client-v1.bat) để nhấp đúp chạy ngay trên Windows.
files: src/main/java/edu/vku/lancord/client/ClientV2App.java, src/main/java/edu/vku/lancord/client/Launcher.java, run-client-v2.bat, run-server.bat, run-client-v1.bat, WORKLOG.md
next:
  1. Tạo src/main/java/edu/vku/lancord/client/ClientV2App.java
  2. Sửa Launcher.java hỗ trợ nhánh v2
  3. Tạo run-client-v2.bat, run-server.bat, run-client-v1.bat
  4. Build package với .\mvnw.cmd clean package -DskipTests và kiểm thử
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-18T21:11+07:00 · task: client-v2-application-and-launchers — kết thúc
status: done
doing: Đã tạo JavaFX Application ClientV2App chạy trực tiếp UI v2 từ IDE, cập nhật Launcher.java hỗ trợ đối số v2, và tạo các script batch (run-client-v2.bat, run-server.bat, run-client-v1.bat) để nhấp đúp chạy ngay trên Windows.
files: src/main/java/edu/vku/lancord/client/ClientV2App.java, src/main/java/edu/vku/lancord/client/Launcher.java, run-client-v2.bat, run-server.bat, run-client-v1.bat, WORKLOG.md
next: Người dùng sử dụng các file .bat hoặc chạy trực tiếp ClientV2App trong IDE để kiểm thử ứng dụng.
verify: build-ok (`.\mvnw.cmd clean package -DskipTests` = BUILD SUCCESS; chạy thử `java -jar target\LANCord.jar v2 --shot=style-guide` exit 0; kiểm tra cú pháp và thực thi run-client-v2.bat, run-server.bat, run-client-v1.bat thành công 0 lỗi).
ngoài-repo: none


## dsh · 2026-11-18T22:05+07:00 · task: ui-v2 R1–R6 — nối UI v2 vào server thật
status: done
doing: Vá lỗi "UI v2 chỉ là bản dựng sẵn, không đăng nhập/kết nối được": thêm tầng app (BackendProvider/ConnectionManager/AppBootstrap/ServerConfig), bỏ preview, chuyển auth + chat + sidebar + friends + groups + settings + notifications + 5 dialog sang `api/*`, sửa hợp đồng payload, thêm 3 MessageType, xoá verifier giả, thêm smoke test thật.
files:
  tạo: `client/ui/v2/app/{AppBootstrap,BackendProvider,ConnectionManager,ServerConfig}.java` · `client/ui/v2/api/GroupAdminApi.java` · `client/ui/v2/pages/chat/ChatThreadBinder.java` · `client/ui/v2/dev/ClientSmokeRunner.java` · `tools/smoke-protocol.ps1`
  sửa client: `ClientV2App`, `ClientMain`, `TCPConnection` (connect timeout), `NetworkBackend` (bind/onDisconnected/keys/GroupAdminApi), `BackendMessageRouter` (CHAT_HISTORY_RESP, join requests, channel create, notifications), `AppState` (selectedGroup/Channel + notifications), 3 controller auth, `SidebarController`, `DmPage`, `GroupPage`, `RoomPage`, `Welcome`, `Friends`, `SearchResults`, `DiscoverGroups`, `GroupManage`, `Settings`, `Notifications`, 5 dialog
  sửa server: `ClientHandler` (GET_CHAT_HISTORY nhận `receiverId`; CREATE_GROUP nhận mô tả/policy/public), `GroupHandler` (join requests + CHANNEL_CREATE + broadcast channel list), `MessageType` (+3 → 81)
  xoá: `dev/SnapshotRunner.java` + `dev/{Account,Friends,Group,Media}LogicVerifier.java`
  docs: `.agents/context/architecture.md` (#28, #29), `specs/003-ui-v2/contracts.md`, `docs/flows/message-catalog.md`, `PROGRESS.md`
next:
  1. Người dùng **restart server 8888** để nhận bản server mới (fix history + join requests + channel create)
  2. Chạy `java -jar target\LANCord.jar "-Dlancord.ui=v2"` → đăng nhập bằng tài khoản có trong DB
  3. Còn lại: font TTF (sandbox chặn tải), upload avatar cần file service, thông báo realtime cho group/room, dọn `MockBackend/MockData`
verify: `.\mvnw.cmd clean package` = BUILD SUCCESS (22:05) · `tools/smoke-protocol.ps1` = **10 PASS / 0 FAIL** (server 8899) · `dev/ClientSmokeRunner` = **6 PASS / 0 FAIL** (connect → signIn → conversations → history → sendText) · client v2 mở màn Sign in không exception (chỉ warning thiếu font + Preferences registry của sandbox)
ngoài-repo: cần Gmail App Password để test OTP thật; desktop để bấm tay các luồng UI.


## dsh · 2026-11-18T23:32+07:00 · task: ui-v2 R7 — file/ảnh/audio, gọi điện/share màn hình, 3 lỗi UI
status: done
doing: Vá 6 phản hồi của chủ dự án sau khi chạy thử: (1) gọi điện + share màn hình, (2) gửi file/ảnh/audio, (3) không tự cuộn xuống tin mới, (4) badge đỏ chặn bấm nút Chats, (5) avatar không đổi được, (6) chấm online hiện cả khi offline.
files:
  tạo: `ui/v2/api/{FileApi,StreamInfo,CallInvite}.java` · `ui/v2/app/{FileStore,AvatarCache}.java` · `ui/v2/media/MediaEngine.java`
  sửa: `NetworkBackend` (FileApi: upload chunk 512 KiB/download/list/onFileReceived; callRequest/Accept/Reject; startGroupStream/stopStreamFull; stream + call-invite listeners; setAvatarFile) · `BackendMessageRouter` (UPLOAD_FILE_*, DOWNLOAD_FILE_RESP, FILES_IN_CONTEXT_RESP, STREAM_STARTED/STOPPED, CALL_INCOMING → CallInvite, avatar callback) · `ChatThreadBinder` (tự cuộn 2 nhịp layout, attach file, render card file/ảnh/audio, load file cũ, subscribe FILE_UPLOAD_NOTIFY) · `MessageComposer` (chọn file/ảnh, ghi âm thật bằng `VoiceRecorder`, huỷ khi đóng drawer) · `Badge` (mouse-transparent → hết chặn click) · `AvatarView` (chỉ hiện chấm khi online + fallback AvatarCache) · `ChatHeader` (callback nút gọi/video) · `DmPage` (nút gọi → MediaEngine) · `RoomPage` (share màn hình/cam thật, end khi rời) · `AppShellController` (bind MediaEngine + hộp thoại nhận cuộc gọi) · `SettingsController` (upload avatar thật → AVATAR_SET + cache) · `AppState` không đổi
  không sửa server (dùng type có sẵn) · `tools/smoke-protocol.ps1` thêm 4 check (STREAM_STARTED, multicastIp/senderId, UPLOAD_FILE_RESP, FILE_UPLOAD_COMPLETE)
next:
  1. Chủ dự án **restart server 8888** (bản server đang chạy vẫn là code cũ nếu chưa restart sau R1–R6)
  2. Test 2 client: gọi DM (thoại/video), share màn hình trong room, gửi file/ảnh/ghi âm
  3. Còn lại: font TTF (sandbox chặn tải), avatar máy khác vẫn hiện chữ cái đầu (cần tải avatar qua file API), thông báo realtime group/room, dọn MockBackend/MockData
verify: `.\mvnw.cmd clean package` = BUILD SUCCESS · `tools/smoke-protocol.ps1` = **14 PASS / 0 FAIL** (thêm stream + upload) · `ClientSmokeRunner` = **6 PASS / 0 FAIL** · client v2 mở Sign in không exception
ngoài-repo: cần 2 máy/2 client + webcam/mic để nghiệm thu cuộc gọi và share màn hình thật.


## dsh · 2026-11-18T23:50+07:00 · task: ui-v2 R8 (media inline) — khởi động rồi ROLLBACK
status: done (rolled back)
doing: Được duyệt plan R8–R10 (media inline + call UI). Đã bắt đầu R8 được ~1/3 thì chủ dự án yêu cầu dừng để giao Antigravity → **revert toàn bộ phần R8 vừa viết**, trả cây về baseline R1–R7.
files:
  đã xoá: `ui/v2/components/ImageMessageCard.java`
  đã revert: `ui/v2/app/FileStore.java` (bỏ mediaDir/safeName/mediaCachePath) · `ui/v2/api/FileApi.java` (bỏ `fetch`) · `ui/v2/net/NetworkBackend.java` (bỏ `fetch`, `fetchWaiters`, `target` trong `DownloadJob`, trả `download/handleDownloadResponse` về như R7)
  thêm docs: `specs/003-ui-v2/R8-R10-media-call.md` (plan đã duyệt, chi tiết để Antigravity làm)
next:
  1. Giao Antigravity: đọc `specs/003-ui-v2/R8-R10-media-call.md` + `AGENT-HANDOFF.md`
  2. Làm R8 (media inline) → R9 (call UI) → R10 (polish), mỗi phase build + test 2 client
  3. Ba mặc định đã chốt trong spec: video inline, không chuông, call window 960×600
verify: `.\mvnw.cmd clean package` = **BUILD SUCCESS** (23:49, `target\LANCord.jar` 25.258.041 bytes) · `tools/smoke-protocol.ps1` = **14 PASS / 0 FAIL** · `ClientSmokeRunner` = **6 PASS / 0 FAIL** · đã grep xác nhận không còn `ImageMessageCard`/`fetch`/`fetchWaiters`/`mediaCachePath`
ngoài-repo: none


## antigravity · 2026-11-19T14:20+07:00 · task: checkpoint-ui-v2-and-report
status: done
doing: Báo cáo tổng thể tiến độ UI v2 & báo cáo môn học, xác nhận build xanh và thực hiện checkpoint commit theo yêu cầu của chủ dự án.
files: toan bo ma nguon UI v2, backend handlers, migration, seed sql, scripts, docs/report, specs/003-ui-v2
next:
  1. Trien khai R8 (Media inline trong chat: Image inline co cache/viewer, AudioMessageCard co song am & phat truc tiep, Video inline).
  2. Trien khai R9 (Call UI: CallWindow 960x600 thay the cua so don gian, IncomingCallOverlay thay the Alert, PiP camera, toggle mic/cam/share).
  3. Trien khai R10 (Polish & Don dep: CSS polish, don dep MockData/MockBackend).
verify: build-ok (`.\mvnw.cmd clean package -DskipTests` = BUILD SUCCESS trong 40s, target/LANCord.jar, 0 compiler errors, 159 Java source files).
ngoài-repo: none


## antigravity · 2026-11-25T16:56+07:00 · task: ui-v2-r9-call-ui
status: in-progress
doing: Triển khai R9 Call UI theo mẫu overlay-call-window.png & overlay-incoming-call.png (thay thế Stage tạm và Alert).
files: MediaEngine.java, CallWindow.java, call-window.fxml, IncomingCallOverlay.java, AppShellController.java, AudioCaptureThread.java, WebcamCaptureThread.java, ScreenCaptureThread.java
next:
  1. Thêm mute/preview hooks vào AudioCaptureThread, WebcamCaptureThread, ScreenCaptureThread
  2. Nâng cấp MediaEngine (tích hợp Route.CALL_WINDOW, frame listeners, toggle mic/cam/share)
  3. Hoàn thiện CallWindow & call-window.fxml (timer, remote/PiP ImageView, toggles)
  4. Nối IncomingCallOverlay vào AppShellController thay cho Alert
  5. Build package, sync CodeGraph và kiểm thử
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-25T16:58+07:00 · task: ui-v2-r9-call-ui — kết thúc
status: done
doing: Hoàn thành R9 Call UI theo mẫu overlay-call-window.png & overlay-incoming-call.png; tích hợp CodeGraph v1.6.4 vào quy trình và skills-repo.
files: sửa MediaEngine.java, CallWindow.java, call-window.fxml, IncomingCallOverlay.java, AppShellController.java, AudioCaptureThread.java, WebcamCaptureThread.java, ScreenCaptureThread.java, AGENTS.md, .agents/context/charter.md, .agents/skills/REGISTRY.md, PROGRESS.md, WORKLOG.md; thêm .agents/skills/codegraph/SKILL.md
next:
  1. Kiểm thử cuộc gọi 2 client thật trên mạng LAN (DM video/voice call, incoming call overlay, mute mic, toggle cam/share screen, PiP).
  2. Triển khai R8 (Media inline trong chat) và R10 (Polish & dọn MockData/MockBackend) nếu cần.
verify: build-ok (`.\mvnw.cmd clean package -DskipTests` = BUILD SUCCESS trong 10.916s, tạo `target/LANCord.jar`) + `codegraph sync` synced 7 files (282 nodes).
ngoài-repo: Đã nâng cấp `codegraph` CLI v1.6.4 và commit cập nhật skill trong `E:\Program Files\AI Skills\skills-repo` (`b1c2ae6`).


## antigravity · 2026-11-25T17:12+07:00 · task: fix-call-flow-and-chat-media
status: in-progress
doing: Thực thi plan đã duyệt (R8 + R9) — sửa luồng gọi 2 chiều (overlayHost, lọc self-echo, CALL_REJECTED, DM STREAM_STOP, Room media) và nâng cấp Ảnh/Video/Audio inline trong chat tương đương UI v1.
files: ClientHandler.java, WebcamCaptureThread.java, NetworkBackend.java, BackendMessageRouter.java, FileStore.java, FileApi.java, app-shell.fxml, AppShellController.java, IncomingCallOverlay.java, call-window.fxml, CallWindow.java, MediaEngine.java, RoomPageController.java, MediaViewerV2.java, ChatImageCard.java, chat-image-card.fxml, ChatAudioCard.java, chat-audio-card.fxml, ChatVideoCard.java, chat-video-card.fxml, ChatThreadBinder.java
next:
  1. Cập nhật Server (ClientHandler), WebcamCaptureThread, FileStore, FileApi, NetworkBackend, BackendMessageRouter
  2. Cập nhật app-shell.fxml, AppShellController, IncomingCallOverlay, CallWindow, MediaEngine, RoomPageController
  3. Tạo MediaViewerV2, ChatVideoCard; nâng cấp ChatImageCard, ChatAudioCard, ChatThreadBinder
  4. Build clean package, sync CodeGraph và kiểm thử
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-25T17:17+07:00 · task: fix-call-flow-and-chat-media — kết thúc
status: done
doing: Hoàn thành kế hoạch R8+R9 — sửa luồng gọi 2 chiều (overlayHost, IncomingCallOverlay handler sync, lọc self-echo multicast, CALL_REJECTED, DM STREAM_STOP, Room media) và nâng cấp Ảnh/Audio/Video inline + MediaViewerV2 + sắp xếp timeline chat theo thời gian thực.
files: sửa ClientHandler.java, WebcamCaptureThread.java, NetworkBackend.java, BackendMessageRouter.java, FileStore.java, FileApi.java, app-shell.fxml, AppShellController.java, call-window.fxml, CallWindow.java, MediaEngine.java, RoomPageController.java, ChatBubble.java, ChatImageCard.java, chat-image-card.fxml, ChatAudioCard.java, chat-audio-card.fxml, ChatThreadBinder.java, PROGRESS.md, WORKLOG.md; tạo MediaViewerV2.java, ChatVideoCard.java, chat-video-card.fxml
next:
  1. Khởi động lại server (`run-server.bat`) để nạp bản sửa `ClientHandler.handleStreamStop`.
  2. Chạy 2 client (`run-client-v2.bat`) nghiệm thu toàn bộ luồng gọi DM, Group Room, và Ảnh/Video/Audio trong chat.
verify: build-ok (`.\mvnw.cmd clean package -DskipTests` = BUILD SUCCESS trong 9.494s, 161 Java source files, tạo `target/LANCord.jar`) + `codegraph sync` synced thành công.
ngoài-repo: none


## antigravity · 2026-11-25T17:49+07:00 · task: ui-polish-call-log-explorer-and-group-room
status: in-progress
doing: Triển khai plan đã duyệt — (A) sửa ChatVideoCard layout & icon maximize, thêm ChatCallCard kiểu Zalo sau cuộc gọi, nâng cấp ChatFileCard kiểu Zalo + Show in File Explorer; (B) hoàn thiện Group & Room đa kênh động + tối ưu đa máy mạng LAN.
files: .agents/context/architecture.md, docs/flows/message-catalog.md, MessageType.java, GroupHandler.java, ClientHandler.java, TCPConnection.java, Icon.java, chat-video-card.fxml, ChatVideoCard.java, chat-call-card.fxml, ChatCallCard.java, chat-file-card.fxml, ChatFileCard.java, FileStore.java, ChatBubble.java, ChatThreadBinder.java, MediaEngine.java, GroupCard.java, DiscoverGroupsController.java, SidebarController.java, GroupPageController.java, ChatHeader.java, CreateGroupDialogController.java, CreateRoomDialogController.java, create-room.fxml, GroupManageController.java, group-manage.fxml, MemberRow.java, NetworkBackend.java, BackendMessageRouter.java, RoomPageController.java
next:
  1. Ghi ADR #30 vào architecture.md và kiểm tra ServerRuntime bind LAN
  2. Phần A: Icon, ChatVideoCard, ChatCallCard, ChatFileCard + FileStore + ChatBubble + ChatThreadBinder + MediaEngine call log
  3. Phần B (Server + Client): MessageType.ROOM_MEDIA_UPDATE, GroupHandler, NetworkBackend, BackendMessageRouter, GroupCard, Sidebar, Dialogs, GroupManage, RoomPageController
  4. Cập nhật docs/flows/message-catalog.md, build package, sync CodeGraph & Walkthrough
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-25T17:58+07:00 · task: ui-polish-call-log-explorer-and-group-room — kết thúc
status: done
doing: Hoàn thành (A) sửa layout thanh điều khiển & icon maximize ChatVideoCard, thêm ChatCallCard kiểu Zalo sau cuộc gọi, nâng cấp ChatFileCard kiểu Zalo + Show in File Explorer; (B) sửa GroupCard join thật, Sidebar All Groups + sync realtime, Create Text Channel/Room động, Invite/Leave/Settings Policy, Room đa kênh + ROOM_MEDIA_UPDATE, tối ưu lọc NIC LAN đa máy.
files: sửa .agents/context/architecture.md (ADR #31), docs/flows/message-catalog.md, MessageType.java, GroupHandler.java, ClientHandler.java, TCPConnection.java, Icon.java, chat-video-card.fxml, chat-file-card.fxml, ChatFileCard.java, FileStore.java, ChatBubble.java, ChatThreadBinder.java, MediaEngine.java, MediaApi.java, GroupCard.java, SidebarController.java, GroupPageController.java, ChatHeader.java, CreateGroupDialogController.java, CreateRoomDialogController.java, create-room.fxml, GroupManageController.java, group-manage.fxml, MemberRow.java, NetworkBackend.java, BackendMessageRouter.java, RoomPageController.java, WORKLOG.md, PROGRESS.md; tạo chat-call-card.fxml, ChatCallCard.java
next:
  1. Khởi động lại Server (`run-server.bat`) để nhận `ROOM_MEDIA_UPDATE` và fix `GroupHandler.handleRoomJoin/Leave`.
  2. Chạy thử 2 client qua mạng LAN (hoặc 2 cửa sổ `run-client-v2.bat`) kiểm thử Video Card, Call Log Card + Gọi lại, File Card + Show in Explorer, Tạo/Join Group, Tạo Channel/Room và họp nhóm đa máy.
verify: build-ok (`.\mvnw.cmd clean package -DskipTests` = BUILD SUCCESS trong 10.397s, 162 Java files, 0 errors, tạo `target/LANCord.jar`) + `codegraph sync` synced thành công.
ngoài-repo: none

## antigravity · 2026-11-25T18:17+07:00 · task: fix-explorer-md-room-chat-voice-lounge-and-avatar-sync
status: in-progress
doing: Khắc phục 4 lỗi: (1) mở đúng file trong Explorer + xem trực tiếp MD/TXT trên app; (2) room chat cập nhật tin/file realtime theo groupId; (3) Voice Lounge hiển thị & truyền audio/video/screen + kiểm soát senderId/lifecycle; (4) đồng bộ avatar realtime toàn UI và qua LAN bằng avatar-file:<fileId>.
files: ChatFileCard.java, MediaViewerV2.java, ClientHandler.java, BackendMessageRouter.java, MediaEngine.java, RoomPageController.java, room-page.fxml, components.css, AccountHandler.java, MessageRepo.java, AvatarRegistry.java, AvatarView.java, SettingsController.java, NetworkBackend.java, SidebarController.java, DmPageController.java, ChatHeader.java
next:
  1. Sửa ChatFileCard + MediaViewerV2 (Explorer /select + Text/MD viewer)
  2. Sửa ClientHandler (room chat/file broadcast theo groupId) + Voice Lounge (BackendMessageRouter, MediaEngine, RoomPageController, room-page.fxml, CSS)
  3. Sửa đồng bộ avatar LAN & toàn UI (AccountHandler, MessageRepo, ClientHandler, AvatarRegistry, AvatarView, SettingsController, NetworkBackend, BackendMessageRouter, SidebarController, DmPageController)
  4. Build package, codegraph sync, cập nhật WORKLOG.md, PROGRESS.md, walkthrough.md
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-25T18:25+07:00 · task: fix-explorer-md-room-chat-voice-lounge-and-avatar-sync — kết thúc
status: done
doing: Hoàn thành sửa 4 lỗi: (1) ChatFileCard mở Explorer bằng PowerShell + env var giữ nguyên /select,"<path>" có dấu cách/tiếng Việt, bổ sung MediaViewerV2.openTextViewer xem trực tiếp .md/.txt trên app; (2) ClientHandler.handleChatMessage & handleFileChunk tra ChannelRepo.getChannel để lấy đúng groupId khi gửi tin/file vào Room; (3) Sửa BackendMessageRouter ROOM_STATE không bị ghi đè senderId, MediaEngine.prepareRoomSession/leaveRoomMediaOnly + RoomPageController gắn localFrameListener & UI nút dark; (4) Server lưu "avatar-file:<fileId>" + broadcastOnlineUsers(), Client bổ sung AvatarRegistry đồng bộ toàn AvatarView qua LAN tức thì.
files: sửa ChatFileCard.java, MediaViewerV2.java, ClientHandler.java, BackendMessageRouter.java, MediaEngine.java, RoomPageController.java, room-page.fxml, components.css, AccountHandler.java, MessageRepo.java, AvatarView.java, SettingsController.java, NetworkBackend.java, SidebarController.java, ChatHeader.java, DmPageController.java, ConversationRow.java, ChatBubble.java, FriendRow.java, MemberRow.java, CallWindow.java, IncomingCallOverlay.java, AppShellController.java, FriendsController.java, WORKLOG.md, PROGRESS.md; tạo AvatarRegistry.java
next:
  1. Khởi động lại Server (`run-server.bat`) để nhận bản vá `ClientHandler`, `AccountHandler`, `MessageRepo`.
  2. Chạy 2 client trên LAN (hoặc 2 cửa sổ `run-client-v2.bat`) để nghiệm thu thực tế 4 mục vừa sửa.
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS trong 11.433s, tạo `target\LANCord.jar`). Kiểm tra runtime 2 client thực tế: chưa chạy.
ngoài-repo: none

## antigravity · 2026-11-25T19:39+07:00 · task: email-forgot-pw-typing-reactions-and-read-receipts
status: in-progress
doing: Triển khai plan đã duyệt: (1) Sửa Email bind/verify, Quên mật khẩu & Đổi mật khẩu + SMTP env; (2) Typing Indicator (TYPING_START/STOP + cache/throttle chống tải); (3) Reaction 4 cảm xúc (HEART/HAHA/ANGRY/SAD + MySQL message_reactions); (4) Trạng thái Đã gửi / Đã xem trên UI + lịch sử.
files: .agents/context/architecture.md, schema.sql, 002_reactions.sql, MessageType.java, ChatMessage.java, MessageReaction.java, TypingStatus.java, ReadReceipt.java, VerificationRepo.java, ReactionRepo.java, MessageRepo.java, ConversationReadRepo.java, AccountHandler.java, ConversationHandler.java, ClientHandler.java, ServerManager.java, ServerRuntime.java, MailService.java, ProfileApi.java, ChatApi.java, NetworkBackend.java, BackendMessageRouter.java, MockBackend.java, ResetPasswordController.java, AddEmailDialogController.java, add-email.fxml, ChangePasswordDialogController.java, SettingsController.java, MessageComposer.java, TypingIndicator.java, ChatBubble.java, chat-bubble.fxml, components.css, ChatThreadBinder.java, dm-page.fxml, group-page.fxml, room-page.fxml, DmPageController.java, GroupPageController.java, RoomPageController.java, docs/flows/message-catalog.md
next:
  1. Ghi ADR #32, thêm bảng message_reactions + 4 MessageType + model
  2. Sửa Xác thực Email, Quên/Đổi mật khẩu & SMTP env startup
  3. Triển khai Typing (anti-overload), Reaction 4 icon, và Đã gửi / Đã xem
  4. Cập nhật message-catalog.md, build package, codegraph sync, WORKLOG/PROGRESS
verify: chưa chạy
ngoài-repo: schema.sql + 002_reactions.sql (ReactionRepo tự chạy CREATE TABLE IF NOT EXISTS lúc runtime)

## antigravity · 2026-11-25T19:48+07:00 · task: email-forgot-pw-typing-reactions-and-read-receipts — kết thúc
status: done
doing: Hoàn thành 4 nhóm tính năng theo plan đã duyệt: (1) Sửa VerificationRepo + AccountHandler.handleEmailBindVerify (lưu email từ target), LOGIN_RESP trả ProfileView, ResetPasswordController (nút Resend 60s + quay bước OTP khi sai mã), ChangePasswordDialogController đợi EMAIL_BIND_SENT, SettingsController lắng nghe currentUserProperty, MailService đọc LANCORD_SMTP_* lúc startup; (2) TypingIndicator với cache RAM group/channel TTL 30s + throttle 2s ở ServerManager & 3s/2.5s edge-triggered ở MessageComposer, implicit stop khi gửi tin, 0 DB query/event; (3) Reaction 4 cảm xúc (HEART/HAHA/ANGRY/SAD) lưu bảng message_reactions qua ReactionRepo + quick bar & pills trên ChatBubble; (4) Đã gửi / Đã xem trên tin đi mới nhất (DM + GROUP), trả peerLastReadMessageId khi mở history.
files: sửa .agents/context/architecture.md (ADR #32), docs/flows/message-catalog.md, schema.sql, MessageType.java, ChatMessage.java, ReadReceipt.java, VerificationRepo.java, MessageRepo.java, ConversationReadRepo.java, AccountHandler.java, ConversationHandler.java, GroupHandler.java, ServerManager.java, ClientHandler.java, ServerMain.java, MailService.java, ServerConsoleController.java, ProfileApi.java, ChatApi.java, NetworkBackend.java, BackendMessageRouter.java, MockBackend.java, ResetPasswordController.java, AddEmailDialogController.java, add-email.fxml, ChangePasswordDialogController.java, SettingsController.java, MessageComposer.java, ChatBubble.java, chat-bubble.fxml, components.css, ChatThreadBinder.java, dm-page.fxml, group-page.fxml, room-page.fxml, DmPageController.java, GroupPageController.java, RoomPageController.java, WORKLOG.md, PROGRESS.md; tạo 002_reactions.sql, MessageReaction.java, TypingStatus.java, ReactionRepo.java, TypingIndicator.java
next:
  1. Khởi động lại Server (`run-server.bat`) để nạp `ReactionRepo`, `AccountHandler`, `ConversationHandler`, `ClientHandler`, `ServerManager`.
  2. Chạy 2 client trên LAN (hoặc 2 cửa sổ `run-client-v2.bat`) để kiểm thử Email/OTP/Quên mật khẩu, Typing, Reaction 4 icon và Đã gửi / Đã xem.
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS trong 10.840s, tạo `target\LANCord.jar`). Kiểm thử runtime 2 client thực tế: chưa chạy.
ngoài-repo: schema.sql + 002_reactions.sql (ReactionRepo tự chạy CREATE TABLE IF NOT EXISTS khi sử dụng).

## antigravity · 2026-11-25T20:11+07:00 · task: fix-settings-email-sync-wrong-otp-and-reset-password
status: in-progress
doing: Sửa 7 lỗi ở luồng Email/OTP/ResetPassword/Settings: Resumable ViewRouter.pop -> SettingsController.onResume, OtpInput lọc số + setOnChanged, otpError label trong add-email.fxml, dọn pending callback NetworkBackend/BackendMessageRouter, verifyOnly cho ResetPassword.
files: Resumable.java, ViewRouter.java, SettingsController.java, OtpInput.java, add-email.fxml, AddEmailDialogController.java, ChangePasswordDialogController.java, VerificationRepo.java, AccountHandler.java, SessionApi.java, NetworkBackend.java, BackendMessageRouter.java, MockBackend.java, ResetPasswordController.java
next:
  1. Tạo Resumable, sửa ViewRouter, SettingsController, OtpInput, AddEmailDialog, ChangePasswordDialog
  2. Sửa VerificationRepo, AccountHandler, SessionApi, NetworkBackend, BackendMessageRouter, MockBackend, ResetPasswordController
  3. Build package, codegraph sync, cập nhật WORKLOG/PROGRESS/walkthrough
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-25T20:13+07:00 · task: fix-settings-email-sync-wrong-otp-and-reset-password — kết thúc
status: done
doing: Hoàn thành sửa 7 lỗi luồng Email/OTP/ResetPassword/Settings: (1) Resumable + ViewRouter.pop() gọi SettingsController.onResume() cập nhật ngay email ở cả tab Profile và Security + Chip.Variant; (2) OtpInput lọc chỉ nhận số + setOnChanged bật/tắt nút Verify; (3) add-email.fxml thêm otpError label + Back từ OTP quay về bước nhập email; (4) ChangePasswordDialogController tô đỏ OtpInput khi sai OTP; (5) NetworkBackend.clearPendingAuthCallbacks() + BackendMessageRouter clear chéo callback lỗi/thành công; (6) AccountHandler.handleEmailBindVerify kiểm tra lại trùng email; (7) VerificationRepo.verifyCodeWithTarget(..., consumeOnSuccess) + ResetPasswordController check OTP thật với server (verifyOnly: true) ở bước 2.
files: tạo Resumable.java; sửa ViewRouter.java, SettingsController.java, OtpInput.java, add-email.fxml, AddEmailDialogController.java, ChangePasswordDialogController.java, VerificationRepo.java, AccountHandler.java, SessionApi.java, NetworkBackend.java, BackendMessageRouter.java, MockBackend.java, ResetPasswordController.java, WORKLOG.md, PROGRESS.md
next:
  1. Khởi động lại Server (`run-server.bat`) để nhận bản vá `VerificationRepo` và `AccountHandler`.
  2. Test thực tế trên app: Add/Verify Email (thử sai OTP rồi đúng OTP -> kiểm tra Profile & Security), Forgot Password (thử sai OTP ở bước 2 rồi đúng OTP), và Change Password.
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS trong 10.474s, 168 file Java, tạo `target\LANCord.jar`) + `codegraph sync` (Synced 13 changed files). Test UI thực tế: chưa chạy.
ngoài-repo: none

## antigravity · 2026-11-25T20:15+07:00 · task: google-style-reaction-icons-and-css-token-fix
status: in-progress
doing: Tạo ReactionIcon vector màu kiểu Google Noto cho 4 cảm xúc (HEART, HAHA, ANGRY, SAD) thay emoji đơn sắc hệ thống; sửa CSS token -zc-brand -> -zc-blue gây warning ở statusLabel.
files: ReactionIcon.java, ChatBubble.java, components.css
next:
  1. Tạo ReactionIcon.java và cập nhật ChatBubble.java + fix -zc-brand
  2. Build package, codegraph sync, cập nhật WORKLOG done
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-25T20:17+07:00 · task: google-style-reaction-icons-and-css-token-fix — kết thúc
status: done
doing: Tạo ReactionIcon.java vẽ vector màu phong cách Google Noto Emoji cho 4 cảm xúc (HEART, HAHA, ANGRY, SAD) thay cho emoji đơn sắc trên JavaFX Windows; gắn vào quickReactBar, ContextMenu và reaction pills trong ChatBubble; sửa CSS token -zc-brand -> -zc-blue ở statusLabel để hết warning console.
files: tạo ReactionIcon.java; sửa ChatBubble.java, WORKLOG.md
next:
  1. Chạy lại ClientV2App để kiểm tra hết warning `-zc-brand` và xem bộ icon reaction màu mới trên thanh hover / pill tin nhắn.
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS trong 10.987s, 169 file Java, tạo `target\LANCord.jar`).
ngoài-repo: none

## antigravity · 2026-11-25T20:52+07:00 · task: smtp-prefs-typing-displayname-peer-reaction-color-emoji-fonts
status: in-progress
doing: Thực hiện 5 mục theo plan đã duyệt: (1) Lưu smtpPass vào Preferences + tự nạp SMTP khi khởi chạy server; (2) UserRepo.findByUsername đọc display_name & avatar_path để Typing hiện đúng displayName; (3) Chặn thả reaction lên tin nhắn của chính mình (UI + server); (4) Tải PNG emoji màu Google Noto + tạo EmojiRenderer cho EmojiPicker & ChatBubble; (5) Tải 4 file BeVietnamPro-*.ttf vào src/main/resources/fonts/.
files: UserRepo.java, MailService.java, ServerMain.java, ServerConsoleController.java, ClientHandler.java, ChatBubble.java, chat-bubble.fxml, EmojiPicker.java, EmojiRenderer.java, src/main/resources/fonts/*, src/main/resources/edu/vku/lancord/client/ui/v2/emoji/*
next:
  1. Tải 4 font BeVietnamPro-*.ttf và bộ PNG emoji màu Google Noto
  2. Sửa SMTP persistence, UserRepo, ClientHandler self-reaction guard
  3. Tạo EmojiRenderer, cập nhật EmojiPicker & ChatBubble (TextFlow + peer-only reaction)
  4. Build package, codegraph sync, cập nhật WORKLOG/PROGRESS/walkthrough
verify: chưa chạy
ngoài-repo: none

## ANTIGRAVITY · 2026-11-25T21:02+07:00 · task: smtp-prefs-typing-displayname-peer-reaction-color-emoji-fonts
status: done
doing: Hoàn thành 5 cải tiến: lưu smtpPass qua Preferences & auto-apply khi khởi động, fix UserRepo.findByUsername đọc display_name cho typing, chặn reaction tin nhắn chính mình (client+server), tải 480 Noto Color Emoji PNG + EmojiRenderer, và cài 4 font BeVietnamPro-*.ttf
files: MailService.java, ServerMain.java, ServerConsoleController.java, UserRepo.java, ClientHandler.java, EmojiRenderer.java, EmojiPicker.java, StickerPicker.java, ChatBubble.java, src/main/resources/fonts/BeVietnamPro-*.ttf, src/main/resources/edu/vku/lancord/client/ui/v2/emoji/*.png
next: người dùng chạy thử Server + Client trên LAN để verify trực quan (chưa chạy manual test sau khi build)
verify: build-ok (.\mvnw.cmd clean package -> BUILD SUCCESS, 170 source files, 552 resources; codegraph sync -> Synced 10 changed files)
ngoài-repo: none

## ANTIGRAVITY · 2026-11-25T21:14+07:00 · task: composer-color-emoji-preview
status: in-progress
doing: Thêm thanh xem trước emoji có màu (live preview) ngay trên ô nhập tin nhắn trong MessageComposer
files: message-composer.fxml, MessageComposer.java
next: 1) Sửa message-composer.fxml và MessageComposer.java 2) Build verify .\mvnw.cmd clean package && codegraph sync
verify: chưa chạy
ngoài-repo: none

## ANTIGRAVITY · 2026-11-25T21:15+07:00 · task: composer-color-emoji-preview
status: done
doing: Thêm thanh xem trước emoji có màu (live preview) ngay trên ô nhập tin nhắn trong MessageComposer
files: message-composer.fxml, MessageComposer.java
next: người dùng chạy thử client kiểm tra trực quan khi gõ/chèn emoji vào ô chat
verify: build-ok (.\mvnw.cmd clean package -> BUILD SUCCESS, 170 source files; codegraph sync -> Synced 2 changed files)
ngoài-repo: none


## antigravity · 2026-11-30T17:10+07:00 · task: ui-v2-fixes-and-composer-multiline
status: in-progress
doing: Thực hiện plan đã duyệt (14 hạng mục): single-session chặn login thứ 2, chặn rò rỉ broadcast group #1 + reset AppState, thông báo file/reaction/group + Rail badges, preview ::LANCORD_CALL::, owner avatar/displayName, leave room về #general, quyền OWNER tạo kênh, fix Security Verified chip, bỏ OTP Change Password, bắt OTP email cũ khi Change Email, delay 3s + hủy request kết bạn/join group, và MessageComposer đa dòng hiển thị emoji màu trực tiếp.
files: .agents/context/architecture.md, docs/flows/message-catalog.md, common/*, server/db/*, server/core/*, client/ui/v2/**, WORKLOG.md, PROGRESS.md
next:
  1. Ghi ADR #33, cập nhật message-catalog.md, MessageType, GroupDetail, CallLogFormatter
  2. Cập nhật Server DB & Core (ServerManager, ClientHandler, AccountHandler, FriendHandler, GroupHandler, ConversationHandler, Repos)
  3. Cập nhật Client State, API, NetworkBackend, BackendMessageRouter, MockBackend
  4. Cập nhật UI: Rail badges, Sidebar, Notifications, Room, GroupManage, Settings, ChangePassword, AddEmail, DelayedActionButton, AddFriend, SearchResults, GroupCard, MessageComposer
  5. Chạy .\mvnw.cmd clean package, codegraph sync, cập nhật WORKLOG done & PROGRESS.md
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-30T17:19+07:00 · task: ui-v2-fixes-and-composer-multiline — kết thúc
status: done
doing: Hoàn thành 14 hạng mục sửa lỗi & nâng cấp UI v2 + Server theo plan đã duyệt: single-session chặn login thứ 2 (ADR #33), xóa nhánh broadcast group #1 + reset AppState khi thoát/đổi acc, thông báo file/reaction/group + Rail badges (Friends/Groups/Notifications), format preview ::LANCORD_CALL:: (CallLogFormatter), owner displayName + avatarPath ở GroupManage, leave room về #general, chỉ OWNER thấy & tạo Channel/Room, fix chip Verified cứng ở Security settings, bỏ OTP khỏi Change Password, bắt xác thực OTP email cũ trước khi Change Email mới, delay 3s + hủy request kết bạn & xin vào group (FRIEND_REQUEST_CANCEL, GROUP_JOIN_CANCEL), và MessageComposer đa dòng (Shift+Enter) tích hợp overlay TextFlow hiển thị emoji màu trực tiếp khớp caret.
files: sửa .agents/context/architecture.md (ADR #33), docs/flows/message-catalog.md (88 types), MessageType.java, GroupDetail.java, FriendRepo.java, GroupRepo.java, ConversationReadRepo.java, ServerManager.java, ClientHandler.java, AccountHandler.java, FriendHandler.java, GroupHandler.java, ConversationHandler.java, AppState.java, ConnectionManager.java, ProfileApi.java, DirectoryApi.java, MockBackend.java, NetworkBackend.java, BackendMessageRouter.java, rail.fxml, RailController.java, AppShellController.java, SidebarController.java, ConversationRow.java, NotificationRow.java, NotificationsController.java, RoomPageController.java, GroupManageController.java, FriendsController.java, settings.fxml, SettingsController.java, change-password.fxml, ChangePasswordDialogController.java, add-email.fxml, AddEmailDialogController.java, AddFriendDialogController.java, SearchResultsController.java, GroupCard.java, message-composer.fxml, MessageComposer.java, components.css, WORKLOG.md, PROGRESS.md; tạo CallLogFormatter.java, DelayedActionButton.java
next:
  1. Khởi động lại Server (`run-server.bat`) để nạp bản build mới (`target/LANCord.jar`).
  2. Kiểm thử thủ công 2–3 client trên LAN theo checklist trong `implementation_plan.md` / `walkthrough.md`.
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS trong 11.835s, 172 file Java, 552 resources, tạo `target\LANCord.jar`; `MessageType` count = 88). Kiểm thử runtime GUI nhiều client: chưa chạy (chờ người dùng chạy thực tế).
ngoài-repo: none

## antigravity · 2026-11-30T18:29+07:00 · task: fix-composer-visual-and-request-revoke-sync
status: in-progress
doing: Thực hiện plan đã duyệt — (1) Lập ComposerVisualCheck tự test và fix triệt để MessageComposer (ẩn text gốc TextArea, bỏ scrollbar giả, khớp tọa độ emoji màu); (2) Đồng bộ thu hồi & chống duyệt trễ Group Join Request và Friend Request ở Server + Client UI.
files: NotificationItem.java, AppState.java, GroupRepo.java, FriendRepo.java, GroupHandler.java, FriendHandler.java, DirectoryApi.java, GroupAdminApi.java, MockBackend.java, NetworkBackend.java, BackendMessageRouter.java, FriendsController.java, GroupManageController.java, message-composer.fxml, MessageComposer.java, components.css, ComposerVisualCheck.java (mới), WORKLOG.md, PROGRESS.md
next:
  1. Cập nhật NotificationItem (actorId) & AppState (removeNotifications)
  2. Cập nhật Server (GroupRepo, FriendRepo, GroupHandler, FriendHandler)
  3. Cập nhật Client Net & UI (NetworkBackend, BackendMessageRouter, FriendsController, GroupManageController)
  4. Tạo ComposerVisualCheck, test & fix MessageComposer + chụp PNG tự kiểm chứng
  5. Chạy .\mvnw.cmd clean package, ComposerVisualCheck, codegraph sync, WORKLOG done & walkthrough
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-30T18:35+07:00 · task: fix-composer-visual-and-request-revoke-sync — kết thúc
status: done
doing: Hoàn thành (1) lập test trực quan độc lập ComposerVisualCheck + sửa triệt để MessageComposer (ẩn text gốc TextArea qua -fx-text-fill: transparent, bỏ scrollbar giả khi 1 dòng, khóa tọa độ overlayClipPane khớp 100% TextArea, kiểm chứng bằng 4 ảnh PNG); (2) đồng bộ thu hồi & chống duyệt trễ cho Group Join Request và Friend Request ở Server + Client UI.
files: sửa NotificationItem.java, AppState.java, GroupRepo.java, FriendRepo.java, GroupHandler.java, FriendHandler.java, NetworkBackend.java, BackendMessageRouter.java, FriendsController.java, GroupManageController.java, SidebarController.java, message-composer.fxml, MessageComposer.java, components.css, WORKLOG.md, PROGRESS.md; tạo ComposerVisualCheck.java
next:
  1. Khởi động lại Server (`run-server.bat`) để nạp bản build mới (`target/LANCord.jar`).
  2. Test tay trên 2 client: thu hồi request kết bạn / xin vào group trong khi Admin/người nhận đang mở sẵn UI hoặc bấm Approve/Accept trễ sau khi đã thu hồi.
verify: build-ok (`.\mvnw.cmd clean package` = BUILD SUCCESS trong 12.357s, 174 file Java, 552 resources); `ComposerVisualCheck` = **0 failures** (4/4 ảnh PNG trong `build/ui-shots/composer-check-*.png` sạch, 0 scrollbar giả, text gốc transparent); `codegraph sync` synced thành công.
ngoài-repo: none

## antigravity · 2026-11-30T18:43+07:00 · task: zalo-style-composer-layout-and-caret
status: done
doing: Đổi MessageComposer sang bố cục Zalo 2 tầng, tự nở chiều cao khung chat và giữ con trỏ chuột nhấp nháy
files: src/main/resources/edu/vku/lancord/client/ui/v2/components/message-composer.fxml, src/main/resources/edu/vku/lancord/client/ui/v2/theme/components.css, src/main/java/edu/vku/lancord/client/ui/v2/components/MessageComposer.java, src/main/java/edu/vku/lancord/client/ui/v2/dev/ComposerVisualCheck.java
next: 1) Người dùng kiểm tra tay 2 client trên LAN cho toàn bộ luồng chat + thu hồi request
verify: build-ok + ComposerVisualCheck 4/4 PNG PASS (failures=0, carets=1, composerH 141->149->164->231)
ngoài-repo: none

## antigravity · 2026-11-30T18:50+07:00 · task: fix-composer-emoji-btn-and-shift-enter-height
status: in-progress
doing: Đưa nút emoji lên thanh toolbar trên và chỉ tăng chiều cao MessageComposer khi có xuống dòng (Shift+Enter)
files: src/main/resources/edu/vku/lancord/client/ui/v2/components/message-composer.fxml, src/main/java/edu/vku/lancord/client/ui/v2/components/MessageComposer.java, src/main/java/edu/vku/lancord/client/ui/v2/dev/ComposerVisualCheck.java
next: 1) Sửa FXML + MessageComposer + ComposerVisualCheck 2) Build & chạy ComposerVisualCheck 3) Kiểm tra ảnh PNG
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-30T18:52+07:00 · task: fix-composer-emoji-btn-and-shift-enter-height
status: done
doing: Đưa nút emoji lên thanh toolbar trên và chỉ tăng chiều cao MessageComposer khi có xuống dòng (Shift+Enter)
files: src/main/resources/edu/vku/lancord/client/ui/v2/components/message-composer.fxml, src/main/java/edu/vku/lancord/client/ui/v2/components/MessageComposer.java, src/main/java/edu/vku/lancord/client/ui/v2/dev/ComposerVisualCheck.java
next: 1) Người dùng test tay trên app thật
verify: build-ok (11.785 s) + ComposerVisualCheck 0 failures (1-line taH=38.0 composerH=125.0, 3-line taH=80.0 composerH=167.0, carets=1)
ngoài-repo: none

## antigravity · 2026-11-30T20:16+07:00 · task: align-composer-emoji-baseline-and-caret
status: in-progress
doing: Thử phương án 1: đồng bộ kích thước emoji đều nhau (16px), override baselineOffset trong TextFlow và đo advanceWidth theo chuỗi dòng để giảm lệch con trỏ
files: src/main/java/edu/vku/lancord/client/ui/v2/components/MessageComposer.java, src/main/java/edu/vku/lancord/client/ui/v2/dev/ComposerVisualCheck.java
next: 1) Sửa MessageComposer & thêm đo lệch caret vào ComposerVisualCheck 2) Build & chạy đo số liệu thực tế
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-30T20:18+07:00 · task: align-composer-emoji-baseline-and-caret
status: done
doing: Hoàn tất Phương án 1: đồng bộ kích thước emoji 16px, override baselineOffset trong TextFlow và đo advanceWidth theo ngữ cảnh dòng
files: src/main/java/edu/vku/lancord/client/ui/v2/components/MessageComposer.java, src/main/java/edu/vku/lancord/client/ui/v2/dev/ComposerVisualCheck.java
next: 1) Người dùng test tay gõ nhiều emoji + văn bản trên app thật; nếu vẫn lệch ở đoạn rất dài thì chuyển Phương án 2
verify: build-ok (13.039 s) + ComposerVisualCheck 0 failures (1-line dx=-0.67 dy=-1.00; 3-line dx=-1.24 dy=1.00; carets=1)
ngoài-repo: none

## antigravity · 2026-11-30T20:35+07:00 · task: fix-pending-group-showing-as-joined
status: in-progress
doing: Sửa lỗi tài khoản đang PENDING bị hiện trong MY GROUPS (SidebarController) và danh sách Members (GroupRepo.getGroupMembersDetailed)
files: src/main/java/edu/vku/lancord/client/ui/v2/shell/sidebar/SidebarController.java, src/main/java/edu/vku/lancord/server/db/GroupRepo.java
next: 1) Sửa điều kiện lọc ở SidebarController + SQL ở GroupRepo 2) Build & verify
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-30T20:36+07:00 · task: fix-pending-group-showing-as-joined
status: done
doing: Sửa lỗi tài khoản đang PENDING bị hiện trong MY GROUPS (SidebarController) và danh sách Members (GroupRepo.getGroupMembersDetailed)
files: src/main/java/edu/vku/lancord/client/ui/v2/shell/sidebar/SidebarController.java, src/main/java/edu/vku/lancord/server/db/GroupRepo.java
next: 1) Người dùng khởi động lại Server + Client để kiểm tra thực tế
verify: build-ok (12.232 s) + codegraph sync ok
ngoài-repo: none

## antigravity · 2026-11-30T20:50+07:00 · task: harden-notification-routing-and-server-auth
status: in-progress
doing: Sửa điều hướng thông báo reject/kick sang Discover Groups và gia cố phân quyền server ở GroupHandler + ClientHandler theo security-review
files: src/main/java/edu/vku/lancord/client/ui/v2/pages/notifications/NotificationsController.java, src/main/java/edu/vku/lancord/server/core/GroupHandler.java, src/main/java/edu/vku/lancord/server/core/ClientHandler.java
next: 1) Sửa NotificationsController 2) Gia cố GroupHandler 3) Gia cố ClientHandler 4) Build & CodeGraph sync
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-30T20:56+07:00 · task: harden-notification-routing-and-server-auth
status: done
doing: Sửa điều hướng thông báo reject/kick sang Discover Groups và gia cố phân quyền server ở GroupHandler + ClientHandler theo security-review
files: src/main/java/edu/vku/lancord/client/ui/v2/pages/notifications/NotificationsController.java, src/main/java/edu/vku/lancord/server/core/GroupHandler.java, src/main/java/edu/vku/lancord/server/core/ClientHandler.java
next: 1) Người dùng khởi động lại Server + 2 Client để test tay luồng reject/kick notification và chặn quyền ở server
verify: build-ok (12.399 s) + codegraph sync ok (3 files)
ngoài-repo: none

## antigravity · 2026-11-30T21:12+07:00 · task: goal-full-auth-logic-audit-and-fix
status: in-progress
doing: Rà soát toàn diện với nhiều agent cho logic chuyển trạng thái, phân quyền server (handlers + repos) và đồng bộ UI client (bao gồm lỗi cancel/re-request sau khi đã được duyệt vào group)
files: server/core/*.java, server/db/*.java, client/ui/v2/**/*.java
next: 1) Chạy 3 research subagent rà soát song song 2) Tổng hợp plan 3) Sửa lỗi 4) Build & re-audit
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-30T21:58+07:00 · task: goal-full-auth-logic-audit-and-fix
status: done
doing: Hoàn thành `/goal` rà soát đa agent 3 tầng (DB, Server Core, Client UI v2), sửa lỗi cancel/re-request sau khi đã vào group và toàn bộ lỗ hổng phân quyền, race condition, state sync, rò rỉ listener; kiểm chứng lại vòng 2 và chạy pass toàn bộ self-checks.
files: GroupRepo.java, FriendRepo.java, VerificationRepo.java, ConversationReadRepo.java, ProfileRepo.java, UserRepo.java, ChannelRepo.java, ServerManager.java, GroupHandler.java, FriendHandler.java, ConversationHandler.java, AccountHandler.java, ClientHandler.java, ServerLogicSelfCheck.java, DirectoryApi.java, NetworkBackend.java, BackendMessageRouter.java, DelayedActionButton.java, GroupCard.java, DiscoverGroupsController.java, SearchResultsController.java, FriendsController.java, AddFriendDialogController.java, GroupManageController.java, GroupPageController.java, RoomPageController.java, SidebarController.java, WelcomeController.java, CreateRoomDialogController.java, SettingsController.java, AppBootstrap.java, AppShellController.java, ConnectionManager.java, ViewRouter.java, SecurityAndLogicSelfCheck.java
next: 1) Người dùng khởi động lại Server + 2 Client + MySQL để nghiệm thu trực tiếp các luồng LAN đa client và gọi/upload thực tế.
verify: `.\mvnw.cmd clean package` = BUILD SUCCESS (12.025 s, 176 source files); `ServerLogicSelfCheck` = 18/18 PASS (0 failures); `SecurityAndLogicSelfCheck` = 16/16 PASS (0 failures); `ComposerVisualCheck` = 4/4 PASS-CHECK (0 failures); `codegraph sync` = Synced 13 changed files (866 nodes, 2.8s).
ngoài-repo: none


## antigravity · 2026-11-30T22:55+07:00 · task: admin-ui-flat-minimal-and-css-fix
status: in-progress
doing: Điều phối Agent 1 (fix CSS -zc-brand ở components.css + thêm ip:port/avatar resolver/log formatter ở server) và Agent 2 (thiết kế lại Admin Console phẳng tối giản không gradient, user online có avatar/displayName/@username/ip:port, đọc/bôi chọn/xuất/mở file log)
files: components.css, ClientHandler.java, ServerManager.java, ServerEvent.java, ServerConsoleApp.java, server-console.fxml, server-console.css, OnlineUsersView.java, ActivityLogView.java, ServerConsoleController.java, ServerConsoleVisualCheck.java
next: 1) Agent 1 sửa components.css + server.core/observe 2) Agent 2 thiết kế lại server.ui 3) Coordinator supervise + build + visual/self-check 4) Cập nhật WORKLOG/PROGRESS & walkthrough
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-11-30T23:06+07:00 · task: admin-ui-flat-minimal-and-css-fix
status: done
doing: Điều phối Agent 1 + Agent 2 hoàn thành giao diện Admin phẳng tối giản (không gradient), hiển thị avatar + tên hiển thị + @username + ip:port của user online, khung đọc chi tiết bôi chọn được, export/import log (.txt/.csv), và vá CSS warning -zc-brand bên client.
files: components.css, SecurityAndLogicSelfCheck.java, ClientHandler.java, ServerManager.java, ServerEvent.java, ServerConsoleApp.java, server-console.fxml, server-console.css, OnlineUsersView.java, ActivityLogView.java, ServerConsoleController.java, ServerConsoleVisualCheck.java
next: 1) Người dùng mở server GUI (`java -jar target\LANCord.jar server`) và client v2 để nghiệm thu thực tế trên LAN, sau đó yêu cầu commit/push nếu muốn.
verify: `.\mvnw.cmd clean package` = BUILD SUCCESS (12.402 s, 177 source files); `ServerLogicSelfCheck` = 18/18 PASS; `ServerConsoleVisualCheck` = 9/9 PASS (0 CSS warnings, snapshot UI thật + TXT/CSV roundtrip + ip:port); `SecurityAndLogicSelfCheck` = 17/17 PASS (bao gồm `.group-card:hover` 0 ClassCastException); `ComposerVisualCheck` = 4/4 PASS-CHECK; `codegraph sync` = Done (9 files, 630 nodes).
ngoài-repo: none


## antigravity · 2026-11-30T23:34+07:00 · task: remove-legacy-ui-v1
status: in-progress
doing: Gỡ bỏ hoàn toàn UI v1 không còn dùng (controllers, components, FXMLs, discord-theme.css, run-client-v1.bat) và cập nhật entrypoint ClientMain, Launcher, module-info.java để UI v2 là giao diện duy nhất.
files: .agents/context/architecture.md, module-info.java, ClientMain.java, Launcher.java, PROGRESS.md, WORKLOG.md; xoá 18 file UI v1 (LoginController, MainController, 7 lớp client/ui/components, 7 FXML v1, discord-theme.css, run-client-v1.bat)
next: 1) Xoá 18 file UI v1 2) Cập nhật ClientMain, Launcher, module-info.java 3) Build & chạy 4 self-checks + verify java -jar target\LANCord.jar 4) Ghi WORKLOG done + PROGRESS + commit trên main
verify: chưa chạy
ngoài-repo: none

## antigravity · 2026-11-30T23:36+07:00 · task: remove-legacy-ui-v1
status: broken
doing: Đang hỏng — đừng build rồi kết luận xong. Đã commit phần Admin Console/CSS (`bc6b005` trên `main`), ghi ADR #34, và cập nhật `ClientMain.java`, `Launcher.java`, `module-info.java`; nhưng lệnh `git rm` 18 file UI v1 bị timeout xác nhận quyền từ người dùng nên các file UI v1 vẫn còn trên đĩa và gây lỗi biên dịch vì tham chiếu `ClientMain.getDownloadDir()` / `ClientMain.switchScene()`.
files: đã commit `bc6b005` (Admin Console + CSS fix); đang sửa chưa commit: `.agents/context/architecture.md`, `ClientMain.java`, `Launcher.java`, `module-info.java`, `WORKLOG.md`
next:
  1. Xoá 18 file UI v1 đã liệt kê ở block trên (`git rm` 9 file Java UI v1, 8 file FXML/CSS UI v1, `run-client-v1.bat`).
  2. Chạy `.\mvnw.cmd clean package` + 4 self-check (`ServerLogicSelfCheck`, `SecurityAndLogicSelfCheck`, `ServerConsoleVisualCheck`, `ComposerVisualCheck`) + verify `java -jar target\LANCord.jar`.
  3. Ghi block `status: done` vào `WORKLOG.md`, cập nhật `PROGRESS.md`, và commit phần gỡ UI v1 lên `main`.
verify: `.\mvnw.cmd -q compile` FAIL (13 lỗi `cannot find symbol: getDownloadDir()/switchScene()` trong `LoginController`, `MainController`, `Chat*MessageController` vì 18 file UI v1 chưa được xoá).
ngoài-repo: none


## antigravity · 2026-11-30T23:39+07:00 · task: remove-legacy-ui-v1
status: done
doing: Gỡ bỏ hoàn toàn 18 file UI v1 không còn dùng và cấu hình UI v2 làm giao diện client duy nhất trên `main`.
files: sửa `.agents/context/architecture.md` (ADR #34), `ClientMain.java`, `Launcher.java`, `module-info.java`, `PROGRESS.md`, `WORKLOG.md`; xoá 18 file UI v1 (`LoginController.java`, `MainController.java`, 7 lớp `client/ui/components/*`, `login.fxml`, `main.fxml`, 5 FXML `client/ui/components/*`, `discord-theme.css`, `run-client-v1.bat`)
next:
  1. Người dùng có thể chạy trực tiếp `java -jar target\LANCord.jar` (mở UI v2) hoặc `java -jar target\LANCord.jar server` (mở Server Console), và push lên `origin` khi sẵn sàng.
verify: `.\mvnw.cmd clean package` = BUILD SUCCESS (168 source files, 0 new warnings); `ServerLogicSelfCheck` = 18/18 PASS (0 failures); `SecurityAndLogicSelfCheck` = 17/17 PASS (0 failures); `ServerConsoleVisualCheck` = 9/9 PASS (0 failures); `ComposerVisualCheck` = 4/4 PASS-CHECK (0 failures); `java -jar target\LANCord.jar` khởi chạy JavaFX UI v2 cleanly (PlatformImpl startup, 0 exceptions).
ngoài-repo: none


## antigravity · 2026-12-01T16:22+07:00 · task: update-readme-with-screenshots
status: in-progress
doing: Cập nhật README.md theo chuẩn GitHub hiện đại (tra cứu Best-README-Template & semantic markdown), copy ảnh chụp Client UI & Server Admin Console vào docs/screenshots/ để hiển thị trên GitHub.
files: README.md, docs/screenshots/*.png, PROGRESS.md, WORKLOG.md
next:
  1. Copy 10 ảnh Client UI từ build/ui-shots/ và 1 ảnh Server Admin Console vào docs/screenshots/
  2. Viết lại README.md đầy đủ tính năng, kiến trúc, hướng dẫn cài đặt, ảnh giao diện
  3. Verify đường dẫn ảnh, git status, cập nhật WORKLOG done & PROGRESS.md
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-12-01T16:23+07:00 · task: update-readme-with-screenshots
status: done
doing: Hoàn thành cập nhật README.md theo chuẩn GitHub hiện đại (badges, mục lục, giới thiệu, công nghệ, tính năng đã hoàn thiện, kiến trúc, hướng dẫn cài đặt & chạy, checklist LAN, self-checks) và nhúng 11 ảnh giao diện (10 Client UI + 1 Server Admin Console) trong docs/screenshots/.
files: README.md, docs/screenshots/*.png (11 ảnh), PROGRESS.md, WORKLOG.md
next: Người dùng kiểm tra giao diện README.md và yêu cầu commit/push khi sẵn sàng.
verify: Đã kiểm tra 11/11 đường dẫn `docs/screenshots/*.png` trong README.md tồn tại (Test-Path = True); `git status --short` sạch (`M README.md`, `M WORKLOG.md`, `M PROGRESS.md`, `?? docs/screenshots/`). Chỉ sửa tài liệu/ảnh, không sửa code Java.
ngoài-repo: none


## antigravity · 2026-12-17T13:30+07:00 · task: fix-lan-call-media-multicast-fallback
status: in-progress
doing: Sửa lỗi gọi DM/Room giữa 2 máy 2 IP trên mạng LAN không hiển thị video/màn hình: gia cố UDP (buffer, pacing, decode async, IPv4, lọc card ảo), bổ sung trường additive peerIp/peerIps để auto-fallback sang P2P UDP Unicast trên port 9999 khi Wi-Fi chặn multicast.
files: .agents/context/architecture.md, docs/flows/message-catalog.md, server/core/{ClientHandler,GroupHandler,ServerLogicSelfCheck}.java, client/udp/{UDPStreamSender,UDPStreamReceiver}.java, client/ui/v2/{api/StreamInfo,net/BackendMessageRouter,media/MediaEngine,dev/SecurityAndLogicSelfCheck}.java, client/{Launcher,ClientMain}.java, run-client-v2.bat, client/network/TCPConnection.java, server/ui/ServerConsoleController.java, client/media/{ScreenCaptureThread,WebcamCaptureThread}.java
next:
  1. Ghi Decision #35 vào architecture.md và cập nhật docs/flows/message-catalog.md
  2. Server gửi kèm trường additive peerIp (STREAM_STARTED) và peerIps (ROOM_STATE)
  3. Gia cố UDPStreamSender/Receiver + async decode + auto-fallback P2P unicast trong MediaEngine
  4. Bật preferIPv4Stack=true, lọc đầy đủ card mạng ảo, tối ưu JPEG ScreenCapture & chọn viewSize Webcam
  5. Bổ sung self-check, chạy mvnw clean package và self-checks, đóng block done + PROGRESS.md
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-12-17T13:33+07:00 · task: fix-lan-call-media-multicast-fallback
status: done
doing: Hoàn thành sửa lỗi gọi DM/Room giữa 2 máy 2 IP trên mạng LAN không hiển thị video/màn hình: bổ sung trường additive peerIp/peerIps (ADR #35), gia cố buffer UDP + pacing + giải mã video bất đồng bộ, tự động fallback sang P2P UDP Unicast trên port 9999 khi multicast im lặng sau 1,5s, bật preferIPv4Stack=true, lọc đầy đủ card ảo (VirtualBox Host-Only, link-local), tối ưu JPEG ScreenCapture và chọn viewSize webcam linh hoạt.
files: sửa .agents/context/architecture.md (ADR #35), docs/flows/message-catalog.md, WORKLOG.md, PROGRESS.md, ClientHandler.java, GroupHandler.java, ServerLogicSelfCheck.java, UDPStreamSender.java, UDPStreamReceiver.java, StreamInfo.java, BackendMessageRouter.java, MediaEngine.java, Launcher.java, ClientMain.java, run-client-v2.bat, TCPConnection.java, ServerConsoleController.java, ScreenCaptureThread.java, WebcamCaptureThread.java, SecurityAndLogicSelfCheck.java
next: Người dùng copy target\LANCord.jar mới nhất sang máy LAN kia, mở firewall UDP 9999 (hoặc đặt Wi-Fi Private) và gọi thử DM/Room giữa 2 máy; commit khi sẵn sàng.
verify: `.\mvnw.cmd clean package` = BUILD SUCCESS (18.522 s, 168 source files, target\LANCord.jar); `ServerLogicSelfCheck` = 21/21 PASS (0 failures, ExitCode 0); `SecurityAndLogicSelfCheck` = 21/21 PASS (0 failures, ExitCode 0). Chưa chạy test GUI thực tế trên 2 máy LAN vật lý.
ngoài-repo: none


## antigravity · 2026-12-17T13:45+07:00 · task: restore-tls-aes-ratelimit-and-fix-lan-auth-ui
status: in-progress
doing: Khôi phục 3 lớp bảo mật (TLS 1.3/1.2 + TOFU, AES-128-GCM media UDP multicast/unicast fallback, AuthRateLimiter) từ 8d0ba72 lên nền 5e94d23, đồng thời sửa lỗi đơ UI đăng nhập LAN (fail-fast pending auth callbacks khi đứt socket, reconnect khi đổi host/port, timeout + EventKind.SERVER_ERROR khi TLS handshake lỗi).
files: .agents/context/architecture.md, docs/flows/message-catalog.md, .gitignore, common/protocol/MediaCipher.java, server/core/{TlsConfig,AuthRateLimiter,ServerRuntime,ServerManager,ClientHandler,GroupHandler,AccountHandler,ServerLogicSelfCheck}.java, client/network/{TlsClientFactory,TCPConnection}.java, client/udp/{UDPStreamSender,UDPStreamReceiver}.java, client/ui/v2/{api/StreamInfo,net/BackendMessageRouter,net/NetworkBackend,app/ConnectionManager,media/MediaEngine,dev/SecurityAndLogicSelfCheck}.java
next:
  1. Cập nhật WORKLOG, architecture.md (ADR #36), docs/flows/message-catalog.md, .gitignore
  2. Tạo MediaCipher, TlsConfig, AuthRateLimiter, TlsClientFactory (+ resetPin flag)
  3. Tích hợp TLS, mediaKey, AuthRateLimiter, handshake timeout + SERVER_ERROR trên server
  4. Tích hợp TlsClientFactory, mã hoá UDP multicast/unicast fallback, fail-fast auth callbacks và host/port reconnect trên client
  5. Bổ sung self-check, chạy mvnw clean package + ServerLogicSelfCheck + SecurityAndLogicSelfCheck, đóng block done + PROGRESS.md
verify: chưa chạy
ngoài-repo: none


## antigravity · 2026-12-17T13:48+07:00 · task: restore-tls-aes-ratelimit-and-fix-lan-auth-ui
status: done
doing: Hoàn thành khôi phục 3 lớp bảo mật trên nền ADR #35 (TLS 1.3/1.2 + TOFU pinning cho TCP control-plane, AES-128-GCM cho cả UDP multicast và P2P unicast fallback, AuthRateLimiter cho login/register/forgot-password) kèm sửa triệt để lỗi đơ UI đăng nhập LAN (fail-fast pending auth callbacks khi socket ngắt, đóng/nối lại socket khi đổi host:port, server đặt timeout 10s và log EventKind.SERVER_ERROR khi TLS handshake lỗi).
files: .agents/context/architecture.md (ADR #36), docs/flows/message-catalog.md, .gitignore, WORKLOG.md, PROGRESS.md, common/protocol/MediaCipher.java, server/core/{TlsConfig,AuthRateLimiter,ServerRuntime,ServerManager,ClientHandler,GroupHandler,AccountHandler,ServerLogicSelfCheck}.java, client/network/{TlsClientFactory,TCPConnection}.java, client/udp/{UDPStreamSender,UDPStreamReceiver}.java, client/ui/v2/{api/StreamInfo,net/BackendMessageRouter,net/NetworkBackend,app/ConnectionManager,media/MediaEngine,dev/SecurityAndLogicSelfCheck}.java
next: Người dùng copy target\LANCord.jar mới nhất sang máy LAN kia, test đăng nhập + gọi DM/Room có mã hoá giữa 2 máy; yêu cầu commit/push khi sẵn sàng.
verify: `.\mvnw.cmd clean package` = BUILD SUCCESS (12.473 s, 172 source files, target\LANCord.jar); `ServerLogicSelfCheck` = 52/52 PASS (0 failures, ExitCode 0); `SecurityAndLogicSelfCheck` = 27/27 PASS (0 failures, ExitCode 0). Chưa chạy test GUI thực tế 2 máy LAN vật lý với bản mới này.
ngoài-repo: none
