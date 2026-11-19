# Plan — UI v2 (Zalo light theme) + nhóm/room, bạn bè, tài khoản

> `specs/003-ui-v2/plan.md` · viết sau `spec.md`.

## 1. Hướng kỹ thuật

- **UI v2 song song**: toàn bộ màn mới nằm trong `edu.vku.lancord.client.ui.v2.*`; `ClientMain` chọn entry (`auth/sign-in` của v2 hay `login.fxml` cũ) theo system property `lancord.ui=v2`. UI cũ không bị sửa trong P1–P7.
- **Composition bằng FXML**: mỗi vùng là một cặp `.fxml` + controller; component tái dùng dùng `fx:root` + constructor gọi `FXMLLoader.setRoot(this)` / `setController(this)`. `fx:include` cho vùng tĩnh (rail, sidebar); router cho vùng động (content).
- **Service seam**: `ui.v2.api.*` là interface (callback chạy trên FX thread). `mock.MockBackend` phục vụ P1–P7; `net.NetworkBackend` (P8+) bọc `TCPConnection` và marshal `Message`. Controller **không** import `TCPConnection`, `Message`, `MessageType`.
- **State**: `AppState` giữ `currentUser`, `ObservableList<Conversation>`, `ObjectProperty<Conversation> selected`, `ObservableSet<Integer> online`, `unreadTotal`. Chỉ FX thread ghi.
- **Design system**: JavaFX looked-up color (không có `var()`), font Be Vietnam Pro nhúng, icon `SVGPath`; nền control kế thừa AtlantaFX light để dialog/tooltip/scrollbar đồng bộ.
- **Dữ liệu test**: `MockData` (3 user, 4 group, 2 room, 12 tin, 6 bạn, 3 join request) — tất định, không random, không I/O.

## 2. File sẽ đụng

| File | Việc | Loại |
|---|---|---|
| `specs/003-ui-v2/*.md` | bộ tài liệu P0 (brief, spec, plan, tasks, verify, design-system, components, screens-map, wireframes, mockup-prompts) | create |
| `.agents/context/architecture.md` | Decision log #11–#19 | modify |
| `PROGRESS.md`, `WORKLOG.md` | nhật ký từng phase | modify |
| `docs/flows/message-catalog.md` | cập nhật khi thêm `MessageType` (P8+) | modify |
| `src/main/java/module-info.java` | `exports/opens` cho `client.ui.v2.*` (không thêm `requires` mới) | modify |
| `src/main/java/edu/vku/lancord/client/ClientMain.java` | chọn entry theo cờ `lancord.ui=v2`; load font; đặt title chip MOCK | modify |
| `src/main/java/edu/vku/lancord/client/ui/v2/**` | router, state, api, mock, shell, auth, pages, components, overlays, dev | create |
| `src/main/resources/edu/vku/lancord/client/ui/v2/**` | `.fxml`, `theme/tokens.css`, `theme/zalo-light.css`, `theme/components.css`, `assets/icons/*` (nếu cần) | create |
| `src/main/resources/fonts/*.ttf` | 4 weight Be Vietnam Pro (OFL) | create |
| `src/main/java/edu/vku/lancord/server/mail/MailService.java` | gửi mail qua Gmail SMTP (P8) | create |
| `src/main/java/edu/vku/lancord/server/db/*Repo.java` | repo cho friend/group/read/verification (P8–P10) | create + modify |
| `src/main/java/edu/vku/lancord/common/protocol/MessageType.java` | thêm ~28 hằng (P8–P10) | modify |
| `src/main/java/edu/vku/lancord/common/model/*.java` | field mới: `displayName`, `avatarPath`, `email`, `kind`, `role`, `joinPolicy`, `unreadCount` | modify |
| `schema.sql`, `migration/001_ui_v2.sql` | schema v2 | modify + create |
| `src/main/resources/edu/vku/lancord/server/ui/server-console.fxml` + controller | tab SMTP + Test connection (P8) | modify |

## 3. Ảnh hưởng hợp đồng

