# Components — LANCord v2

> Mỗi component tái dùng = cặp `.fxml` (**`fx:root`**) + controller, hoặc class Java thuần nếu không có layout.
> Quy ước `fx:root`: FXML gốc là `<fx:root type="…" fx:controller="…">`; controller có constructor gọi `loader.setRoot(this); loader.setController(this); loader.load();`.
> Controller public API chỉ là setter/getter — **không** để page truy cập `@FXML` field của component.

## 1. Bảng tổng

| # | Component | File | Loại | Dùng ở |
|---|---|---|---|---|
| C1 | `AvatarView` | `components/AvatarView.java` + `.fxml` | fx:root | mọi nơi |
| C2 | `StatusDot` | `components/StatusDot.java` | Java (Circle) | avatar, header, row |
| C3 | `Icon` | `components/Icon.java` | Java (enum) | mọi nơi |
| C4 | `Badge` | `components/Badge.java` + `.fxml` | fx:root | rail, row, tab |
| C5 | `IconButton` | `components/IconButton.java` | Java (extends Button) | header, row |
| C6 | `Chip` | `components/Chip.java` | Java (extends Label) | policy, role, status |
| C7 | `SearchField` | `components/SearchField.java` + `.fxml` | fx:root | sidebar, friends, discover |
| C8 | `EmptyState` | `components/EmptyState.java` + `.fxml` | fx:root | mọi list |
| C9 | `DaySeparator` | `components/DaySeparator.java` + `.fxml` | fx:root | thread |
| C10 | `Toast` / `ToastLayer` | `components/Toast.java`, `ToastLayer.java` | fx:root + service | shell |
| C11 | `ChatBubble` | `components/ChatBubble.java` + `.fxml` | fx:root | thread |
| C12 | `MessageComposer` | `components/MessageComposer.java` + `.fxml` | fx:root | DM/group/room |
| C13 | `EmojiPicker` | `components/EmojiPicker.java` + `.fxml` | fx:root (popup) | composer |
| C14 | `StickerPicker` | `components/StickerPicker.java` + `.fxml` | fx:root (popup) | composer |
| C15 | `VoiceRecorderBar` | `components/VoiceRecorderBar.java` + `.fxml` | fx:root | composer |
| C16 | `AttachmentTray` | `components/AttachmentTray.java` + `.fxml` | fx:root (popup) | composer |
| C17 | `ChatFileCard` / `ChatImageCard` / `ChatAudioCard` | `components/ChatFileCard.java` … | fx:root | thread |
| C18 | `ConversationRow` | `components/ConversationRow.java` + `.fxml` | fx:root | sidebar Chats |
| C19 | `FriendRow` | `components/FriendRow.java` + `.fxml` | fx:root | Friends |
| C20 | `MemberRow` | `components/MemberRow.java` + `.fxml` | fx:root | Members, join request |
| C21 | `ChannelRow` / `RoomRow` | `components/ChannelRow.java`, `RoomRow.java` | fx:root | sidebar group |
| C22 | `GroupCard` | `components/GroupCard.java` + `.fxml` | fx:root | Discover, search |
| C23 | `OtpInput` | `components/OtpInput.java` + `.fxml` | fx:root | verify code |
| C24 | `Stepper` | `components/Stepper.java` + `.fxml` | fx:root | wizard tạo group |
| C25 | `SettingRow` | `components/SettingRow.java` + `.fxml` | fx:root | Settings/Profile |

**Dialog (dùng `DialogPane` của v2, không `Alert`)**: `ConfirmDialog`, `CreateGroupDialog`, `JoinGroupDialog`, `AvatarCropDialog`, `AddEmailDialog`, `ChangePasswordDialog`, `VerifyCodeDialog`.

**Overlay**: `IncomingCallOverlay`, `CallWindow`.

## 2. Chi tiết từng component

