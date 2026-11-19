# Contracts — dữ liệu & JSON (FREEZE trước P1)

> **Hợp đồng đóng băng** cho UI v2 ↔ server. Mọi controller, `MockData` và `Repo` phải bám file này.
> Đổi bất kỳ tên field/JSON key/cột nào ở đây = **ADR mới + cập nhật `docs/flows/message-catalog.md`** trước khi sửa code.
> Ngày freeze: 2026-11-18 · Người freeze: dsh · Duyệt: Khang (reviewer GO CÓ ĐIỀU KIỆN, điều kiện "freeze contract trước MockData").

---

## 0. Quy tắc chung (không thương lượng)

| Quy tắc | Chi tiết |
|---|---|
| JSON | **camelCase**, sinh từ getter Jackson. Không tự đặt tên khác trong payload |
| DB | **snake_case**, là nguồn duy nhất ở `schema.sql` + `migration/001_ui_v2.sql` |
| Thời gian | `java.sql.Timestamp` → Jackson ghi **epoch millis (number)**. Client đọc `new Date(json.asLong())` |
| Enum trên wire | **String IN HOA**: `"DM"`, `"GROUP"`, `"TEXT"`, `"ROOM"`, `"OPEN"`, `"APPROVAL"`, `"INVITE_ONLY"`, `"OWNER"`, `"ADMIN"`, `"MEMBER"`, `"ACTIVE"`, `"PENDING"`, `"BANNED"`, `"TEXT"`, `"STICKER"` |
| `id` | giữ **`int`** (không đổi sang long) để tương thích client cũ |
| Tương thích | Field mới **additive**; client bản cũ bỏ qua field lạ (`FAIL_ON_UNKNOWN_PROPERTIES=false`), enum lạ → `null` |
| Bảo mật | `passwordHash` **@JsonIgnore vĩnh viễn**; `email` **không** được nằm trong object broadcast (`ONLINE_USERS_UPDATE`). Email chỉ trả trong `ProfileView` cho chính chủ |
| Wrapper | Payload luôn là object phẳng, **không** bọc `{data: …}` |
| Giới hạn | xem §6 |

---

## 1. DTO dùng cho UI v2

Ký hiệu: `?` = có thể null/vắng mặt. Tất cả DTO ở `common.model` để `client.ui` không tự định nghĩa lại.

### 1.1 `User` (mở rộng — dùng broadcast)
| Field Java | JSON | DB | Ghi chú |
|---|---|---|---|
| `int id` | `id` | `users.id` | |
| `String username` | `username` | `users.username` | @handle, unique |
| `String displayName` | `displayName` | `users.display_name` | `null` → UI fallback về `username` |
| `String avatarPath` | `avatarPath` | `users.avatar_path` | `null` → initials |
| `Timestamp createdAt` | `createdAt` | `users.created_at` | |

### 1.2 `ProfileView` (chỉ trả cho chính chủ)
`User` + `String email` (`users.email`) + `boolean emailVerified` (`users.email_verified`) + `String joinPolicyDefault`? **không** — chỉ 2 field trên.

### 1.3 `GroupSummary`
| Field | JSON | DB |
|---|---|---|
| `int id` | `id` | `chat_groups.id` |
| `String name` | `name` | `chat_groups.name` |
| `String description` | `description` | `chat_groups.description` |
| `String avatarPath` | `avatarPath` | `chat_groups.avatar_path` |
| `String joinPolicy` | `joinPolicy` | `chat_groups.join_policy` |
| `boolean isPublic` | `isPublic` | `chat_groups.is_public` |
| `int memberCount` | `memberCount` | `COUNT(group_members WHERE status='ACTIVE')` |
| `int roomCount` | `roomCount` | `COUNT(channels WHERE kind='ROOM')` |
| `String membership` | `membership` | suy ra: `NONE`/`PENDING`/`MEMBER`/`OWNER`/`ADMIN` |

### 1.4 `GroupDetail` = `GroupSummary` + `int ownerId` + `String ownerName` + `List<ChannelItem> channels`

### 1.5 `ChannelItem`
| Field | JSON | DB |
|---|---|---|
| `int id` | `id` | `channels.id` |
| `int groupId` | `groupId` | `channels.group_id` |
| `String name` | `name` | `channels.name` |
| `String kind` | `kind` | `channels.kind` (`TEXT`/`ROOM`) |
| `String topic` | `topic` | `channels.topic` |
| `boolean isPrivate` | `isPrivate` | `channels.is_private` |
| `int position` | `position` | `channels.position` |
| `int memberCount` | `memberCount` | chỉ ROOM: số người đang trong room (RAM) |
| `int streamerCount` | `streamerCount` | chỉ ROOM: số người đang share/cam |

