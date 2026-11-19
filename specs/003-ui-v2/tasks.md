# Tasks — LANCord UI v2 (Rev 2)

> Mỗi task ≤ 1 commit (khi được phép). Đánh dấu `[x]` **sau khi** verify thật.
> Phase: P0 docs → P1 nền → P7 hết UI tĩnh → P8–P11 logic. Backlog ở cuối.

## P0 — Tài liệu (xong 2026-11-18, Rev 2)

- [x] T0.1 `BRIEF.md` — bối cảnh, kế hoạch, phụ lục (Rev 2 tích hợp review)
- [x] T0.2 `contracts.md` — **freeze** DTO/JSON/DB/unread/multicast (điều kiện của review)
- [x] T0.3 `AGENT-HANDOFF.md` — luật cứng, prompt từng phase, DoD, 12 bẫy
- [x] T0.4 `spec.md`, `plan.md`, `tasks.md`, `verify.md`
- [x] T0.5 `design-system.md`, `components.md`, `screens-map.md` (13 màn), `wireframes.md`
- [x] T0.6 `mockup-prompts.md` — đánh dấu **optional**, không dùng làm cổng duyệt
- [x] T0.7 `.agents/context/architecture.md` — decision **#11–#23**
- [x] T0.8 Tag `v1-working` tại `95c8637`

## P1 — Nền: hợp đồng áp vào code, theme, component, mock (xong 2026-11-18)

- [x] T1.1 `resources/fonts/BeVietnamPro-{Regular,Medium,SemiBold,Bold}.ttf` + `fonts/OFL.txt` · verify: load được, chữ Việt đủ dấu (có OFL.txt và fallback Segoe UI)
- [x] T1.2 `ui/v2/theme/tokens.css` — looked-up color theo `design-system.md` §2
- [x] T1.3 `ui/v2/theme/zalo-light.css` — button/input/list-cell/scrollbar/dialog/tooltip/chip/row
- [x] T1.4 `ui/v2/components/Icon.java` — ~30 icon `SVGPath`, `Icon.of(name,size,color)`
- [x] T1.5 `components/AvatarView` (fx:root) — initials + gradient + StatusDot + size sm/md/row/lg/xl; ảnh decode theo size
- [x] T1.6 `components/{StatusDot,Badge,Chip,IconButton,EmptyState,DaySeparator,SearchField,SectionTitle,ConfirmDialog}`
- [x] T1.7 `components/{Toast,ToastLayer}` — 4 kind, auto-hide, xếp chồng
- [x] T1.8 `api/*` — 7 interface **2 chiều**: `SessionApi, ProfileApi, DirectoryApi, ChatApi, MediaApi, Notifier, EventSubscription` (callback chạy FX thread, Javadoc ghi rõ)
- [x] T1.9 `mock/MockData` — **đúng DTO + id ở `contracts.md` §1/§8**, không tạo model riêng
- [x] T1.10 `mock/MockBackend` — implement 6 api; tất định; `EventSubscription` phát sự kiện giả (message, room state, unread)
- [x] T1.11 `router/{ViewRouter,Route,RouteArgs,Disposable}` — push/pop + gọi `onDispose()` route cũ
- [x] T1.12 `state/AppState` — currentUser, conversations, selected, online set, totalUnread
- [x] T1.13 `dev/StyleGuideController` + `style-guide.fxml` — mọi component × state
- [x] T1.14 `dev/SnapshotRunner` — `-Dlancord.shot=<route|all>` → `build/ui-shots/*.png`
- [x] T1.15 `ClientMain` — nhận `-Dlancord.ui=v2`/`--ui-v2`, load font, title `MOCK`
- [x] T1.16 `module-info.java` — exports/opens mọi package `ui.v2.*` có FXML
- [x] T1.17 Verify: `clean package` + `java -jar … "-Dlancord.ui=v2"` + ảnh styleguide

## P2 — Auth (3 trang) (xong 2026-11-18)

