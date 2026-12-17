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
| 35 | 2026-12-14 | Bổ sung 3 lớp bảo mật: (A) TLS 1.3/1.2 + TOFU pinning cho TCP Control Plane (`TlsConfig`, `TlsClientFactory`, tắt debug qua `LANCORD_TLS=false`/`-Dlancord.tls=false`); (B) AES-128-GCM mức frame cho UDP Multicast (`MediaCipher`, key 128-bit cấp/thu hồi theo phiên trong `ServerManager`, gửi qua field additive `mediaKey` ở `STREAM_STARTED`/`ROOM_STATE`); (C) `AuthRateLimiter` sliding-window chống brute-force `LOGIN`/`REGISTER`/`FORGOT_PASSWORD_REQ` | Trước đây TCP JSON (kể cả mật khẩu, OTP, file) và UDP multicast media truyền plaintext trên LAN, dễ bị nghe lén hoặc nối trộm multicast group và brute-force đăng nhập; yêu cầu không thêm dependency mới và giữ nguyên 88 `MessageType` + 12-byte `UDPHeader` | Server tự sinh `server_keystore.p12` (RSA 2048 qua `keytool`, đã ignore trong `.gitignore`) với mật khẩu từ env `LANCORD_TLS_PASSWORD` hoặc `Preferences`; Client pin SHA-256 fingerprint lần đầu (TOFU) và từ chối nếu cert đổi; UDP giữ `HEADER_SIZE=12` và drop gói sai key/tampered |
| 34 | 2026-11-30 | Xoá hoàn toàn UI v1 (`client.ui.*`, `client.ui.components.*`, FXML/CSS v1, `run-client-v1.bat`), đưa UI v2 thành giao diện client duy nhất | Toàn bộ luồng chat/call/file/room/auth/RBAC đã hoàn thiện và kiểm chứng trên UI v2; giữ song song UI v1 gây trùng lặp entrypoint và cấu hình module | `ClientMain` và `Launcher` khởi chạy thẳng `AppBootstrap.boot(stage)`; gỡ `exports/opens` cho `client.ui` và `client.ui.components` trong `module-info.java`; `java -jar target\LANCord.jar` mở trực tiếp UI v2 |
| 33 | 2026-11-30 | Đổi quy tắc **single-session (thay #8)**: từ chối đăng nhập mới khi user đang online; bỏ nhánh broadcast `groupId == 1` ở `ClientHandler`; thêm `FRIEND_REQUEST_CANCEL` & `GROUP_JOIN_CANCEL` (tổng 88 `MessageType`); đổi mật khẩu Settings không cần OTP; đổi email mới bắt buộc xác thực OTP email cũ (`verifyCurrent`); Group có `ownerAvatarPath` & conversation unread | Chủ dự án yêu cầu 1 account chỉ đăng nhập 1 nơi tại 1 thời điểm; chặn rò rỉ thông báo group #1 sang acc mới; hỗ trợ hủy request kết bạn/nhóm sau delay 3s; bảo mật đổi email & giản lược đổi mật khẩu khi đã đăng nhập | `ServerManager.registerUser` trả `false` khi socket cũ còn sống; `ClientHandler` gửi đúng thành viên trong DB; cập nhật `docs/flows/message-catalog.md` (+2 type) |
| 32 | 2026-11-25 | Thêm `TYPING_START`, `TYPING_STOP`, `MESSAGE_REACTION_REQ`, `MESSAGE_REACTION_NOTIFY` (tổng 86 `MessageType`) và bảng `message_reactions`; `LOGIN_RESP` trả `ProfileView`; `CHAT_HISTORY_RESP` kèm `peerLastReadMessageId` | Hoàn thiện thông báo đang nhập (cache RAM + throttle tránh tải server), thả 4 cảm xúc lưu bền vững MySQL, đồng bộ trạng thái `Đã gửi`/`Đã xem` và hiển thị email đã xác thực ngay từ khi đăng nhập | Cập nhật `schema.sql`, `migration/002_reactions.sql`, `docs/flows/message-catalog.md`; toàn bộ field mới mang tính additive nên client cũ bỏ qua an toàn |
| 31 | 2026-11-25 | Thêm `MessageType.ROOM_MEDIA_UPDATE` cho đồng bộ trạng thái Mic/Cam/Share đa room trên RAM; lưu thẻ lịch sử cuộc gọi DM qua tiền tố cấu trúc `::LANCORD_CALL::` trên `SEND_DM` (`kind='TEXT'`) | Các phòng họp tự tạo (`ROOM`) cần broadcast trạng thái media realtime cho mọi máy trong LAN; thẻ lịch sử cuộc gọi cần hiện ngay ở cả 2 máy và lưu bền vững vào MySQL mà không phải chạy `ALTER TABLE` phá vỡ DB sẵn có | Tổng `MessageType` **82**; cập nhật `docs/flows/message-catalog.md`. `GroupHandler` tự suy ra `groupId` từ `ChannelRepo` để không bị kẹt khi client gửi `groupId=0`. |
| 30 | 2026-11-18 | Thêm **`FileApi`** (upload chunk 512 KiB, download, list, onFileReceived) và **`MediaEngine`** (`ui.v2.media`) cho UI v2, dùng lại `client.udp` + `client.media` của v1; avatar upload qua `UPLOAD_FILE_INIT` + `AVATAR_SET`, client cache ảnh ở `client_downloads/<user>/avatars` (`AvatarCache`) | Chủ dự án phản hồi: UI v2 chưa gửi file/ảnh/audio, chưa gọi điện/share màn hình, avatar không đổi được. Toàn bộ hạ tầng UDP/capture đã có ở v1 nhưng bị khoá trong `MainController` | **Không đổi wire protocol** (dùng `UPLOAD_FILE_INIT/FILE_CHUNK/DOWNLOAD_FILE_REQ/GET_FILES_IN_CONTEXT/STREAM_*/CALL_*` sẵn có). `ui.v2` vẫn không mở Socket trực tiếp — chỉ `MediaEngine` dùng `UDPStreamSender/Receiver`. Avatar máy khác: server trả path trong `server_storage` nên hiện chữ cái đầu cho tới khi có cơ chế tải avatar qua file id |
| 29 | 2026-11-18 | **Bỏ chế độ preview** của UI v2: entry point luôn vào màn đăng nhập, không gán `MockData.CURRENT_USER`; xoá `SnapshotRunner` và 4 `*LogicVerifier` | Chủ dự án: chạy app phải là app thật, không phải bản dựng sẵn; các verifier cũ chỉ roundtrip tên enum nên tạo cảm giác "đã test" sai sự thật | Thêm `client/ui/v2/app/{AppBootstrap,ConnectionManager,BackendProvider,ServerConfig}`. `MockBackend`/`MockData` còn file nhưng **không còn đường chạy**. Bằng chứng verify chuyển sang `tools/smoke-protocol.ps1` (14 check) + `dev/ClientSmokeRunner` (6 check) |
| 28 | 2026-11-18 | Thêm 3 `MessageType`: `GROUP_JOIN_REQUESTS_REQ/RESP` và `CHANNEL_CREATE`; sửa `GET_CHAT_HISTORY` nhận **cả** `contextId` (v1) và `receiverId` (v2) | UI cần tab "Join requests" và dialog "Create room"; server đã có `GroupRepo.getJoinRequests` + `ChannelRepo.createChannel` nhưng thiếu đường gọi. Lỗi cũ: v2 gửi `receiverId` → server NPE → `Internal server error` | Tổng `MessageType` **81**. `CREATE_CHANNEL` (cũ, v1) giữ nguyên; `CHANNEL_CREATE` trả `{groupId, channel}` + broadcast `CHANNEL_LIST_RESP`. Thêm `GroupAdminApi` (client) cho duyệt/kick/settings/tạo kênh/tạo group/mời |
| 27 | 2026-11-18 | Triển khai **VoiceRecorder** (`TargetDataLine` 16kHz mono WAV <=60s) và chuẩn hoá **Sticker messages** (`kind='STICKER'`), giữ đồng tồn tại song song UI v1 & UI v2 qua `-Dlancord.ui=v2` | Hoàn thiện P11: ghi âm voice note trực tiếp bằng Java Sound không phụ thuộc thư viện ngoài; hỗ trợ tin nhắn sticker; giữ 100% UI v1 để người dùng nghiệm thu song song trước khi quyết định chuyển đổi | Tạo `VoiceRecorder.java` (<=200 dòng); `MediaLogicVerifier` kiểm thử format WAV và sticker dispatch; UI v1 hoàn toàn nguyên vẹn |
| 26 | 2026-11-18 | Triển khai **BitSet(255) Multicast Engine & RAM RoomState**, bổ sung **MessageType nhóm Groups/Rooms**, tách `GroupHandler` | Hoàn thiện P10: cấp phát và thu hồi IP multicast an toàn theo namespace `"DM:min_max"` và `"CH:channelId"` (ADR #22), quản lý phòng thoại/video trực tiếp trên RAM | Thêm 15 `MessageType` nhóm Group & Room; ServerManager thu hồi IP khi client leave/ngắt kết nối |
| 25 | 2026-11-18 | Bổ sung **MessageType nhóm Friends & Unread**, tách `FriendHandler` và `ConversationHandler` | Triển khai P9 (kết bạn 2 chiều, unread tracking `conversation_reads`, read receipts "Seen"); giữ `ClientHandler` phân quyền rõ ràng | Thêm 10 `MessageType` (`USER_SEARCH_REQ/RESP`, `FRIEND_REQUEST_SEND`, `FRIEND_REQUEST_NOTIFY`, `FRIEND_RESPOND`, `FRIEND_LIST_REQ/RESP`, `GET_CONVERSATIONS`, `CONVERSATIONS_RESP`, `MARK_READ`, `READ_RECEIPT`, `UNREAD_UPDATE`) |
| 24 | 2026-11-18 | Bổ sung **MessageType nhóm Account** & schema `verification_codes`, nâng cấp `users`; tách `AccountHandler` độc lập khỏi `ClientHandler` | Triển khai P8 (logic tài khoản, OTP email, đổi/quên mật khẩu, cập nhật profile); giữ `ClientHandler` không phình vượt trần 500 dòng | Thêm 9 `MessageType` (`PROFILE_UPDATE`, `PROFILE_UPDATE_RESP`, `EMAIL_BIND_REQ`, `EMAIL_BIND_SENT`, `EMAIL_BIND_VERIFY`, `PASSWORD_CHANGE_REQ`, `PASSWORD_CHANGE_VERIFY`, `FORGOT_PASSWORD_REQ`, `FORGOT_PASSWORD_VERIFY`, `AVATAR_SET`); tạo migration `001_ui_v2.sql` |
| 23 | 2026-11-18 | **Cắt scope UI sau review**: 24 màn → **13 màn** (+8 overlay, 6 dialog); gộp Settings (Profile/Security/Preferences), gộp Group page (Overview/Members/Requests/Rooms/Settings), bỏ wizard 3 bước, bỏ `AvatarCropDialog` tương tác (center-crop), bỏ P12 (reaction/typing), không dùng ảnh mockup làm cổng duyệt | Reviewer: scope quá rộng cho đồ án 1 người; ảnh AI không khớp layout engine JavaFX và tốn thời gian | `wireframes.md` giữ chi tiết nội bộ nhưng 4 màn cũ thành **tab** của 1 page; `screens-map.md` còn 13 route; P12 chuyển backlog |
| 22 | 2026-11-18 | Cấp IP multicast: pool `BitSet(255)` cho `230.0.0.1–254`, **thu hồi** khi `ROOM_LEAVE`/disconnect/`STREAM_STOP`, key tách namespace `"DM:minId_maxId"` và `"CH:channelId"` | Nợ #4 (DM trùng dải với channel) + #6 (không thu hồi, wrap 254) — chỉ cần 2–3 room là đụng IP với DM call | Sửa `ServerManager` ở P10; header UDP 12 byte **không đổi**; client phải gửi đúng `groupId`/`contextType` (sửa cả 2 phía theo #5) |
| 21 | 2026-11-18 | Gửi mail bằng **SMTP client tự viết** (`SSLSocket` 465 + `AUTH LOGIN`, `server.mail`, ~120 dòng); **không** thêm `jakarta.mail`/`angus-mail`; dev-mode in OTP ra Server Console khi chưa cấu hình | Reviewer: `angus-mail` dùng ServiceLoader dễ gãy khi shade fat JAR + JPMS; đồng thời tránh phải duyệt dependency mới | **Thay #16**. `module-info` không cần `requires` mới. Thêm tab SMTP trong server console (vẫn theo #18). Fallback nếu Gmail bắt buộc OAuth: xin duyệt lại |
| 20 | 2026-11-18 | `api/*` có **2 chiều**: request–response (callback) **và** `EventSubscription subscribe(...)` trả `AutoCloseable`; `ViewRouter` gọi `onDispose()` khi rời route để huỷ subscription + đóng media | Reviewer: seam chỉ request–response không đáp ứng `NEW_MESSAGE_NOTIFY`, `ROOM_STATE`, `CALL_INCOMING`, `UNREAD_UPDATE`; nếu để P8 mới sửa thì phải đập lại toàn bộ controller | Bổ sung cho #12. Mỗi page giữ `List<EventSubscription>`; test bắt buộc: chuyển route 10 lần không nhân đôi listener/tin nhắn |
| 19 | 2026-11-18 | Reaction (thả tim/icon) + typing indicator đưa vào **P12 optional**, không thuộc scope bắt buộc | Chủ dự án muốn bổ sung nếu còn thời gian; giữ tiến độ đồ án | Schema `message_reactions` để sẵn trong migration, `TYPING_START/STOP` chưa làm. Không chặn P1–P11 |
| 18 | 2026-11-18 | Cấu hình SMTP nằm trong **server console**; thao tác (test/gửi) đi qua `server.core.ServerRuntime`, không để `server.ui` gọi thẳng `server.mail` hay mở Socket | Chủ dự án muốn nhập App Password + nút kiểm tra ngay trong UI server; luật "`server.ui` không mở Socket, không gọi Repo" phải giữ | Thêm tab SMTP trong `server-console.fxml`; `server.mail.MailService` là bean nội bộ của core; `ServerRuntime` có `applySmtp()`/`testSmtp()` |
| 17 | 2026-11-18 | Cờ dev `--ui-shot` xuất PNG từng route vào `build/ui-shots/` bằng `Node.snapshot` | Cần bằng chứng ảnh cho mỗi phase duyệt UI mà không phụ thuộc chụp màn hình thủ công | Chỉ chạy khi bật cờ; không ảnh hưởng bản phát hành; dùng để verify FXML/CSS |
| 16 | 2026-11-18 | Gửi mail dùng `jakarta.mail` + `angus-mail` (dependency **mới**), Gmail **App Password**, credential từ server console/`Preferences` hoặc env `LANCORD_SMTP_*` | Chủ dự án chọn "dễ triển khai, không lỗi"; thư viện chuẩn ít bug hơn tự viết SMTP | Cần duyệt dependency + `requires jakarta.mail`; `.m2` mới có `jakarta.mail-api 2.1.3`, phải tải implementation. Fallback: SMTP thuần `SSLSocket` nếu JPMS vướng |
| 15 | 2026-11-18 | UI v2 **tiếng Anh**, không dùng `ResourceBundle` | Chủ dự án chọn; giảm 1 lớp cho đồ án | Không có `.properties`; copy nằm trong FXML theo `wireframes.md` |
| 14 | 2026-11-18 | **Room = `channels.kind='ROOM'`**; mỗi room dùng IP multicast **cấp theo channel** (cơ chế `getMulticastIpForChannel` sẵn có) | Không phải đổi header UDP 12 byte hay layout gói; room vẫn có địa chỉ riêng như yêu cầu | `channels` thêm `kind/is_private/topic/position`; `STREAM_START` giữ nguyên payload; phải xử lý giới hạn cấp phát 254 IP (P10) |
| 13 | 2026-11-18 | Điều hướng bằng `ViewRouter` + `StackPane` host; route = FXML + controller; `push/pop` cho trang và overlay | Cần nhiều trang, nhiều vùng, không load lại `Scene`; tránh tái diễn file UI khổng lồ | Mỗi vùng 1 controller ≤ 250 dòng; `module-info` phải `opens` package chứa FXML |
| 12 | 2026-11-18 | **Service seam**: `client.ui.v2` chỉ gọi interface `ui.v2.api.*` (callback chạy trên FX thread); `mock.MockBackend` cho UI tĩnh, `net.NetworkBackend` cho thật (P8+) | Chủ dự án yêu cầu làm UI tĩnh trước, nối logic sau; seam giữ chữ ký ổn định để P8 chỉ đổi 1 dòng wiring | `client.ui` vẫn không mở Socket (net package bọc `TCPConnection`); controller không import `Message`/`MessageType` |
| 11 | 2026-11-18 | UI v2 làm **song song** trong `client/ui/v2/**`, bật bằng `-Dlancord.ui=v2`; UI cũ giữ nguyên tới P11 | Không được làm hỏng chat/gọi/file đang chạy khi refactor giao diện | `module-info` thêm `exports/opens` cho `client.ui.v2.*`; xoá `MainController`/`main.fxml`/`discord-theme.css` ở P11 **cần duyệt xoá** |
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
