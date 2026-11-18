# Tasks — Server Console

> `specs/002-server-console/tasks.md` · mỗi task ≤ 1 commit, đánh dấu `[x]` khi verify xong.

## Nhóm 1 — Nền (không UI)

- [x] T0. `.agents/context/architecture.md` — decision **#9** + **#10**, bảng Modules, dòng "Đóng băng" · verify: đọc lại file
- [x] T0b. `.agents/context/charter.md` + `.agents/rules/10-architecture.md` — TCP 8888 thành *mặc định* · verify: đọc lại file
- [x] T1. `server/observe/EventKind.java` — 24 loại sự kiện + nhóm lọc · verify: `.\mvnw.cmd -q compile` exit 0
- [x] T2. `server/observe/ServerEvent.java` — record thời điểm/loại/actor/chi tiết + `toConsoleLine()` · verify: compile
- [x] T3. `server/observe/ServerEventBus.java` — queue 5.000 chặn-trên, `dropped`, mirror console · verify: compile
- [x] T4. `server/core/ServerRuntime.java` — `start(port)`/`stop()`/`isRunning()`, phát `SERVER_*` + `CLIENT_CONNECT` · verify: `netstat` thấy `LISTENING`, `TcpClient` connect được
- [x] T5. `server/ServerMain.java` — GUI mặc định, `--headless`, `--port`, fallback console, ép UTF-8 cho console · verify: `server --headless --port 8890` listen đúng port
- [x] T6. `server/core/ClientHandler.java` — phát sự kiện login/register/chat/file/live/call/error + `getRemoteAddress()`/`getConnectedAt()`, `user` volatile · verify: client giả gửi `LOGIN` → console in `Kết nối` + `Lỗi xử lý type=LOGIN`
- [x] T7. `server/core/ServerManager.java` — `SESSION_REPLACED`, `snapshotOnline()`, `resetForRestart()`, `removeUser(key,value)` · verify: compile

## Nhóm 2 — Cửa sổ giám sát

- [x] T8. `server/ui/server-console.fxml` + `server-console.css` — top bar, filter bar, 2 bảng, status bar · verify: mở app không có exception FXML
- [x] T9. `server/ui/ActivityLogView.java` — bảng + lọc + tìm + checkbox ẩn nội dung + tạm dừng + xoá · verify: compile (kịch bản GUI: xem `verify.md`)
- [x] T10. `server/ui/OnlineUsersView.java` — bảng online · verify: compile
- [x] T11. `server/ui/StatusBarView.java` — đếm + uptime + dropped · verify: compile
- [x] T12. `server/ui/ServerConsoleController.java` + `ServerConsoleApp.java` — Start/Stop, port, drain queue · verify: app mở được, không exception; `Preferences` lỗi không làm kẹt nút Start
- [x] T13. `module-info.java` — `exports` + `opens` cho `server.ui` · verify: compile

## Nhóm 3 — Client nhận port

- [x] T14. `login.fxml` — HBox SERVER IP + PORT · verify: FXML hợp lệ (app client build OK)
- [x] T15. `LoginController.java` — đọc/ghi port (`Preferences` `lastServerPort`), bỏ 2 chỗ hard-code `8888`, thông điệp lỗi kèm port · verify: `grep 8888` chỉ còn hằng `DEFAULT_PORT`

## Nhóm 4 — Verify & tài liệu

- [ ] T16. `.\mvnw.cmd clean package` = BUILD SUCCESS, không warning mới
- [ ] T17. Chạy đủ 11 kịch bản trong `verify.md` (cần MySQL + desktop) — **mới chạy được các kịch bản 1, 10, 11**
- [x] T18. `AGENTS.md`, `README.md`, `docs/flows/00-overview.md`, `.agents/rules/60-verify-protocol.md`
- [x] T19. `PROGRESS.md` + block `done` trong `WORKLOG.md`

## Không làm trong feature này

- Kick user · ghi log ra file · bảng `activity_log` trong MySQL.
- Relay/ghi lại media UDP · xem camera client.
- Đổi `MessageType`, `schema.sql`, multicast 9999, header UDP.
- Tách `MainController`/`ClientHandler` (QĐ #6) · 7 việc Đợt 1 phần 2 (đang gác).
