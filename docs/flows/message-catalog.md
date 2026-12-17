# Catalog 35 `MessageType`

> **Cập nhật 2026-11-18:** UI v2 thêm **46 type** (tổng **81**). Bảng dưới chỉ mô tả 35 type v1; xem mục cuối file "UI v2 — 46 type mới".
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
| 36 | `PROFILE_UPDATE` | C→S | `NetworkBackend.updateProfile` | `AccountHandler.handleProfileUpdate` | OK (UI v2) |
| 37 | `PROFILE_UPDATE_RESP` | S→C | `AccountHandler.handleProfileUpdate` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 38 | `EMAIL_BIND_REQ` | C→S | `NetworkBackend.requestEmailBind` | `AccountHandler.handleEmailBindReq` | OK (UI v2) |
| 39 | `EMAIL_BIND_SENT` | S→C | `AccountHandler.handleEmailBindReq` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 40 | `EMAIL_BIND_VERIFY` | C→S | `NetworkBackend.verifyEmailBind` | `AccountHandler.handleEmailBindVerify` | OK (UI v2) |
| 41 | `PASSWORD_CHANGE_REQ` | C→S | `NetworkBackend.requestPasswordChange` | `AccountHandler.handlePasswordChangeReq` | OK (UI v2) |
| 42 | `PASSWORD_CHANGE_VERIFY` | C→S | `NetworkBackend.changePassword` | `AccountHandler.handlePasswordChangeVerify` | OK (UI v2) |
| 43 | `FORGOT_PASSWORD_REQ` | C→S | `NetworkBackend.requestPasswordReset` | `AccountHandler.handleForgotPasswordReq` | OK (UI v2) |
| 44 | `FORGOT_PASSWORD_VERIFY` | C→S | `NetworkBackend.verifyPasswordReset` | `AccountHandler.handleForgotPasswordVerify` | OK (UI v2) |
| 45 | `AVATAR_SET` | C→S | `NetworkBackend.updateAvatar` | `AccountHandler.handleAvatarSet` | OK (UI v2) |
| 46 | `USER_SEARCH_REQ` | C→S | `NetworkBackend.searchUsers` | `FriendHandler.handleUserSearch` | OK (UI v2) |
| 47 | `USER_SEARCH_RESP` | S→C | `FriendHandler.handleUserSearch` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 48 | `FRIEND_REQUEST_SEND` | C→S | `NetworkBackend.sendFriendRequest` | `FriendHandler.handleFriendRequestSend` | OK (UI v2) |
| 49 | `FRIEND_REQUEST_NOTIFY` | S→C | `FriendHandler.handleFriendRequestSend` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 50 | `FRIEND_RESPOND` | C→S | `NetworkBackend.respondFriendRequest` | `FriendHandler.handleFriendRespond` | OK (UI v2) |
| 51 | `FRIEND_LIST_REQ` | C→S | `NetworkBackend.listFriends` | `FriendHandler.handleFriendList` | OK (UI v2) |
| 52 | `FRIEND_LIST_RESP` | S→C | `FriendHandler.handleFriendList` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 53 | `GET_CONVERSATIONS` | C→S | `NetworkBackend.loadConversations` | `ConversationHandler.handleGetConversations` | OK (UI v2) |
| 54 | `CONVERSATIONS_RESP` | S→C | `ConversationHandler.handleGetConversations` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 55 | `MARK_READ` | C→S | `NetworkBackend.markRead` | `ConversationHandler.handleMarkRead` | OK (UI v2) |
| 56 | `READ_RECEIPT` | S→C | `ConversationHandler.handleMarkRead` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 57 | `UNREAD_UPDATE` | S→C | `ConversationHandler.broadcastUnread` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 58 | `GROUP_SEARCH_REQ` | C→S | `NetworkBackend.searchGroups` | `GroupHandler.handleGroupSearch` | OK (UI v2) |
| 59 | `GROUP_SEARCH_RESP` | S→C | `GroupHandler.handleGroupSearch` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 60 | `GROUP_DETAIL_REQ` | C→S | `NetworkBackend.loadGroupDetail` | `GroupHandler.handleGroupDetail` | OK (UI v2) |
| 61 | `GROUP_DETAIL_RESP` | S→C | `GroupHandler.handleGroupDetail` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 62 | `GROUP_JOIN_REQ` | C→S | `NetworkBackend.joinGroup` | `GroupHandler.handleGroupJoin` | OK (UI v2) |
| 63 | `GROUP_JOIN_RESP` | S→C | `GroupHandler.handleGroupJoin` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 64 | `GROUP_JOIN_REQUEST_NOTIFY` | S→C | `GroupHandler.handleGroupJoin` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 65 | `GROUP_JOIN_DECISION` | C→S | `NetworkBackend.decideGroupJoin` | `GroupHandler.handleGroupJoinDecision` | OK (UI v2) |
| 66 | `GROUP_JOIN_DECISION_NOTIFY` | S→C | `GroupHandler.handleGroupJoinDecision` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 67 | `GROUP_MEMBERS_REQ` | C→S | `NetworkBackend.loadGroupMembers` | `GroupHandler.handleGroupMembers` | OK (UI v2) |
| 68 | `GROUP_MEMBERS_RESP` | S→C | `GroupHandler.handleGroupMembers` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 69 | `GROUP_KICK` | C→S | `NetworkBackend.kickMember` | `GroupHandler.handleGroupKick` | OK (UI v2) |
| 70 | `GROUP_KICK_NOTIFY` | S→C | `GroupHandler.handleGroupKick` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 71 | `GROUP_LEAVE` | C→S | `NetworkBackend.leaveGroup` | `GroupHandler.handleGroupLeave` | OK (UI v2) |
| 72 | `GROUP_MEMBER_LEFT` | S→C | `GroupHandler.handleGroupLeave` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 73 | `GROUP_SETTINGS_UPDATE` | C→S | `NetworkBackend.updateGroupSettings` | `GroupHandler.handleGroupSettingsUpdate` | OK (UI v2) |
| 74 | `CHANNEL_LIST_REQ` | C→S | `NetworkBackend.listChannels` | `GroupHandler.handleChannelList` | OK (UI v2) |
| 75 | `CHANNEL_LIST_RESP` | S→C | `GroupHandler.handleChannelList` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 76 | `ROOM_JOIN` | C→S | `NetworkBackend.joinRoom` | `GroupHandler.handleRoomJoin` | OK (UI v2) |
| 77 | `ROOM_LEAVE` | C→S | `NetworkBackend.leaveRoom` | `GroupHandler.handleRoomLeave` | OK (UI v2) |
| 78 | `ROOM_STATE` | S→C | `GroupHandler.broadcastRoomState` | `NetworkBackend.onMessageReceived` | OK (UI v2) |
| 79 | `ROOM_MEDIA_UPDATE` | C→S | `NetworkBackend.updateRoomMedia` | `GroupHandler.handleRoomMediaUpdate` | OK (UI v2, ADR #31) |

## Đã biết là sai / cần xử lý

1. **`STREAM_STARTED` mang 4 nghĩa** — `ClientHandler.handleStreamStart` (group go-live), `handleCallAccept` (2 payload: cho caller và cho receiver), `handleGetChatHistory` (join stream đang chạy). Client phải đoán bằng sentinel: `groupId == 0` → DM, `userId == -1` → viewer. Đề xuất tách type khi có ADR.
2. **6 type nhóm/kênh chết** (#6–#11): không có đường nào từ UI gửi, và client không có case nhận. Quyết định: xoá hay xây UI (đang mở).
3. **`FILE_UPLOAD_NOTIFY` không có case ở client** — server broadcast nhưng client bỏ qua; hiện UI chỉ cập nhật nhờ luồng khác. Cần hoặc thêm case, hoặc bỏ broadcast.
4. **`ERROR` bị bỏ qua sau login** — mọi lỗi server (exception handler, vượt hạn mức, mất DB) không hiện trên UI. Đã nằm trong Đợt 1.
5. **DM call dùng `callerId` làm `channelId`** (trùng không gian id với `groupId`) — đã có quyết định #5 trong `.agents/context/architecture.md`: đổi sang `DM_CHANNEL_OFFSET + userId`.

## Đối chiếu tài liệu cũ

`SYSTEM_ARCHITECTURE.md` còn 4 chỗ lệch code: số lượng type ghi "28" (#13, #76), "1 thread/client nên không block client khác" (#121 — sai vì broadcast ghi socket blocking trong `synchronized`), "DM có IP multicast riêng" (#432 — sai, dùng `callerId`), chữ ký constructor UDP thiếu tham số `localInterface` (#283–285). `UDP_P2P_FLOW.md` ghi chunk "60KB" (#41) trong khi code thật là 1388 B.

---

## UI v2 — 53 type mới (2026-11-18 → 2026-11-30, ADR #28 + #31 + #32 + #33)

Enum hiện có **88** hằng. Kiểm nhanh:

```powershell
(Select-String -Path src\main\java\edu\vku\lancord\common\protocol\MessageType.java -Pattern '^\s+[A-Z][A-Z0-9_]+').Count   # = 88
```

| Nhóm | Số type | Xử lý tại server | Ghi chú |
|---|---:|---|---|
| Account | 10 | `AccountHandler` (`PROFILE_UPDATE`, `EMAIL_BIND_*`, `PASSWORD_CHANGE_*`, `FORGOT_PASSWORD_*`, `AVATAR_SET`, `PROFILE_UPDATE_RESP`) | `EMAIL_BIND_*` hỗ trợ `verifyCurrent: true` để xác thực email cũ trước khi đổi email mới; `PASSWORD_CHANGE_VERIFY` hỗ trợ `{currentPassword, newPassword}` trực tiếp; `LOGIN_RESP` trả `ProfileView` |
| Friends & Directory | 8 | `FriendHandler` | `USER_SEARCH_*`, `FRIEND_REQUEST_SEND/CANCEL/NOTIFY`, `FRIEND_RESPOND`, `FRIEND_LIST_*` |
| Conversations & Unread | 5 | `ConversationHandler` | `GET_CONVERSATIONS`, `CONVERSATIONS_RESP` (cả DM + GROUP), `MARK_READ` (DM + GROUP), `READ_RECEIPT`, `UNREAD_UPDATE` (DM + GROUP) |
| Groups & Channels | 20 | `GroupHandler` | Gồm `GROUP_JOIN_REQUESTS_REQ/RESP`, `CHANNEL_CREATE`, `GROUP_JOIN_CANCEL` (ADR #33) |
| Rooms & Media | 4 | `GroupHandler` + `ServerManager` | `ROOM_JOIN`, `ROOM_LEAVE`, `ROOM_STATE` (payload lồng `roomState`, kèm trường additive tuỳ chọn `peerIps` cho fallback P2P UDP unicast — ADR #35, và `mediaKey` Base64 AES-128-GCM — ADR #36), `ROOM_MEDIA_UPDATE` (ADR #31) |
| Streaming & Call | 9 | `ClientHandler` + `ServerManager` | `STREAM_START`, `STREAM_STARTED` (kèm trường additive tuỳ chọn `peerIp` cho DM call — ADR #35, và `mediaKey` Base64 AES-128-GCM — ADR #36), `STREAM_STOP`, `STREAM_STOPPED`, `CALL_REQUEST`, `CALL_INCOMING`, `CALL_ACCEPT`, `CALL_REJECT`, `CALL_REJECTED` |
| Chat v2 (mở rộng) | 2 | `ClientHandler.handleChatMessage` | `SEND_DM`/`SEND_GROUP_MSG` nhận thêm `kind` (`TEXT`/`STICKER`); `CHAT_HISTORY_RESP` trả kèm `peerLastReadMessageId` + `reactions` |
| Interactive Chat (ADR #32/#33) | 4 | `ClientHandler` + `ReactionRepo` + `ServerManager` | `TYPING_START` / `TYPING_STOP` (RAM cache + throttle 2s, 0 DB query); `MESSAGE_REACTION_REQ` / `MESSAGE_REACTION_NOTIFY` (kèm `reactorId`, `reactorName`, `reaction`, `added`) |

**Bảo mật vận chuyển (ADR #36, 2026-12-17):** Toàn bộ control plane JSON chạy trên **TCP + TLS 1.3/1.2** (`TlsConfig` / `TlsClientFactory` với TOFU SHA-256 certificate pinning). `STREAM_STARTED` (cả 4 ngữ cảnh) và `ROOM_STATE` (khi cấp/còn transport) bổ sung field additive `mediaKey` (Base64 128-bit) để mã hoá frame UDP (cả multicast và P2P unicast fallback) bằng **AES-128-GCM** (`MediaCipher`), giữ nguyên 88 `MessageType` và header UDP 12 byte.

**Sửa lỗi tương thích:** `GET_CHAT_HISTORY` giờ đọc `contextId` **hoặc** `receiverId`. Trước 2026-11-18, client v2 gửi `receiverId` nhưng server đọc `contextId` → NPE → trả `ERROR "Internal server error"` khiến lịch sử chat không tải được.

**Client tương ứng:** `ui/v2/net/NetworkBackend` (request–response + `EventSubscription`) và `ui/v2/net/BackendMessageRouter` (dispatch response/push). Type v1 giữ nguyên tên và nghĩa.
