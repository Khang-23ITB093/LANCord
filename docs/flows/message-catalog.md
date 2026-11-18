# Catalog 35 `MessageType`

> Nguồn: `common/protocol/MessageType.java`. Đối chiếu code ngày **2026-11-04** @ `669ea06`.
> Cột "Xử lý tại" là **case/thân hàm thật** trong `ClientHandler.handleMessage` hoặc `MainController.handleMessage`.
> Kiểm không lệch: số dòng bảng phải bằng số hằng của enum —

```powershell
(Select-String -Path src\main\java\edu\vku\lancord\common\protocol\MessageType.java -Pattern '^\s+[A-Z][A-Z0-9_]+').Count   # phải = 35
```

| # | MessageType | Hướng | Gửi từ | Xử lý tại | Trạng thái |
|---|---|---|---|---|---|
| 1 | `LOGIN` | C→S | `LoginController.handleLogin` | `ClientHandler.handleLogin` | OK |
| 2 | `LOGIN_RESP` | S→C | `ClientHandler.handleLogin` | `LoginController` | OK |
| 3 | `REGISTER` | C→S | `LoginController.handleRegister` | `ClientHandler.handleRegister` | OK |
| 4 | `REGISTER_RESP` | S→C | `ClientHandler.handleRegister` | `LoginController` | OK |
| 5 | `ONLINE_USERS_UPDATE` | S→C (all) | `ServerManager.broadcastOnlineUsers` | `MainController.handleMessage` | OK |
| 6 | `CREATE_GROUP` | — | **không có ai gửi** | `ClientHandler.handleCreateGroup` | 🔴 CHẾT |
| 7 | `CREATE_GROUP_RESP` | S→C | `ClientHandler.handleCreateGroup` | **client không có case** | 🔴 CHẾT |
| 8 | `GROUP_INVITE` | — | **không có ai gửi** | `ClientHandler.handleGroupInvite` | 🔴 CHẾT |
| 9 | `GROUP_INVITE_RESP` | S→C | `ClientHandler.handleGroupInvite` | **client không có case** | 🔴 CHẾT |
| 10 | `CREATE_CHANNEL` | — | **không có ai gửi** | `ClientHandler.handleCreateChannel` | 🔴 CHẾT |
| 11 | `CREATE_CHANNEL_RESP` | S→C | `ClientHandler.handleCreateChannel` | **client không có case** | 🔴 CHẾT |
| 12 | `SEND_DM` | C→S | `MainController.sendChatMessage` | `ClientHandler.handleChatMessage` | OK |
| 13 | `SEND_GROUP_MSG` | C→S | `MainController.sendChatMessage` | `ClientHandler.handleChatMessage` | OK |
| 14 | `NEW_MESSAGE_NOTIFY` | S→C (broadcast/members) | `ClientHandler.handleChatMessage` | `MainController.handleMessage` | OK |
| 15 | `UPLOAD_FILE_INIT` | C→S | `MainController` (upload) | `ClientHandler.handleUploadInit` | OK |
| 16 | `UPLOAD_FILE_RESP` | S→C | `ClientHandler.handleUploadInit` | `MainController.handleMessage` | OK |
| 17 | `FILE_CHUNK` | C→S | `MainController` (upload) | `ClientHandler.handleFileChunk` | OK |
| 18 | `FILE_UPLOAD_COMPLETE` | C→S | `MainController` (upload) | `ClientHandler.handleFileChunk` (kết thúc) | OK |
| 19 | `FILE_UPLOAD_NOTIFY` | S→C (broadcast) | `ClientHandler.handleFileChunk` | **client không có case** | ⚠️ BỊ BỎ QUA |
| 20 | `DOWNLOAD_FILE_REQ` | C→S | `ChatFile/ChatImage/ChatAudioMessageController` | `ClientHandler.handleDownloadReq` | OK |
| 21 | `DOWNLOAD_FILE_RESP` | S→C | `ClientHandler.handleDownloadReq` | `MainController.handleMessage` | OK (đọc cả file vào RAM) |
| 22 | `STREAM_START` | C→S | `MainController` (Go Live) | `ClientHandler.handleStreamStart` | OK |
| 23 | `STREAM_STARTED` | S→C | `ClientHandler` (**4 chỗ**) | `MainController.handleMessage` | 🔴 4 NGHĨA |
| 24 | `STREAM_STOP` | C→S | `MainController` | `ClientHandler.handleStreamStop` | OK |
| 25 | `STREAM_STOPPED` | S→C | `ClientHandler.handleStreamStop` | `MainController.handleMessage` | OK |
| 26 | `CALL_REQUEST` | C→S | `MainController` | `ClientHandler.handleCallRequest` | OK |
| 27 | `CALL_INCOMING` | S→C | `ClientHandler.handleCallRequest` | `MainController.handleMessage` | OK |
| 28 | `CALL_ACCEPT` | C→S | `MainController` | `ClientHandler.handleCallAccept` | OK |
| 29 | `CALL_REJECT` | C→S | `MainController` | `ClientHandler.handleCallReject` | OK |
| 30 | `CALL_REJECTED` | S→C | `ClientHandler.handleCallReject` | `MainController.handleMessage` | OK |
| 31 | `GET_CHAT_HISTORY` | C→S | `MainController` | `ClientHandler.handleGetChatHistory` | OK |
| 32 | `CHAT_HISTORY_RESP` | S→C | `ClientHandler.handleGetChatHistory` | `MainController.handleMessage` | OK |
| 33 | `GET_FILES_IN_CONTEXT` | C→S | `MainController` | `ClientHandler.handleGetFilesInContext` | OK |
| 34 | `FILES_IN_CONTEXT_RESP` | S→C | `ClientHandler.handleGetFilesInContext` | `MainController.handleMessage` | OK |
| 35 | `ERROR` | S→C | `ClientHandler` (6 chỗ) | `LoginController` **chỉ lúc login** | ⚠️ BỎ QUA sau login |

