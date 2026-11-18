# Plan — Server Console

> `specs/002-server-console/plan.md` · plan được duyệt 2026-11-06. Spec: `spec.md`.
> Không đổi wire protocol · không đổi `schema.sql` · không thêm dependency.

## 1. Hướng kỹ thuật

1. **Event bus nội bộ** `server.observe`: `ServerEvent(time, kind, actor, detail)` → `ArrayBlockingQueue(5.000)` bằng `offer()` — **không bao giờ chặn thread mạng**; đầy thì tăng `dropped`, UI hiện số bị bỏ.
2. **UI = FXML** (`server-console.fxml` + `ServerConsoleController`) cho nhất quán với client; phần động viết Java: cell factory, màu theo nhóm sự kiện, `Timeline` drain queue 200 ms × tối đa 200 event (chỉ cập nhật trong FX thread).
3. **`ServerRuntime`** tách khỏi `ServerMain`: `start(port)` / `stop()` / `isRunning()` / `getPort()` — đóng `ServerSocket`, `pool.shutdownNow()`, đóng mọi `ClientHandler`, `ServerManager.resetForRestart()`.
4. **`ServerMain`**: `server` → GUI · `server --headless [--port N]` → console như cũ · JavaFX không khởi tạo được → fallback console, không chết.
5. **Ưu tiên port:** `--port` > `LANCORD_PORT` > ô Port trong GUI (`Preferences`, lần đầu 8888) > 8888. Validate 1024–65535; `BindException` → `SERVER_ERROR` + bật lại nút Start.
6. **Không log từng `FILE_CHUNK`** — chỉ `FILE_UPLOAD_START` và `FILE_UPLOAD_DONE`.
7. Mỗi class ≤ ~300 dòng.

## 2. Trách nhiệm từng class

| Class | Việc | Ước lượng |
|---|---|---|
| `observe.EventKind` | 24 hằng + `getGroup()`/`getLabel()` tiếng Việt | ~70 dòng |
| `observe.ServerEvent` | record: `timeMillis`, `kind`, `actor`, `detail` + `toString` cho console | ~40 dòng |
| `observe.ServerEventBus` | `publish(...)`, `drain(max)`, `getDropped()`, mirror console khi bật | ~90 dòng |
| `core.ServerRuntime` | `ServerSocket`, pool 50, `start/stop/isRunning/getPort`, phát `SERVER_*`/`CLIENT_CONNECT` | ~130 dòng |
| `ServerMain` | chọn GUI / headless / fallback, đọc `--port`/`LANCORD_PORT` | ~80 dòng |
| `ui.ServerConsoleApp` | `Application`: theme, nạp FXML, đóng cửa sổ = stop | ~80 dòng |
| `ui.ServerConsoleController` | `@FXML` field, Start/Stop, port, `Timeline` drain, phân phối cho 3 view | ~200 dòng |
| `ui.ActivityLogView` | bảng 4 cột + lọc nhóm + tìm text + checkbox ẩn nội dung + tạm dừng + xoá | ~250 dòng |
| `ui.OnlineUsersView` | bảng online từ `ServerManager.snapshotOnline()` | ~120 dòng |
| `ui.StatusBarView` | đếm sự kiện + uptime + dropped | ~100 dòng |

## 3. File sẽ đụng

| File | Việc | Loại |
|---|---|---|
| `server/observe/EventKind.java`, `ServerEvent.java`, `ServerEventBus.java` | bus + model | create |
| `server/core/ServerRuntime.java` | vòng accept + start/stop | create |
| `server/ServerMain.java` | chế độ chạy + port | modify |
| `server/ui/ServerConsoleApp.java`, `ServerConsoleController.java`, `ActivityLogView.java`, `OnlineUsersView.java`, `StatusBarView.java` | UI | create |
| `resources/edu/vku/lancord/server/ui/server-console.fxml`, `server-console.css` | layout + màu | create |
| `server/core/ClientHandler.java` | phát sự kiện, `getRemoteAddress()`, `getConnectedAt()`, `user` volatile | modify |
| `server/core/ServerManager.java` | phát sự kiện, `snapshotOnline()`, `resetForRestart()` | modify |
| `module-info.java` | `exports`/`opens` cho `server.ui` | modify |
| `client/ui/LoginController.java`, `resources/.../client/ui/login.fxml` | ô port | modify |
| `AGENTS.md`, `README.md`, `docs/flows/00-overview.md`, `.agents/rules/60-verify-protocol.md`, `PROGRESS.md` | tài liệu | modify |

## 4. Ảnh hưởng hợp đồng

- Wire protocol (`MessageType`/field JSON): **không**
- `schema.sql`: **không**
- Module boundary / `module-info.java`: **có** → Decision log **#9** (đã ghi 2026-11-06)
- Port TCP chọn được: **có** → Decision log **#10** (đã ghi 2026-11-06)

## 5. Rủi ro

| Rủi ro | Xử lý |
|---|---|
| JavaFX không khởi tạo được (RDP/headless) | `try/catch (Throwable)` → fallback console |
| Flood FX thread khi upload 5 MB | không emit per chunk, queue chặn-trên, drain lô, cap 5.000 dòng, hiện `dropped` |
| Lỗi `fx:id`/`onAction` chỉ lộ lúc chạy | verify bằng mở GUI thật ở bước 4 |
| Port bị chiếm | bắt `BindException` → `SERVER_ERROR`, bật lại Start |
| Stop→Start còn rác static | `resetForRestart()` |
| Process không thoát sau khi đóng cửa sổ | `stop()` trong `Application.stop()` + `setOnCloseRequest` |
| Đọc `ClientHandler.user` từ FX thread | `user` → `volatile` |
| UI phình như `MainController` | FXML giữ layout, 3 view class riêng |

## 6. Cách verify

`.\mvnw.cmd clean package` = BUILD SUCCESS + 11 kịch bản trong `verify.md` (cần MySQL + desktop thật). Không có test tự động.

## 7. Thứ tự thực hiện

0. Decision #9/#10 + charter + rule 10 + `specs/002-server-console/` — **xong**
1. `server.observe` (3 class)
2. `ServerRuntime` + `ServerMain`
3. Bám sự kiện `ClientHandler`/`ServerManager` (+ getter, volatile, reset)
4. `server.ui` FXML + controller + 3 view + CSS + `module-info`
5. Ô port ở `login.fxml` + `LoginController`
6. Docs + `PROGRESS.md` + build cuối
