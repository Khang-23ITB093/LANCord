# AGENT-HANDOFF — giao LANCord cho agent khác thực thi

> Dành cho agent (Antigravity / Claude Code / Cursor) tiếp nhận **toàn bộ** phần code UI v2 + chức năng.
> Đọc file này **trước**, rồi mới đọc các spec. Không tự phát minh quy ước mới.

---

## 1. Đọc theo thứ tự này (bắt buộc)

| # | File | Để biết |
|---|---|---|
| 1 | `AGENTS.md` | luật vận hành, lệnh build, ranh giới kiến trúc |
| 2 | `.agents/context/charter.md` | mục tiêu, in/out of scope, cổng duyệt |
| 3 | `.agents/context/architecture.md` | module, luật phụ thuộc, **decision log #1–#23** |
| 4 | block **cuối** `WORKLOG.md` | đang ở bước nào, việc kế tiếp |
| 5 | `specs/003-ui-v2/BRIEF.md` | bối cảnh + kế hoạch 12 phase |
| 6 | `specs/003-ui-v2/contracts.md` | **hợp đồng JSON/DB đã freeze** — không được lệch |
| 7 | `specs/003-ui-v2/design-system.md` | token, typography, kích thước |
| 8 | `specs/003-ui-v2/components.md` | 25 component + API |
| 9 | `specs/003-ui-v2/screens-map.md` | 13 route + điều hướng + state |
| 10 | `specs/003-ui-v2/wireframes.md` | ASCII từng màn + bảng `fx:id` |
| 11 | `specs/003-ui-v2/tasks.md` | danh sách task theo phase |

## 2. Trạng thái bàn giao

| Hạng mục | Trạng thái |
|---|---|
| Code hiện tại | v1 chạy được: login/register/chat/DM/group chat/file/call/screen-share (UI dark Discord) |
| Build | `.\mvnw.cmd clean package` = BUILD SUCCESS (2026-11-18 16:39) |
| Mốc an toàn | **tag `v1-working`** tại `95c8637` — nếu hỏng, `git checkout v1-working` là có bản chạy |
| UI v2 | **0 dòng code** — mới có tài liệu (P0) |
| Việc kế tiếp | **P1** |

Lệnh bắt đầu mỗi phiên:

```powershell
.\mvnw.cmd -q compile          # phải exit 0
git status --short             # phải sạch trước khi bắt đầu phase mới
git log --oneline -3
```

---

## 3. Luật cứng (vi phạm = revert)