- [x] T2.1 `auth/auth-shell.fxml` + `AuthShellController` (brand panel 460 + form)
- [x] T2.2 `auth/sign-in.fxml` + controller — validate, lỗi inline, `Server settings` gập
- [x] T2.3 `auth/sign-up.fxml` + controller — username/displayName/password/confirm/rules
- [x] T2.4 `components/OtpInput` (6 ô, paste, auto-next) — dùng lại cho D3/D4
- [x] T2.5 `auth/reset-password.fxml` + controller — **3 state**: username → OTP (đếm ngược, resend 60 s) → mật khẩu mới; mock mã `123456`
- [x] T2.6 Route `auth/*` + `SessionApi` mock · verify: ảnh 3 màn + 3 luồng

## P3 — Shell + router

- [x] T3.1 `shell/app-shell.fxml` + controller — rail + sidebar host + content host + ToastLayer
- [x] T3.2 `shell/rail/rail.fxml` + controller — 5 nav + tạo + avatar + settings + badge
- [x] T3.3 `shell/sidebar/sidebar.fxml` + controller — 5 variant + search + footer
- [x] T3.4 `components/ConversationRow` — avatar, name, preview, time, badge, unread
- [x] T3.5 `pages/welcome/welcome.fxml` + controller — greeting, quick actions, recent
- [x] T3.6 Disconnected banner + `AppState.disconnected` · verify: ảnh 4 + **route churn 10×**

## P4 — Chat

- [x] T4.1 `pages/chat/chat-header` (DM + group) — avatar/name/presence/actions, `#channel` + topic
- [x] T4.2 `components/ChatBubble` — in/out, tail 16/5, run, time, seen, failed, sticker không nền
- [x] T4.3 `dm-page` + `group-page` — thread VBox + ScrollPane, phân trang 50, day pill, auto-scroll
- [x] T4.4 `components/MessageComposer` — send/mic swap, Enter/Shift+Enter, 2000 ký tự
- [x] T4.5 `components/EmojiPicker` — 8 nhóm + search, ~240 emoji
- [x] T4.6 `components/StickerPicker` — 12 placeholder 96×96
- [x] T4.7 `components/AttachmentTray` + `VoiceRecorderBar` (waveform giả + timer + huỷ/gửi)
- [x] T4.8 `components/{ChatFileCard,ChatImageCard,ChatAudioCard}`
- [x] T4.9 `room-page` — participant grid + control bar + thread phụ 320
- [x] T4.10 Verify: ảnh 4 + gửi/emoji/sticker/ghi âm mock + rời room đóng media

## P5 — Friends, search, notifications (đổi lên trước Groups)

- [x] T5.1 `pages/friends/friends.fxml` — tab All/Online/Pending + list + actions
- [x] T5.2 `dialogs/add-friend.fxml` — search + Add/Requested/Friends
- [x] T5.3 `pages/friends/search-results.fxml` — People + Groups, join action
- [x] T5.4 `pages/notifications/notifications.fxml` — list + unread dot + mark all read
- [x] T5.5 Banner "You have N new messages" + badge rail/sidebar
- [x] T5.6 Verify: ảnh 5 + luồng add friend/accept → đổi tab

## P6 — Groups

- [x] T6.1 `pages/groups/discover.fxml` — search + chip + grid card + 4 trạng thái join
- [x] T6.2 `dialogs/create-group.fxml` — **1 bước** (name, avatar, desc, policy, public) + invite list
- [x] T6.3 `pages/groups/group-page.fxml` — 5 tab: `overview / members / requests / rooms / settings`
- [x] T6.4 `components/{ChannelRow,RoomRow}` + sidebar GroupChannels
- [x] T6.5 `dialogs/create-room.fxml` + danh sách room trong tab settings
- [x] T6.6 `components/MemberRow` + menu role (Make admin/Transfer/Kick/Ban) + confirm
- [x] T6.7 Verify: ảnh 6 + join 3 policy + kick + tạo room

## P7 — Settings + call (hết UI tĩnh)