### 1.6 `ConversationItem` (sidebar + badge chưa đọc)
| Field | JSON | Nguồn |
|---|---|---|
| `String contextType` | `contextType` | `"DM"` hoặc `"GROUP"` |
| `int contextId` | `contextId` | userId (DM) hoặc channelId (GROUP) |
| `int groupId?` | `groupId` | GROUP: để điều hướng `app/group/:g/:c` |
| `String title` | `title` | DM: displayName đối phương · GROUP: `#`+channel hoặc tên group |
| `String avatarPath?` | `avatarPath` | |
| `String preview` | `preview` | 120 ký tự cuối của tin cuối |
| `Timestamp lastMessageAt` | `lastMessageAt` | |
| `int lastMessageId` | `lastMessageId` | |
| `int unreadCount` | `unreadCount` | `COUNT(messages WHERE type=? AND receiver_id=? AND id > last_read_message_id AND sender_id <> me)` |
| `boolean online` | `online` | DM: đối phương đang online |

### 1.7 `ChatMessage` (mở rộng — dùng cả `NEW_MESSAGE_NOTIFY` và history)
| Field | JSON | DB |
|---|---|---|
| `int id` | `id` | `messages.id` |
| `int senderId` | `senderId` | `messages.sender_id` |
| `String senderName` | `senderName` | join `users.username` (UI hiển thị) |
| `String senderDisplayName?` | `senderDisplayName` | join `users.display_name` |
| `String senderAvatarPath?` | `senderAvatarPath` | join `users.avatar_path` |
| `String type` | `type` | `messages.type` (`DM`/`GROUP`) |
| `int receiverId` | `receiverId` | `messages.receiver_id` (userId nếu DM, channelId nếu GROUP) |
| `String kind` | `kind` | `messages.kind` (`TEXT`/`STICKER`) — mới |
| `String content` | `content` | `messages.content` (sticker: id sticker) |
| `Timestamp createdAt` | `createdAt` | `messages.created_at` |

### 1.8 `MemberItem`
`int userId, String username, String displayName, String avatarPath, String role, String status, Timestamp joinedAt, boolean online`

### 1.9 `JoinRequestItem`
`int groupId, int userId, String username, String displayName, String avatarPath, Timestamp requestedAt`

### 1.10 `FriendItem`
`int userId, String username, String displayName, String avatarPath, boolean online, Timestamp since`

### 1.11 `FriendRequestItem`
`int requestId, int fromUserId, String username, String displayName, String avatarPath, Timestamp createdAt`

### 1.12 `NotificationItem`
`int id, String kind (MESSAGE|JOIN_REQUEST|JOIN_DECISION|FRIEND_REQUEST), String title, String body, Timestamp createdAt, boolean read, String contextType?, int contextId?`

### 1.13 `RoomState`
`int channelId, int groupId, List<RoomParticipant> participants, int sharingUserId` với `RoomParticipant = int userId, String username, String displayName, int senderId, boolean camOn, boolean micOn, boolean sharing`

---

## 2. MessageType mới — payload chính xác

> Cột "Response" ghi payload của `*_RESP`. Mọi lỗi dùng `ERROR` (payload là string như hiện tại).