### C1 `AvatarView`
- **Anatomy**: `StackPane` → `Circle` nền gradient + `Label` initials; `StatusDot` góc dưới-phải (optional).
- **API**: `setUser(String displayName, String avatarPath)`, `setSize(SM|MD|LG|XL)`, `setShowStatus(boolean)`, `setOnline(boolean)`, `setClickable(Runnable)`.
- **Size**: SM 28 · MD 38 · ROW 44 · LG 72 · XL 96 (đường kính).
- **States**: có ảnh / initials / ảnh lỗi (fallback initials) / online / offline / away (P12).
- **CSS**: `.avatar`, `.avatar-sm|md|row|lg|xl`, `.avatar-initials`.

### C4 `Badge`
- **Anatomy**: `Label` trong `StackPane` tròn.
- **API**: `setCount(int)` (hiện `99+` khi > 99), `setDotOnly(true)`.
- **States**: ẩn khi 0, `1–9` tròn 18, `10+` pill.
- **CSS**: `.badge`, `.badge-danger`, `.badge-neutral`.

### C5 `IconButton`
- **API**: `IconButton(Icon icon, String accessibleText, Runnable action)`, `setActive(boolean)`.
- **Size**: 32 (row), 36 (header). Không có text.

### C7 `SearchField`
- **Anatomy**: `HBox` (icon 18 + `TextField` + nút clear) nền `-zc-surface-1`, radius 19, cao 38.
- **API**: `textProperty()`, `setPrompt(String)`, `onSubmit(Consumer<String>)`, `setBusy(boolean)`.
- **States**: normal / focus (border xanh) / có text (hiện nút ✕) / disabled.

### C10 `ToastLayer` + `Toast`
- **Anatomy**: `StackPane` phủ toàn shell, neo dưới-phải, xếp dọc 8 px.
- **API**: `ToastLayer.show(Kind kind, String title, String detail)` với `Kind = INFO | SUCCESS | ERROR | MESSAGE`.
- **States**: vào 180 ms, tự ẩn 3 s (ERROR 6 s), hover tạm dừng, click mở route (nếu có `onClick`).
- **Rule**: chỉ 1 layer cho mỗi `Scene`; mọi thông báo từ `Notifier` đi qua đây.

### C11 `ChatBubble`
- **Anatomy**: `HBox` (avatar cột trái chỉ ở bubble cuối của run) + `VBox` (tên nếu group + nội dung + meta).
- **Props**: `setMessage(ChatMessage)`, `setOutgoing(boolean)`, `setShowAvatar(boolean)`, `setShowName(boolean)`, `setShowTail(boolean)`, `setSeen(boolean)`, `setFailed(boolean)`.
- **States**: text 1 dòng / nhiều dòng / có emoji / sticker (không nền) / file card con / đang gửi (opacity 60 %) / lỗi (icon + "Retry") / đã xem ("Seen").
- **Kích thước**: max width 78 % thread; tail 5 px góc dưới trái/phải.
- **CSS**: `.bubble`, `.bubble-in`, `.bubble-out`, `.bubble-text`, `.bubble-meta`, `.bubble-tail-*`.

### C12 `MessageComposer`
- **Anatomy**: `HBox` (emoji btn + attach btn + field + send/mic) trong `VBox` (voice bar + tray thay thế field khi active).
- **API**: `setContext(String channelName)`, `onSend(Consumer<String>)`, `onSendSticker(Consumer<String>)`, `onSendVoice(Consumer<Path>)`, `onAttach(Consumer<File>)`, `setEnabled(boolean)`, `focusField()`, `insertEmoji(String)`.
- **States**: rỗng (hiện mic) / có text (hiện send) / disabled (không phải member) / đang ghi âm (hiện `VoiceRecorderBar`) / lỗi upload (toast).
- **Rule**: `Enter` gửi, `Shift+Enter` xuống dòng; giới hạn 2.000 ký tự.

### C13 `EmojiPicker`
- **Anatomy**: `VBox` 360×420: `SearchField` + tab 8 nhóm + `GridView` (8 cột × 44) + footer "Emoji".
- **API**: `onPick(Consumer<String>)`, `showFor(Node anchor)`.
- **Dữ liệu**: mảng tĩnh ~240 emoji chia 8 nhóm (`Smileys, People, Nature, Food, Activity, Travel, Objects, Symbols`).
- **States**: search lọc theo từ khóa tiếng Anh; hover 36×36 nền surface-2 radius 8; không có kết quả → `EmptyState`.