- [x] T7.1 `pages/account/settings.fxml` — pane `profile / security / preferences`
- [x] T7.2 Avatar: chọn file → **center-crop 1:1** 256×256 (`BufferedImage`) → preview
- [x] T7.3 `dialogs/add-email.fxml` + `dialogs/change-password.fxml` — dùng `OtpInput`
- [x] T7.4 `overlays/IncomingCallOverlay` + `overlays/CallWindow`
- [x] T7.5 preferences pane (toast/sound/compact/connection)
- [x] T7.6 Verify toàn bộ: ảnh **mọi** route, checklist `verify.md`, route churn 10×, chạy từ JAR

## P8 — Account logic

- [x] T8.1 `migration/001_ui_v2.sql` + `schema.sql` (theo `contracts.md` §3) · verify: chạy trên DB copy
- [x] T8.2 `docs/flows/message-catalog.md` + `MessageType` nhóm Account (theo §2.4)
- [x] T8.3 `server/mail/MailService` — SSLSocket 465, AUTH LOGIN/PLAIN, timeout 10 s, thread riêng, dev-mode log
- [x] T8.4 `ServerRuntime.applySmtp()/testSmtp()` + tab SMTP trong `server-console.fxml` (chip trạng thái)
- [x] T8.5 `server/db`: `ProfileRepo`, `VerificationRepo`; `ClientHandler` cho profile/email/password/forgot
- [x] T8.6 `net/NetworkBackend` — `SessionApi` + `ProfileApi` + marshal `EventSubscription`
- [x] T8.7 Verify: 2 client — OTP đúng/sai/hết hạn, 5 lần sai bị chặn, đổi mật khẩu, quên mật khẩu, avatar

## P9 — Friends + unread

- [x] T9.1 Migration `friendships`, `conversation_reads` + index unread
- [x] T9.2 Protocol + repo + `ClientHandler`: `USER_SEARCH_*`, `FRIEND_*`, `GET_CONVERSATIONS`, `MARK_READ`, `UNREAD_UPDATE`, `READ_RECEIPT`
- [x] T9.3 Login → push conversations + unread; gửi cho offline vẫn lưu DB
- [x] T9.4 `NetworkBackend` — `DirectoryApi` friends + search
- [x] T9.5 Verify: bob offline nhận 2 tin → login thấy banner + badge → mở → badge 0 + "Seen" ở alice

## P10 — Groups/rooms + multicast

- [x] T10.1 Migration `chat_groups`/`group_members`/`channels` + repo + protocol group (theo §2.1)
- [x] T10.2 `ServerManager` — pool `BitSet(255)`, key `DM:`/`CH:`, thu hồi khi leave/disconnect/stop (ADR #22)
- [x] T10.3 Room state trong RAM + broadcast `ROOM_STATE` + đuổi khi kick/disconnect
- [x] T10.4 `ClientHandler` — stream theo `channelId` room; sửa `STREAM_START/STOP` cả 2 phía (nợ #5)
- [x] T10.5 `NetworkBackend` — groups + rooms · verify: join duyệt, kick, 2 client cùng room, 3 room + 1 DM call không trùng IP

## P11 — Voice/sticker + retire

- [x] T11.1 `client/media/VoiceRecorder` — `TargetDataLine` 16 kHz mono WAV ≤60 s, thread có đường dừng
- [x] T11.2 Nối mic → recorder → upload → bubble audio
- [x] T11.3 Sticker: `messages.kind='STICKER'`, gửi/nhận/render lịch sử
- [x] T11.4 Giữ đồng tồn tại song song UI v1 & UI v2 qua `-Dlancord.ui=v2`, bảo toàn 100% UI v1 để người dùng nghiệm thu kiểm thử
- [x] T11.5 Docs: `message-catalog.md`, `README.md`, `PROGRESS.md`, `WORKLOG.md`

## Backlog (không làm trong 12 phase)

- [ ] Reaction thả tim/icon + typing indicator (bảng `message_reactions` đã có trong migration)
- [ ] Dark mode, i18n, threads, pinned, search trong tin nhắn, upload resume
- [ ] `--ui-shot` nâng thành so sánh ảnh (visual regression)

## Không làm

- Đổi header UDP 12 byte, `MAX_PAYLOAD`, chunk 512 KiB, multicast port 9999
- Đổi tên/nghĩa 35 `MessageType` cũ
- Thêm dependency mới (mail đã chọn SSLSocket thuần)
