# Luồng hoạt động — LANCord

> Sinh từ code thật ngày **2026-11-04** @ `669ea06`. Cập nhật **2026-11-06**: Server Console (`server.observe` + `server.ui`), port TCP đổi được. Chỉ ghi `Class.method`, **không** ghi số dòng.
> Khi sửa `MessageType`, `ClientHandler` hay `MainController` → cập nhật file này cùng commit.

## Hai mặt phẳng

| | Control plane | Media plane |
|---|---|---|
| Giao thức | TCP 8888, newline-delimited JSON | UDP multicast `230.0.0.x:9999` |
| Ai đi qua | mọi tín hiệu: login, chat, file, tín hiệu stream/call | chỉ dữ liệu hình/tiếng |
| Server làm gì | xác thực, lưu DB, điều phối, cấp IP multicast + `senderId` | **không** relay media, chỉ cấp phát địa chỉ |
| Code | `client.network.TCPConnection` ↔ `server.core.*` | `client.udp.UDPStreamSender/Receiver` |

## Sơ đồ tổng

```mermaid
flowchart TB
  subgraph Client["Client (JavaFX)"]
    MC["MainController<br/>điều phối context"]
    LC["LoginController"]
    TC["TCPConnection<br/>listen thread"]
    UD["udp.UDPStreamSender / UDPStreamReceiver<br/>FragmentBuffer"]
    MD["media.Audio/Webcam/ScreenCaptureThread"]
    UI["FXML + components/*Controller"]
    MC --> TC
    LC --> TC
    MC --> UD
    MD --> UD
    TC --> MC
    MC --> UI
  end

  subgraph Server["Server (TCP mặc định 8888, đổi được)"]
    SMN["ServerMain<br/>chọn GUI / --headless"]
    RUN["ServerRuntime<br/>accept + pool 50 + start/stop"]
    SM["ServerManager<br/>onlineUsers, multicast map"]
    CH["ClientHandler<br/>1 thread/client"]
    DB["db.*Repo<br/>try-with-resources"]
    BUS["observe.ServerEventBus<br/>queue 5.000, không chặn"]
    CUI["ui.ServerConsole<br/>bảng hoạt động + online"]
    SMN --> RUN
    RUN --> CH
    CH --> SM
    CH --> DB
    SM --> CH
    CH --> BUS
    SM --> BUS
    BUS --> CUI
  end

  MY[("MySQL 8<br/>schema.sql")]
  DB --> MY
  TC -- "JSON 1 dòng/message" --> RUN
  CH -- "broadcast / sendToUser" --> TC
  UD -. "UDP multicast, đi thẳng client ↔ client" .-> UD
```

## Quan sát server (Server Console)

| Thành phần | Việc |
|---|---|
| `server.observe.ServerEventBus.publish` | Gọi từ thread mạng (`ClientHandler`, `ServerManager`, `ServerRuntime`); chỉ `offer` vào queue 5.000, đầy thì tăng `dropped` — **không chặn thread mạng** |
| `server.ui.ServerConsoleController.drainEvents` | `Timeline` 200 ms, lấy tối đa 200 sự kiện, chạy trên FX thread |
| `ActivityLogView` / `StatusBarView` / `OnlineUsersView` | Bảng hoạt động (lọc, tìm, ẩn nội dung) · đếm + uptime · bảng online từ `ServerManager.snapshotOnline()` |
| `ServerConsoleController.onStartServer` → `ServerRuntime.start(port)` | Bind port (mặc định 8888), báo `SERVER_ERROR` nếu port bị chiếm |
| `ServerRuntime.stop` → `ServerManager.resetForRestart` | Đóng cổng, đóng mọi phiên, xoá map static để Start lại sạch |

Server console **không** đi qua TCP và **không** đổi `MessageType`: nó chỉ đọc trạng thái trong cùng tiến trình.
Chế độ `--headless` bật `ServerEventBus.setMirrorToConsole(true)` để sự kiện ra stdout thay vì cửa sổ.

## 6 luồng chính

| # | Luồng | Chuỗi gọi thật |
|---|---|---|
| 1 | **Đăng nhập / đăng ký** | `LoginController` → `TCPConnection.sendMessage(LOGIN)` → `ClientHandler.handleMessage` → `handleLogin` → `UserRepo.findByUsername` → `BCrypt.checkpw` → `LOGIN_RESP` → `ServerManager.registerUser` → `broadcastOnlineUsers` → `ONLINE_USERS_UPDATE` → `MainController` → `ClientMain.switchScene("main.fxml")` |
| 2 | **Chat (DM/Group)** | `MainController` → `TCPConnection.sendMessage(SEND_DM / SEND_GROUP_MSG)` → `ClientHandler.handleChatMessage` → `MessageRepo.saveMessage` → `NEW_MESSAGE_NOTIFY` (broadcast General, hoặc `sendToUsers(groupMembers)`) → `MainController` → dựng `ChatTextMessage` |
| 3 | **Upload file** | `MainController` → `UPLOAD_FILE_INIT` → `ClientHandler.handleUploadInit` → `FileRepo.saveFileMetadata` → `UPLOAD_FILE_RESP{fileId}` → `MainController` cắt file thành chunk 512 KiB → `FILE_CHUNK`× N → `ClientHandler.handleFileChunk` (`Files.write APPEND`) → `FILE_UPLOAD_COMPLETE` → `ServerManager.broadcast(FILE_UPLOAD_NOTIFY)` |
| 4 | **Download file** | `ChatFileMessageController` / `ChatImageMessageController` / `ChatAudioMessageController` → `DOWNLOAD_FILE_REQ{fileId}` → `ClientHandler.handleDownloadReq` → `FileRepo.getFileMetadata` → `Files.readAllBytes` → `DOWNLOAD_FILE_RESP{data}` → `MainController` → ghi vào `client_downloads/` |
| 5 | **Go Live (group)** | `MainController` → `STREAM_START` → `ClientHandler.handleStreamStart` → `ServerManager.getMulticastIpForChannel(groupId)` + `assignSenderId` → `STREAM_STARTED{multicastIp,port,senderId}` → mọi client `udp.UDPStreamReceiver` join group; người share: `ScreenCaptureThread` → `UDPStreamSender` |
| 6 | **Call 1-1 (DM)** | `MainController` → `CALL_REQUEST` → `ClientHandler.handleCallRequest` → `CALL_INCOMING` → bên nhận `CALL_ACCEPT` → `handleCallAccept` → `STREAM_STARTED` **hai payload** (:396 cho caller, :407 cho receiver) → hai bên chạy sender + receiver; kết thúc: `STREAM_STOP` → `removeActiveStreamer` → `STREAM_STOPPED` |

## Đọc file này khi nào

- Trước khi sửa `ClientHandler`, `MainController`, hoặc bất kỳ `MessageType` nào.
- Khi cần trả lời "dữ liệu này đi từ đâu tới đâu" (thuyết trình, debug LAN, review).
- Chi tiết từng message: `docs/flows/message-catalog.md`.

## Đã biết là sai / chưa hoàn chỉnh

Xem mục cuối của `docs/flows/message-catalog.md` — hiện có: `STREAM_STARTED` mang 4 nghĩa, 6 `MessageType` chết, `FILE_UPLOAD_NOTIFY` không có case xử lý ở client, `ERROR` bị bỏ qua sau login.