### C14 `StickerPicker`
- **Anatomy**: 360×300, 3 cột × 96 px, cuộn dọc; tab nhóm (placeholder 1 tab "LANCord").
- **API**: `onPick(Consumer<String> stickerId)`; sticker id dạng `lancord:wave`, `lancord:party`…
- **Asset**: `resources/…/v2/assets/stickers/{id}.png` (placeholder 96×96). Thiếu file → ô xám + id.

### C15 `VoiceRecorderBar`
- **Anatomy**: `HBox` cao 56: `StatusDot` đỏ nhấp nháy + timer `00:12` + waveform 40 thanh (canvas vẽ theo biên độ giả) + nút Trash + nút Send.
- **API**: `start()`, `stop()`, `cancel()`, `onComplete(Consumer<Path>)`, `onCancel(Runnable)`; max 60 s → tự dừng.
- **States**: recording / paused (P12) / quá dài (cảnh báo 10 s cuối) / lỗi micro (toast + đóng).

### C16 `AttachmentTray`
- **Anatomy**: popup 3 tile 96×72 (File / Image / Camera) trên composer.
- **API**: `onPickFile(Consumer<File>)`, `onPickImage(...)`.

### C18 `ConversationRow` (68 px)
- **Anatomy**: `AvatarView(ROW)` + `VBox(name + preview)` + `VBox(time + badge)`; divider inset trái 72.
- **Props**: `setTitle`, `setPreview`, `setTime`, `setUnread(int)`, `setOnline(boolean)`, `setPinned(boolean)`, `setMuted(boolean)`.
- **States**: normal / hover / selected / unread / typing (P12).

### C20 `MemberRow` (56 px)
- **Anatomy**: avatar 36 + name + `Chip(role)` + (nếu có quyền) `IconButton(more)`.
- **API**: `setRole(Role)`, `setActionsVisible(boolean)`, `onKick`, `onMakeAdmin`, `onTransfer`, `onBan`.
- **Rule**: menu ⋯ chỉ hiện khi current user có role ≥ MEMBER và target khác mình; `Kick` cần confirm.

### C21 `RoomRow` (44 px)
- **Anatomy**: icon loa + tên + `Label("2")` số người trong room + dot xanh nếu đang có người.
- **States**: trống ("Empty") / có người / đang join (nền blue-soft) / đang share (icon đỏ nhấp nháy).

### C22 `GroupCard` (296 × 176)
- **Anatomy**: avatar 48 + tên + `Chip(policy)` + dòng "12 members · 3 rooms" + nút Join/Pending/Member.
- **States**: not member / pending / member / owner.

### C23 `OtpInput`
- **Anatomy**: 6 `TextField` 48×56 radius 12 nền surface-1, tự nhảy ô, paste 6 số vào ô đầu.
- **API**: `getCode()`, `setError(String)`, `clear()`, `setDisabled(boolean)`.
- **States**: normal / focus (border xanh) / điền đủ (viền xanh) / lỗi (viền đỏ + rung 200 ms).

### C24 `Stepper`
- **API**: `setSteps(List<String>)`, `setCurrent(int)`; hiển thị số + đường nối, bước xong = check xanh.

### C25 `SettingRow` (56 px)
- **Anatomy**: nhãn + mô tả + control phải (Switch/Button/Chevron); divider inset.

## 3. Quy ước code

- Component **không** gọi `api/*` trực tiếp; chỉ nhận setter và callback.
- Không `setStyle()` inline trong component (dùng `getStyleClass().add`).
- Mọi cập nhật từ callback phải đảm bảo đang ở FX thread (mock gọi trực tiếp, network marshal qua `Platform.runLater` — ghi rõ trong Javadoc của interface).
- Mỗi component có `@FXML private` field + `initialize()` chỉ wiring, không I/O.
- Giới hạn: 1 component ≤ 150 dòng Java, ≤ 120 dòng FXML; vượt → tách.