### 2.1 Group
| MessageType | Hướng | Request keys | Response keys |
|---|---|---|---|
| `GROUP_SEARCH_REQ/RESP` | C→S / S→C | `query` (string, rỗng = tất cả), `onlyPublic` (bool) | `groups`: `GroupSummary[]` |
| `GROUP_DETAIL_REQ/RESP` | C→S / S→C | `groupId` | `GroupDetail` (flat, gồm `channels`) |
| `GROUP_JOIN_REQ/RESP` | C→S / S→C | `groupId` | `groupId`, `membership` (`MEMBER` hoặc `PENDING`) |
| `GROUP_JOIN_REQUEST_NOTIFY` | S→C (owner/admin) | — | `JoinRequestItem` |
| `GROUP_JOIN_DECISION` | C→S | `groupId`, `userId`, `approve` (bool) | — |
| `GROUP_JOIN_DECISION_NOTIFY` | S→C (requester) | — | `groupId`, `approved` (bool), `groupName` |
| `GROUP_MEMBERS_REQ/RESP` | C→S / S→C | `groupId` | `groupId`, `members`: `MemberItem[]` |
| `GROUP_KICK` | C→S | `groupId`, `userId` | — |
| `GROUP_KICK_NOTIFY` | S→C | — | `groupId`, `groupName` (tới người bị kick + broadcast `GROUP_MEMBER_LEFT`) |
| `GROUP_LEAVE` | C→S | `groupId` | — |
| `GROUP_MEMBER_LEFT` | S→C (member còn lại) | — | `groupId`, `userId`, `username` |
| `GROUP_SETTINGS_UPDATE` | C→S | `groupId`, `name?`, `description?`, `joinPolicy?`, `isPublic?`, `avatarFileId?` | `GroupDetail` |
| `GROUP_JOIN_REQUESTS_REQ/RESP` | C→S / S→C | `groupId` | `groupId`, `requests`: `JoinRequestItem[]` (rỗng nếu không có quyền) |
| `CHANNEL_CREATE` | C→S | `groupId`, `name`, `kind` (`TEXT`/`ROOM`), `isPrivate`, `topic?` | server broadcast `CHANNEL_LIST_RESP` + trả `CHANNEL_CREATE` `{groupId, channel}` |
| `CHANNEL_LIST_REQ/RESP` | C→S / S→C | `groupId` | `groupId`, `channels`: `ChannelItem[]` |
| `CHANNEL_CREATE` | C→S | `groupId`, `name`, `kind` (`TEXT`/`ROOM`), `isPrivate`, `topic?` | `ChannelItem` |
| `ROOM_JOIN` / `ROOM_LEAVE` | C→S | `channelId` | — |
| `ROOM_STATE` | S→C (member của group) | — | `RoomState` |

### 2.2 Friends
| MessageType | Hướng | Request keys | Response keys |
|---|---|---|---|
| `USER_SEARCH_REQ/RESP` | C→S / S→C | `query` | `users`: `User[]` (kèm `membership` không cần) |
| `FRIEND_REQUEST_SEND` | C→S | `userId` | — |
| `FRIEND_REQUEST_NOTIFY` | S→C | — | `FriendRequestItem` |
| `FRIEND_RESPOND` | C→S | `requestId`, `accept` (bool) | — |
| `FRIEND_LIST_REQ/RESP` | C→S / S→C | — | `friends`: `FriendItem[]`, `incoming`: `FriendRequestItem[]`, `outgoing`: `int[] userId` |

### 2.3 Chat / unread
| MessageType | Hướng | Request keys | Response keys |
|---|---|---|---|
| `GET_CONVERSATIONS` / `CONVERSATIONS_RESP` | C→S / S→C | — | `conversations`: `ConversationItem[]`, `totalUnread` (int) |
| `MARK_READ` | C→S | `contextType`, `contextId`, `lastMessageId` | — |
| `READ_RECEIPT` | S→C (đối phương DM) | — | `contextId`, `userId`, `lastMessageId`, `readAt` |
| `UNREAD_UPDATE` | S→C | — | `contextType`, `contextId`, `unreadCount` |

### 2.4 Account
| MessageType | Hướng | Request keys | Response keys |
|---|---|---|---|
| `PROFILE_UPDATE` / `PROFILE_UPDATE_RESP` | C→S / S→C | `displayName?`, `avatarFileId?` (int, từ upload sẵn có) | `ProfileView` |
| `EMAIL_BIND_REQ` | C→S | `email` | — (server gửi mã; response là `ERROR` hoặc `EMAIL_BIND_SENT`) |
| `EMAIL_BIND_SENT` | S→C | — | `maskedEmail`, `expiresInSec` |
| `EMAIL_BIND_VERIFY` | C→S | `code` | `ProfileView` |
| `PASSWORD_CHANGE_REQ` | C→S | `currentPassword` | `EMAIL_BIND_SENT`-like: `maskedEmail`, `expiresInSec` |
| `PASSWORD_CHANGE_VERIFY` | C→S | `code`, `newPassword` | — |
| `FORGOT_PASSWORD_REQ` | C→S | `username` | `maskedEmail`, `expiresInSec` |
| `FORGOT_PASSWORD_VERIFY` | C→S | `username`, `code`, `newPassword` | — |
| `AVATAR_SET` | C→S | `fileId` | `avatarPath` |

> `EMAIL_BIND_SENT` là MessageType riêng để UI biết "đã gửi mã, hiện đếm ngược" mà không cần phân biệt qua `ERROR`.

