# Architecture of record — LANCord

> Đây là **index + sổ quyết định**, không phải bản sao tài liệu. Mô tả chi tiết nằm ở `SYSTEM_ARCHITECTURE.md` và `UDP_P2P_FLOW.md`; sơ đồ luồng nằm ở `docs/flows/`.

## Overview

```text
LAN                         ┌───────────── Server (TCP 8888) ─────────────┐
┌──────────┐  TCP JSON     │ ServerMain → ServerRuntime                  │
│ Client A │──────────────►│  └ ServerManager (online users, multicast)  │
│ JavaFX   │◄──────────────│       └ ClientHandler (1 thread/client)     │
└────┬─────┘               │            └ UserRepo/GroupRepo/             │
     │                     │              MessageRepo/FileRepo ──► MySQL  │
     │  UDP multicast      │  server.observe ──► server.ui (console GUI)  │
     │  230.0.0.x:9999     └─────────────────────────────────────────────┘
     ▼
┌──────────┐
│ Client B │  (media đi thẳng A → B, server chỉ cấp IP + tín hiệu)
└──────────┘
```

## Modules

| Module | Trách nhiệm | Được import |
|---|---|---|
| `common.model` | DTO dùng chung (User, Group, Channel, ChatMessage, FileMetadata) | chỉ JDK + Jackson |
| `common.protocol` | `Message`, `MessageType`, `JsonUtil` — wire format | `common.model` |
| `client.ui` | FXML controller, dựng node, điều phối context | `common.*`, `client.network`, `client.udp`, `client.media` |
| `client.network` | `TCPConnection` (newline JSON, listen thread) | `common.protocol` |
| `client.udp` | `UDPHeader`, `FragmentBuffer`, `UDPStreamSender/Receiver`, `MediaDispatcher` | `common.*` |
| `client.media` | Capture webcam/mic/màn hình + playback | `client.udp` |
| `server.core` | `ServerMain`, `ServerRuntime`, `ServerManager`, `ClientHandler` | `common.*`, `server.db`, `server.observe` |
| `server.db` | 4 Repo + `DatabaseManager` (JDBC thuần, try-with-resources) | `common.model` |
| `server.observe` | `ServerEvent`, `EventKind`, `ServerEventBus` — sự kiện nội bộ để console quan sát | chỉ JDK |
| `server.ui` | `ServerConsoleApp`, `ServerConsoleController` + 3 view — cửa sổ giám sát (JavaFX + FXML) | `server.core`, `server.observe`, `common.*`, JavaFX, atlantafx |

**Luật phụ thuộc (không được vi phạm):** `common` → không import `client`/`server`; `server` → không import `client`; `client.ui` → không mở `Socket`, không gọi `Repo`; `server.db` → không import `ui`; `server.ui` → không tự mở `Socket`, không gọi `Repo` (chỉ đọc trạng thái qua `server.core`/`server.observe`).

## Data

- MySQL 8, database `lancord`, kết nối qua `DatabaseManager` (URL/USER/PASSWORD đọc từ biến môi trường, có default localhost).
- `schema.sql` là nguồn duy nhất: `users`, `chat_groups`, `group_members`, `channels`, `messages`, `files`. Không có migration tool; đổi schema = sửa file + 1 dòng quyết định ở đây.
- File upload lưu ở `server_storage/` (tên = UUID + original name), download cache ở `client_downloads/{username}/`.
- Server console **không** lưu sự kiện vào DB: log hoạt động chỉ nằm trong RAM (giới hạn 5.000 dòng).

## External contracts