1. **Không sửa UI v1** (`client/ui/MainController.java`, `main.fxml`, `discord-theme.css`, các `Chat*MessageController`) cho tới P11. UI v2 nằm ở `client/ui/v2/**`.
2. **Không đổi wire protocol đã có**: 35 `MessageType` cũ giữ nguyên tên + nghĩa; chỉ **thêm** hằng mới theo `contracts.md` §2. Không đổi tên field JSON.
3. **Không đổi** header UDP 12 byte, `MAX_PAYLOAD` 1388, port multicast 9999, chunk 512 KiB, giới hạn 10 MB.
4. **Không thêm dependency** nào. Mail làm bằng `SSLSocket` thuần (ADR #21).
5. `client.ui` **không** mở `Socket`, **không** gọi `Repo`, **không** import `Message`/`MessageType`. Mọi I/O đi qua `ui.v2.api.*`.
6. Mọi cập nhật node JavaFX phải trong `Platform.runLater` (trừ khi đang ở FX thread do callback contract bảo đảm — vẫn dùng `runLater` nếu không chắc).
7. Một controller ≤ **250 dòng**, một class ≤ **500 dòng**. Vượt → tách component.
8. Không `catch {}` rỗng, không `printStackTrace()`, không hard-code credential/IP/port.
9. Trước mỗi bước: thêm block `in-progress` vào `WORKLOG.md`. Xong: đổi `status: done` + tóm 1 dòng vào `PROGRESS.md`.
10. **Không** `git commit`/`git push`/`git tag`/xoá file nếu chủ dự án chưa yêu cầu.

---

## 4. Cấu trúc phải tạo (đúng tên)

```text
src/main/java/edu/vku/lancord/client/ui/v2/
├── router/     ViewRouter, Route, RouteArgs, Disposable
├── state/      AppState, NavSection
├── api/        SessionApi, ProfileApi, DirectoryApi, ChatApi, MediaApi, Notifier, EventSubscription
├── mock/       MockBackend, MockData
├── net/        NetworkBackend (+ adapter TCP)                  ← P8+
├── shell/      AppShellController + app-shell.fxml
│   ├── rail/   RailController + rail.fxml
│   └── sidebar/SidebarController + sidebar.fxml
├── auth/       SignIn / SignUp / ResetPassword (.fxml + Controller)
├── pages/      chat/, friends/, groups/, account/, notifications/, welcome/
├── components/ AvatarView, ChatBubble, MessageComposer, EmojiPicker, StickerPicker,
│               VoiceRecorderBar, AttachmentTray, ConversationRow, FriendRow, MemberRow,
│               ChannelRow, RoomRow, GroupCard, OtpInput, SearchField, EmptyState,
│               DaySeparator, IconButton, Badge, Chip, Toast, ToastLayer, Icon
├── overlays/   IncomingCallOverlay, CallWindow, ContextMenuHost
├── dev/        SnapshotRunner
└── theme/      tokens.css, zalo-light.css, components.css

src/main/resources/edu/vku/lancord/client/ui/v2/     ← .fxml + theme/ + assets/
src/main/resources/fonts/                            ← 4 .ttf Be Vietnam Pro
```

`module-info.java` phải thêm:

```java
exports edu.vku.lancord.client.ui.v2;
exports edu.vku.lancord.client.ui.v2.auth;
exports edu.vku.lancord.client.ui.v2.shell;
exports edu.vku.lancord.client.ui.v2.pages.chat;
exports edu.vku.lancord.client.ui.v2.pages.friends;
exports edu.vku.lancord.client.ui.v2.pages.groups;
exports edu.vku.lancord.client.ui.v2.pages.account;
exports edu.vku.lancord.client.ui.v2.pages.notifications;
exports edu.vku.lancord.client.ui.v2.components;
exports edu.vku.lancord.client.ui.v2.overlays;
exports edu.vku.lancord.client.ui.v2.dev;

opens edu.vku.lancord.client.ui.v2       to javafx.fxml;
opens edu.vku.lancord.client.ui.v2.auth  to javafx.fxml;
opens edu.vku.lancord.client.ui.v2.shell to javafx.fxml;
// … mỗi package có .fxml đều cần opens … to javafx.fxml
```

---

## 5. Seam 2 chiều — code mẫu bắt buộc dùng

```java
// EventSubscription: huỷ được, dùng try-with-resources
public interface EventSubscription extends AutoCloseable {
    @Override void close();
}

// Listener chạy TRÊN FX THREAD (mock gọi trực tiếp, network bọc Platform.runLater)
public interface ChatApi {
    void loadHistory(long contextId, int limit, Consumer<List<ChatMessage>> done);
    void sendText(long contextId, String text, Consumer<ChatMessage> done);
    void markRead(long contextId, int lastMessageId);
    EventSubscription onMessage(Consumer<ChatMessage> listener);   // NEW_MESSAGE_NOTIFY
    EventSubscription onReadReceipt(Consumer<ReadReceipt> listener);
}
```

- Mỗi page/controller giữ `List<EventSubscription> subs` và **huỷ hết** trong `onDispose()`.
- `ViewRouter` gọi `onDispose()` của route cũ **trước khi** load route mới.
- Callback/consumer **không** được giữ reference tới node sau khi dispose (kiểm bằng test 10 lần chuyển route).

---

## 6. Mẫu component `fx:root`

```java
public class AvatarView extends StackPane {
    @FXML private Circle bg;
    @FXML private Label initials;

    public AvatarView() {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/edu/vku/lancord/client/ui/v2/components/avatar-view.fxml"));
        loader.setRoot(this);
        loader.setController(this);
        try { loader.load(); } catch (IOException e) { throw new IllegalStateException("avatar-view.fxml", e); }
    }
    public void setUser(String name, String avatarPath) { /* … */ }
}
```

FXML tương ứng bắt đầu bằng `<fx:root type="javafx.scene.layout.StackPane" …>` (không dùng `BorderPane`/`VBox` ở gốc khác type).

---

## 7. Bẫy thường gặp — checklist sống còn

| # | Bẫy | Cách làm đúng |
|---|---|---|
| 1 | Load resource bằng `new File(...)` → chết trong JAR | Luôn `getClass().getResource("/...")` hoặc `getResourceAsStream`; ảnh: `new Image(getClass().getResource("/x.png").toExternalForm(), w, h, true, true, true)` |
| 2 | `Image` full-size 2 MB → OOM sau vài chục ảnh | Luôn truyền `requestedWidth/Height` + `preserveRatio` + `smooth`; avatar 96 → decode 96 |
| 3 | Quên `opens … to javafx.fxml` | Lỗi runtime `IllegalAccessException`; thêm vào `module-info` **trước** khi chạy |
| 4 | Cập nhật UI từ thread mạng | Bọc `Platform.runLater`; test bằng cách giả lập callback ở thread khác |
| 5 | Nhân đôi tin nhắn khi mở lại chat | Dispose subscription cũ; không add listener trong `static` |
| 6 | Font tiếng Việt mất dấu | `Font.loadFont(stream, 13)` cho **cả 4** weight; CSS `-fx-font-family: "Be Vietnam Pro"`; test chuỗi `Nguyễn Văn Ậ` |
| 7 | CSS không ăn | Nạp theo thứ tự: atlanta, `tokens.css`, `zalo-light.css`, `components.css`; dùng `getStyleClass().add`, không `setStyle` |
| 8 | Bubble cắt mất chữ khi resize | `Label.setWrapText(true)` + `maxWidth` binding `0.78 × thread.width`; không set `prefHeight` cho bubble |
| 9 | `TextField` trong composer nuốt `Enter` | `setOnAction` cho gửi; `Shift+Enter` xuống dòng dùng `EventFilter` KEY_PRESSED |
| 10 | Đóng app còn thread (ghi âm/multicast) | `stage.setOnCloseRequest` → gọi `onDispose()` route hiện tại + đóng `TargetDataLine`/`MulticastSocket` |
| 11 | So sánh sai `int`/`Integer` trong map listener | Dùng `int` thuần cho id; `Objects.equals` khi so object |
| 12 | `fx:id` sai → NPE trong `initialize` | `--ui-shot` load **mọi** route ngay sau khi thêm/sửa FXML |

---

## 8. Quy trình mỗi phase (bắt buộc)

```text
1. Đọc block cuối WORKLOG.md  → biết đang ở phase nào
2. Thêm block in-progress (doing/files/next/verify/ngoài-repo)
3. Code theo tasks.md của phase
4. .\mvnw.cmd -q compile                       (vòng lặp nhanh)
5. java -jar target\LANCord.jar -Dlancord.ui=v2   ← phải chạy từ JAR, không chỉ IDE
6. java -jar target\LANCord.jar -Dlancord.ui=v2 -Dlancord.shot=all  → ảnh build/ui-shots/
7. .\mvnw.cmd clean package                    → BUILD SUCCESS, 0 warning mới
8. Chuyển route 10 lần → không nhân đôi listener, không tăng thread
9. Block done + 1 dòng PROGRESS.md
10. Báo cáo: file đổi · lệnh chạy + kết quả · còn lại · cần chủ dự án
```

> Lưu ý shell: trên PowerShell, tham số `-D...` phải đặt **sau** `-jar target\LANCord.jar` và **trong ngoặc kép** nếu bị tách: `java -jar target\LANCord.jar "-Dlancord.ui=v2"`. `ClientMain` đọc cả `System.getProperty("lancord.ui")` lẫn `--ui-v2` trong `args`.

---

## 9. Prompt cho từng phase (copy-paste thẳng cho agent)

### P1 — Nền + hợp đồng
```text
Đọc AGENTS.md, .agents/context/{charter,architecture}.md, block cuối WORKLOG.md,
specs/003-ui-v2/{BRIEF,contracts,design-system,components,tasks}.md.
Làm P1 theo tasks.md (T1.1–T1.12): nhúng font Be Vietnam Pro, tokens.css + zalo-light.css,
Icon SVGPath, 10 component nền, MockData + MockBackend + api/* (2 chiều, EventSubscription),
styleguide.fxml, SnapshotRunner, module-info, ClientMain cờ -Dlancord.ui=v2.
Không viết page nào. Không sửa UI v1. Không thêm dependency.
Xong: build từ JAR + chạy được styleguide + ảnh build/ui-shots/style-guide.png + báo cáo.
```

### P2 — Auth (3 trang)
```text
Theo tasks.md P2: auth/sign-in, sign-up, reset-password (1 file, 3 state: username → OTP → mật khẩu mới).
Dùng api/SessionApi của MockBackend (không gọi network). Theo wireframes.md A1–A3 (đã gộp A4/A5).
Xong: 3 ảnh + bấm đi hết 3 luồng + báo cáo.
```

### P3 — Shell + router
```text
Theo tasks.md P3: ViewRouter (push/pop + onDispose), AppState, app-shell.fxml, rail, sidebar variants
(Chats/Friends/Groups/GroupChannels/Profile), welcome page, 3 trạng thái loading/empty/disconnected.
Bắt buộc: chuyển route 10 lần không nhân đôi listener (ghi kết quả vào báo cáo).
```

### P4 — Chat
```text
Theo tasks.md P4: dm-page, group-page, room-page; ChatBubble (tail 16/5px), MessageComposer,
EmojiPicker, StickerPicker, AttachmentTray, VoiceRecorderBar (waveform giả), ChatFile/Image/Audio card.
Thread = VBox + ScrollPane + phân trang 50 tin (KHÔNG ListView virtualized).
```

### P5 — Friends & search & notifications
```text
Theo tasks.md P5: friends (tab All/Online/Pending + dialog Add friend), search (people + groups),
notifications (list + mark all read), Toast + Badge + banner "N new messages".
```

### P6 — Groups
```text
Theo tasks.md P6: discover groups, create-group dialog 1 bước, group page với 5 tab
(Overview/Members/Requests/Rooms/Settings), ChannelRow/RoomRow, create-room dialog.
Join policy 3 trạng thái; kick có confirm; menu role.
```

### P7 — Settings + call overlays
```text
Theo tasks.md P7: settings page 3 pane (Profile/Security/Preferences), center-crop avatar 1:1
(BufferedImage, không dialog crop tương tác), IncomingCallOverlay, CallWindow.
Hết P7 = UI tĩnh hoàn chỉnh → chờ chủ dự án duyệt mới sang P8.
```

### P8 — Account logic (lần đầu chạm mạng)
```text
Đọc contracts.md §2.4 + §3. Trước khi code: thêm block in-progress, chạy migration trên DB copy.
Việc: migration/001_ui_v2.sql, MessageType nhóm Account, server.mail.MailService (SSLSocket 465,
AUTH LOGIN, AUTH PLAIN fallback, dev-mode in OTP ra Server Console), tab SMTP trong server console
(qua ServerRuntime, không mở Socket trong server.ui), ProfileRepo/VerificationRepo,
ClientHandler cho PROFILE_UPDATE/AVATAR_SET/EMAIL_BIND_*/PASSWORD_CHANGE_*/FORGOT_PASSWORD_*,
NetworkBackend cho SessionApi + ProfileApi.
Verify: 2 client, OTP hết hạn, sai mã 5 lần bị chặn, đổi mật khẩu xong login lại.
```

### P9 — Friends + unread
```text
contracts.md §2.2/§2.3. Bảng friendships + conversation_reads. Unread = COUNT(messages
WHERE type=? AND receiver_id=? AND sender_id<>me AND id>last_read_id). Login → CONVERSATIONS_RESP
+ UNREAD_UPDATE; MARK_READ → READ_RECEIPT cho đối phương. Verify: bob offline nhận 2 tin → login
thấy banner + badge → mở → badge 0 + "Seen".
```

### P10 — Groups/rooms + multicast
```text
contracts.md §2.1 + §4 + §5. Bắt buộc sửa ServerManager: BitSet(255) pool + thu hồi +
namespace key "DM:min_max"/"CH:id" (nợ #4, #6). Kick → ROOM_STATE mới + đuổi khỏi room.
Verify: join duyệt, kick, 2 client cùng room thấy nhau, client ở #general KHÔNG thấy stream room,
tạo 3 room + 1 DM call cùng lúc không trùng IP.
```

### P11 — Voice/sticker + retire
```text
VoiceRecorder (TargetDataLine 16 kHz mono WAV ≤60s) → upload luồng file sẵn có → bubble audio.
Sticker: messages.kind='STICKER'. Sau đó **xin phép chủ dự án** rồi mới xoá UI v1 + chuyển
mặc định sang v2. Cập nhật message-catalog, PROGRESS, báo cáo.
```

---

## 10. Definition of Done (mỗi phase, không thoả = chưa xong)

- [ ] `.\mvnw.cmd clean package` = `BUILD SUCCESS`, 0 warning mới
- [ ] Chạy **từ JAR**: `java -jar target\LANCord.jar "-Dlancord.ui=v2"` (font/CSS/FXML load được)
- [ ] `-Dlancord.shot=all` (hoặc `--ui-shot`) tạo ảnh cho **mọi** route của phase, ảnh mở được
- [ ] Chuyển route 10 lần: không nhân đôi listener/tin nhắn, không tăng thread, RAM ổn định
- [ ] Không `catch {}` mới, không hard-code credential, không import `Message`/`MessageType` trong `ui.v2`
- [ ] `contracts.md` không bị lệch (nếu lệch → ADR + cập nhật file, không tự ý đổi)
- [ ] Block `done` trong `WORKLOG.md` + 1 dòng `PROGRESS.md`

## 11. Dừng và hỏi chủ dự án khi

- Cần đổi `contracts.md`, `schema.sql`, `MessageType` cũ, module boundary
- Cần thêm dependency hoặc xoá file/thư mục
- Phát hiện mâu thuẫn giữa `wireframes.md` và `contracts.md`
- Một phase vượt gấp đôi ước lượng (báo để cắt scope)
- Build đỏ quá 2 lần vì cùng một nguyên nhân

## 12. Báo cáo mẫu (giữ đúng format charter)

```text
Đã làm: <phase> — <3 gạch đầu dòng>
File: <danh sách>
Lệnh đã chạy: <lệnh> → <kết quả thật>
Ảnh: build/ui-shots/<...>.png
Còn lại: <...>
Cần chủ dự án: <...>
```