---

## 3. Bảng DB ↔ cột (migration `001_ui_v2.sql`)

```sql
ALTER TABLE users
  ADD COLUMN display_name   VARCHAR(64)  NULL,
  ADD COLUMN avatar_path    VARCHAR(255) NULL,
  ADD COLUMN email          VARCHAR(190) NULL,
  ADD COLUMN email_verified TINYINT(1)   NOT NULL DEFAULT 0,
  ADD COLUMN updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                                         ON UPDATE CURRENT_TIMESTAMP,
  ADD UNIQUE KEY uq_users_email (email);

ALTER TABLE chat_groups
  ADD COLUMN description VARCHAR(200) NULL,
  ADD COLUMN avatar_path VARCHAR(255) NULL,
  ADD COLUMN join_policy ENUM('OPEN','APPROVAL','INVITE_ONLY') NOT NULL DEFAULT 'OPEN',
  ADD COLUMN is_public   TINYINT(1) NOT NULL DEFAULT 1;

ALTER TABLE group_members
  ADD COLUMN role   ENUM('OWNER','ADMIN','MEMBER') NOT NULL DEFAULT 'MEMBER',
  ADD COLUMN status ENUM('ACTIVE','PENDING','BANNED') NOT NULL DEFAULT 'ACTIVE';

ALTER TABLE channels
  ADD COLUMN kind       ENUM('TEXT','ROOM') NOT NULL DEFAULT 'TEXT',
  ADD COLUMN is_private TINYINT(1) NOT NULL DEFAULT 0,
  ADD COLUMN topic      VARCHAR(255) NULL,
  ADD COLUMN position   INT NOT NULL DEFAULT 0;

ALTER TABLE messages
  ADD COLUMN kind ENUM('TEXT','STICKER') NOT NULL DEFAULT 'TEXT';

CREATE TABLE IF NOT EXISTS verification_codes (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  user_id     INT NOT NULL,
  purpose     ENUM('EMAIL','PASSWORD_CHANGE','PASSWORD_RESET') NOT NULL,
  target      VARCHAR(190) NOT NULL,
  code_hash   VARCHAR(255) NOT NULL,
  attempts    INT NOT NULL DEFAULT 0,
  expires_at  TIMESTAMP NOT NULL,
  consumed_at TIMESTAMP NULL,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_vc_user_purpose (user_id, purpose, created_at),
  CONSTRAINT fk_vc_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS friendships (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  requester_id INT NOT NULL,
  addressee_id INT NOT NULL,
  status       ENUM('PENDING','ACCEPTED','BLOCKED') NOT NULL DEFAULT 'PENDING',
  created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_friend_pair (requester_id, addressee_id),
  KEY idx_fr_addressee (addressee_id, status),
  CONSTRAINT fk_fr_requester FOREIGN KEY (requester_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_fr_addressee FOREIGN KEY (addressee_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS conversation_reads (
  user_id              INT NOT NULL,
  context_type         ENUM('DM','GROUP') NOT NULL,
  context_id           INT NOT NULL,
  last_read_message_id INT NOT NULL DEFAULT 0,
  updated_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, context_type, context_id),
  CONSTRAINT fk_cr_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
```

**Index bắt buộc cho unread** (đã có `idx_messages_type_receiver_time` ở schema cũ, thêm mới):
```sql
CREATE INDEX idx_messages_unread ON messages (type, receiver_id, sender_id, id);
```

**Bảng P12 (backlog, chưa dùng):**
```sql
CREATE TABLE IF NOT EXISTS message_reactions (
  message_id INT NOT NULL,
  user_id    INT NOT NULL,
  emoji      VARCHAR(16) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (message_id, user_id, emoji),
  CONSTRAINT fk_mr_msg  FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE,
  CONSTRAINT fk_mr_user FOREIGN KEY (user_id)    REFERENCES users(id)    ON DELETE CASCADE
);
```

**Trạng thái mặc định khi đăng ký:** user mới tự động là `MEMBER` của group 1 (`General`), channel `general` (id 1). Không đổi cơ chế "General cho mọi người".

---

## 4. Nhóm/room — quy ước cố định