- **TCP:** newline-delimited JSON, UTF-8, **mặc định** port 8888 (đổi được khi khởi chạy — decision #10). Một dòng = một `Message`.
- **UDP media:** multicast `230.0.0.x:9999`, header 12 byte (`HEADER_SIZE`), `MAX_PAYLOAD` 1388.
- **Đóng băng:** tên `MessageType` (35 giá trị), tên key JSON trong payload, cấu trúc bảng, layout header UDP, multicast `230.0.0.x:9999`. Port TCP **không** đóng băng — chỉ có giá trị mặc định 8888.

## Existing documentation

- `SYSTEM_ARCHITECTURE.md` — phân tích kiến trúc theo tính năng (dùng để thuyết trình). **Đã lệch code ở 4 chỗ**, xem `docs/flows/message-catalog.md` mục "Đã biết là sai".
- `UDP_P2P_FLOW.md` — luồng UDP multicast, phân tích từng class `client/udp`.
- `README.md`, `PROGRESS.md` — hướng dẫn chạy + tiến độ/backlog.
- `docs/flows/` — sơ đồ luồng & catalog 35 message (mới, sinh từ code).

## Decision log

| # | Ngày | Quyết định | Vì sao | Hệ quả |
|---|---|---|---|---|
| 10 | 2026-11-06 | Port TCP **chọn được khi khởi chạy**, mặc định 8888 | Console server cần Start/Stop và chọn port (demo nhiều phiên trên 1 máy, port bị chiếm); client hard-code `8888` ở 2 chỗ nên phải mở ô nhập port trong cùng lượt | Wire format không đổi (vẫn newline JSON). Client thêm ô `PORT` ở màn login (trống = 8888), nhớ bằng `Preferences`. Headless dùng `--port` / `LANCORD_PORT`. Multicast 9999 giữ nguyên |
| 9 | 2026-11-06 | Thêm `server.observe` + `server.ui`: server **mặc định mở GUI console**, `--headless` giữ hành vi console cũ | Cần thấy hoạt động client (login/logout/chat/call/live/file) realtime để demo; không được đổi wire protocol nên phải quan sát **bên trong** tiến trình server | Event bus dùng queue chặn-trên 5.000 (không chặn thread mạng, đếm `dropped`). `ServerMain` tách thành `ServerRuntime` có `start(port)`/`stop()`. `ServerManager` phải có `resetForRestart()` để Stop→Start không còn rác static. `module-info` thêm `exports`/`opens` cho `server.ui` |
| 7 | 2026-11-04 | Upload giới hạn **10MB** trước demo; download theo chunk để sau | Tránh OOM/treo UI khi demo file lớn; chunking là M | File >10MB bị từ chối, phải nói rõ trong UI |
| 6 | 2026-11-04 | **Hoãn** tách `MainController`/`ClientHandler` tới sau demo | Không có test tự động → refactor lớn rủi ro hồi quy cao | `MainController` tiếp tục >1.200 dòng; mọi feature mới phải tách class riêng thay vì nhồi vào |
| 5 | 2026-11-04 | Khoá kênh DM theo `callerId` — **HOÃN** việc đổi sang offset 10000 | Đổi 1 phía sẽ hỏng: `MainController` gửi `STREAM_STOP` bằng `otherUserId` (không phải `channelId` nhận từ `STREAM_STARTED`) nên trạng thái live sẽ kẹt | Giữ nguyên rủi ro: DM call của user id N trùng dải IP với group id N. Xử lý ở Đợt 2 khi sửa cả 2 phía |
| 4 | 2026-11-04 | **Giữ** `requires com.fasterxml.jackson.annotation` trong `module-info` | Cần cho `@JsonIgnore` bảo vệ `passwordHash` (trước đó định xoá vì "không dùng") | Đảo lại đề xuất xoá dòng 19; dòng 34 (`opens client.network to javafx.fxml`) vẫn xoá |
| 3 | 2026-11-04 | **Giữ** package `client/udp/*`, **xoá** `client/network/UDPStream{Sender,Receiver}` | 0 import, 197 dòng, header 8 byte trái protocol 12 byte | `client/network` chỉ còn `TCPConnection` |
| 2 | 2026-11-04 | Chuẩn hoá charset **UTF-8** ở cả 4 điểm đọc/ghi socket | Java 17 dùng charset mặc định của OS → mojibake tiếng Việt giữa 2 máy khác locale | Không đổi wire format (chỉ đổi encoding) |
| 1 | 2026-11-04 | Charter hoá quy ước: `AGENTS.md` + `.agents/` là nguồn chuẩn | Repo 4.528 dòng code nhưng 0 tài liệu agent → mỗi phiên tự phát minh quy ước | Mọi phiên phải đọc charter trước; `.gitignore` không còn chặn `AGENTS.md`/`.agents/` |

| 8 | 2026-11-04 | Đăng nhập lại **đá session cũ** thay vì báo "User already online" | Client crash/tắt máy để lại entry trong `onlineUsers`; trước đây phải restart server giữa demo | Cùng 1 tài khoản mở 2 nơi: phiên cũ bị ngắt (socket đóng). Không có heartbeat nên đây là cách phát hiện session chết |
Mới nhất ở trên. Thêm dòng **trước** khi sửa code tương ứng.