- **Wire protocol**: có — **chỉ thêm** `MessageType` + field JSON additive; không đổi tên/nghĩa 35 hằng cũ, không đổi layout header UDP, không đổi `MAX_PAYLOAD`, không đổi cách chia chunk.
- **`schema.sql`**: có — 5 ALTER + 3 bảng mới ở P8/P9 (+1 bảng P12).
- **Module boundary / `module-info.java`**: có — thêm package `client.ui.v2.*` (exports + opens cho `javafx.fxml`) và `server.mail` (P8); **không** cần `requires` mới (mail làm bằng `SSLSocket` JDK thuần — ADR #21).
- → **Decision log**: đã thêm **#11–#23** trong `.agents/context/architecture.md`.

## 4. Rủi ro

| Rủi ro | Xử lý |
|---|---|
| UI v2 phình như `MainController` | Luật cứng: controller ≤ 250 dòng; review bảng "file → dòng" mỗi phase |
| Duplicate code với UI cũ | Toàn bộ màn v2 mới; khi retire ở P11 chỉ xoá, không copy ngược |
| FXML sai `fx:id`/`fx:controller` → lỗi runtime | `--ui-shot` load **mọi** route và snapshot; fail = phase chưa xong |
| Font không load trong JPMS | Nhúng `.ttf` vào `resources/fonts`, load bằng `Font.loadFont(stream, size)`; fallback Segoe UI |
| Emoji render xấu | Test ở P1; nếu xấu → Twemoji PNG (chỉ thêm khi có bằng chứng) |
| Jakarta Mail + JPMS | Canary build ở P8; fallback SMTP thuần `SSLSocket` |
| IP multicast wrap 254 | P10: giới hạn số room/`getMulticastIpForChannel` cấp lại IP đã giải phóng, hoặc dải `230.0.1.x`; **không** đổi header |
| Merge conflict với 12 file dirty | Commit checkpoint trước P1 (cần chủ dự án cho phép) |
| Mất dữ liệu khi migration | Chỉ `ALTER`/`CREATE IF NOT EXISTS`; backup bằng `mysqldump` trước khi chạy (ghi trong README migration) |

## 5. Cách verify

- **Build**: `.\mvnw.cmd clean package` = `BUILD SUCCESS`, 0 warning mới (mỗi phase).
- **Ảnh**: `java -jar target\LANCord.jar --ui-v2 --ui-shot` → PNG trong `build/ui-shots/` cho mọi route; gửi kèm chat.
- **Bấm tay**: checklist trong `specs/003-ui-v2/verify.md` — điều hướng, hover/focus/disabled, empty state, resize 1000×640 & 1600×900, tiếng Việt có dấu trong tên/tin nhắn.
- **Phase logic (P8+)**: kịch bản 2 client trong `.agents/rules/60-verify-protocol.md` + kịch bản riêng ở `verify.md` (join duyệt, kick, room, OTP, offline→online).
- **Docs**: `WORKLOG.md` block mỗi bước · `PROGRESS.md` 1 dòng/bước · `docs/flows/message-catalog.md` khi đổi protocol.

## 6. Thứ tự thực hiện (Rev 2 — Friends trước Groups, bỏ P12)

1. **P0** (xong): tài liệu `specs/003-ui-v2/` (gồm `contracts.md` freeze) + Decision log #11–#23 + tag `v1-working`.
2. **P1**: `contracts.md` áp vào code — `api/*` **2 chiều** (`EventSubscription`), `MockData`/`MockBackend`, `tokens.css` + `zalo-light.css`, font, `Icon`, 10 component nền, `styleguide.fxml`, `SnapshotRunner`, `ClientMain` cờ → ảnh styleguide.
3. **P2**: auth **3 trang** (Sign in · Sign up · Reset 3 state) → ảnh.
4. **P3**: app shell + rail + 5 sidebar variant + router + welcome + disconnected → ảnh + route churn 10×.
5. **P4**: chat DM/group/room + bubble + composer + emoji/sticker/attach/voice bar → ảnh.
6. **P5**: **friends** + search + notifications + toast/badge → ảnh.
7. **P6**: **groups** — discover, create dialog 1 bước, group page 5 tab, channel/room, kick → ảnh.
8. **P7**: **settings 3 pane** + center-crop avatar + call overlays → ảnh — **hết UI tĩnh, chờ duyệt**.
9. **P8**: schema + protocol account + `MailService` (SSLSocket) + tab SMTP console + profile/email/password/forgot.
10. **P9**: friends + unread/offline notify + seen.
11. **P10**: groups/rooms/kick + **allocator multicast (ADR #22)** + media theo room.
12. **P11**: voice message thật + sticker thật + retire UI v1 + docs/báo cáo.

> Backlog: reaction thả tim, typing indicator, dark mode, i18n, upload resume.