| Quy ước | Giá trị |
|---|---|
| General | `chat_groups.id = 1`, `channels.id = 1`, `kind='TEXT'`, `join_policy='OPEN'` — mọi user là member, không kick được khỏi General |
| Tạo group | người tạo thành `group_members.role='OWNER', status='ACTIVE'`; tự động tạo channel `general` (`kind='TEXT'`) cho group đó |
| Room | `channels.kind='ROOM'`; `is_private=1` → chỉ member được mời thấy trong `CHANNEL_LIST` |
| Lịch sử chat của room | dùng đúng `messages(type='GROUP', receiver_id=roomId)`; **kênh text không trộn tin của room** (khác `receiver_id`) |
| Kick | xoá `group_members`; nếu đang trong room của group → server đẩy `ROOM_STATE` mới + **đuổi khỏi room** |
| Transfer ownership | chỉ owner; set owner cũ `ADMIN`, owner mới `OWNER` |

---

## 5. Multicast (ADR #22) — hợp đồng cấp phát

| Hạng mục | Quy ước |
|---|---|
| Pool | `230.0.0.1 … 230.0.0.254` (254 chỗ), quản lý bằng `BitSet(255)` |
| Key DM | `"DM:" + min(userA,userB) + "_" + max(userA,userB)` |
| Key channel | `"CH:" + channelId` (áp dụng cho cả `TEXT` khi Go Live và `ROOM`) |
| Cấp | `allocate(key)` → IP; nếu hết pool → trả `STREAM_STARTED` với lỗi (dùng `ERROR`), **không** im lặng cấp trùng |
| Thu hồi | `STREAM_STOP`, `ROOM_LEAVE` khi người cuối rời, disconnect client, `resetForRestart()` |
| Giữ nguyên | Header UDP 12 byte, `MAX_PAYLOAD` 1388, port 9999 |
| Client phải gửi đúng | `STREAM_START/STOP` với `groupId` là groupId thật; DM dùng `receiverId` và `contextType="DM"` (sửa lỗi ở decision #5 cả 2 phía) |

---

## 6. Giới hạn & validate

| Trường | Luật | Nơi validate |
|---|---|---|
| username | 3–32, `^[a-zA-Z0-9_]+$`, unique | client + server |
| displayName | 1–64, cho phép tiếng Việt | client + server |
| password | 6–72 (BCrypt giới hạn 72 byte) | client + server |
| email | ≤190, regex cơ bản, unique | client + server |
| code OTP | 6 chữ số; hết hạn **10 phút**; tối đa **5** lần thử; gửi lại tối thiểu **60 s** | server |
| group name | 1–100 | client + server |
| group description | ≤200 | client + server |
| channel/room name | 1–40, không chứa `#` | client + server |
| message content | ≤2000 ký tự | client + server |
| sticker id | `^[a-z0-9_]{1,32}$` | client + server |
| file upload | ≤10 MB (giữ nguyên), chunk 512 KiB | client + server |
| avatar | PNG/JPG ≤2 MB; server chuẩn hoá **256×256**, center-crop 1:1 | client + server |
| voice message | WAV 16 kHz mono ≤60 s (khoảng ≤1.9 MB) | client + server |

---

## 7. Checklist trước khi viết `MockData`

- [x] Tên DTO + field khớp §1
- [x] JSON key khớp §2
- [x] Cột DB khớp §3
- [ ] `MockData` dùng **đúng** các DTO này, không tạo class model riêng trong `ui.v2.mock`
- [ ] `MockBackend` trả dữ liệu **tất định** (id cố định ở §8), không random, không đọc file hệ thống
- [ ] Không có field nào trong mock mà không có trong §1 (nếu cần, sửa §1 + ADR trước)

## 8. Dữ liệu mock tất định

| Loại | Giá trị |
|---|---|
| Users | `1 khang` (me), `2 alice`, `3 bob`, `4 carol`, `5 dave`, `6 erin` |
| Groups | `1 General` (OPEN, của mọi người), `2 VKU Network` (APPROVAL, owner 2 alice), `3 Design Team` (INVITE_ONLY, owner 1 khang), `4 LAN Gamers` (OPEN, owner 3 bob) |
| Channels | `1 general`(g1, TEXT), `2 general`(g2, TEXT), `3 homework`(g2, TEXT), `4 Room A`(g2, ROOM), `5 Study room`(g2, ROOM) |
| Friends của khang | alice, bob, carol (online: alice, bob) |
| Incoming friend requests | dave |
| Join requests của VKU Network | dave, erin |
| Conversations | DM alice (2 unread), DM bob (0), GROUP #general g1 (0), GROUP g2 #general (3) |
| Messages | 12 tin trong DM bob, 8 tin `g2 #general`, 3 tin `Room A` |
| Notifications | 5 (2 chưa đọc) |