## Đã biết là sai / cần xử lý

1. **`STREAM_STARTED` mang 4 nghĩa** — `ClientHandler.handleStreamStart` (group go-live), `handleCallAccept` (2 payload: cho caller và cho receiver), `handleGetChatHistory` (join stream đang chạy). Client phải đoán bằng sentinel: `groupId == 0` → DM, `userId == -1` → viewer. Đề xuất tách type khi có ADR.
2. **6 type nhóm/kênh chết** (#6–#11): không có đường nào từ UI gửi, và client không có case nhận. Quyết định: xoá hay xây UI (đang mở).
3. **`FILE_UPLOAD_NOTIFY` không có case ở client** — server broadcast nhưng client bỏ qua; hiện UI chỉ cập nhật nhờ luồng khác. Cần hoặc thêm case, hoặc bỏ broadcast.
4. **`ERROR` bị bỏ qua sau login** — mọi lỗi server (exception handler, vượt hạn mức, mất DB) không hiện trên UI. Đã nằm trong Đợt 1.
5. **DM call dùng `callerId` làm `channelId`** (trùng không gian id với `groupId`) — đã có quyết định #5 trong `.agents/context/architecture.md`: đổi sang `DM_CHANNEL_OFFSET + userId`.

## Đối chiếu tài liệu cũ

`SYSTEM_ARCHITECTURE.md` còn 4 chỗ lệch code: số lượng type ghi "28" (#13, #76), "1 thread/client nên không block client khác" (#121 — sai vì broadcast ghi socket blocking trong `synchronized`), "DM có IP multicast riêng" (#432 — sai, dùng `callerId`), chữ ký constructor UDP thiếu tham số `localInterface` (#283–285). `UDP_P2P_FLOW.md` ghi chunk "60KB" (#41) trong khi code thật là 1388 B.
