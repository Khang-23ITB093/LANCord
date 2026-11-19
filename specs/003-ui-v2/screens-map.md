# Screens map — LANCord v2 (Rev 2 — 13 màn)

> Rev 2 cắt từ 24 xuống **13 màn** (ADR #23): gộp auth reset, gộp Settings, gộp Group page. Chi tiết nội bộ từng vùng vẫn nằm ở `wireframes.md` (các màn cũ trở thành **tab/pane**).

## 1. Khung cửa sổ

```text
1280 × 800 (min 1000 × 640)
┌────────┬──────────────────────┬──────────────────────────────────────────┐
│ rail   │ sidebar 280          │ content host (router)                    │
│ 72     │ (variant theo nav)   │  header 56 + body + composer 64          │
└────────┴──────────────────────┴──────────────────────────────────────────┘
```

- **Auth shell** riêng: panel trái 460 (brand) + panel phải form 380.
- **Overlay/dialog** phủ lên content host, không đổi route.
- Toast layer trên cùng.

## 2. 13 màn

| ID | Route | FXML | Controller | Sidebar | Phase | Gộp từ (bản cũ) |
|---|---|---|---|---|---|---|
| A1 | `auth/sign-in` | `auth/sign-in.fxml` | `SignInController` | — | P2 | A1 |
| A2 | `auth/sign-up` | `auth/sign-up.fxml` | `SignUpController` | — | P2 | A2 |
| A3 | `auth/reset` | `auth/reset-password.fxml` | `ResetPasswordController` | — | P2 | **A3+A4+A5** (3 state: username → OTP → mật khẩu mới) |
| S1 | `app/welcome` | `pages/welcome/welcome.fxml` | `WelcomeController` | Chats | P3 | S1 |
| S2 | `app/dm/:userId` | `pages/chat/dm-page.fxml` | `DmChatController` | Chats | P4 | S2 |
| S3 | `app/group/:groupId/:channelId` | `pages/chat/group-page.fxml` | `GroupChatController` | GroupChannels | P4 | S3 |
| S4 | `app/group/:groupId/room/:roomId` | `pages/chat/room-page.fxml` | `RoomController` | GroupChannels | P4 | S4 |
| S5 | `app/friends` | `pages/friends/friends.fxml` | `FriendsController` | Friends | P5 | S5+S6 (tab + dialog Add friend) |
| S6 | `app/search` | `pages/friends/search-results.fxml` | `SearchResultsController` | Chats | P5 | S7 |
| S7 | `app/groups/discover` | `pages/groups/discover.fxml` | `DiscoverGroupsController` | Groups | P6 | S8 |
| S8 | `app/groups/:groupId/:tab` | `pages/groups/group-page.fxml` | `GroupPageController` | GroupChannels | P6 | **S10+S11+S12+S13** (tab: `overview\|members\|requests\|rooms\|settings`) |
| S9 | `app/settings/:pane` | `pages/account/settings.fxml` | `SettingsController` | Profile | P7 | **S14+S15+S19** (pane: `profile\|security\|preferences`) |
| S10 | `app/notifications` | `pages/notifications/notifications.fxml` | `NotificationsController` | Chats | P5 | S16 |

> Số thứ tự lệch với phase là do ưu tiên: Friends (S5/S6/S10) làm **trước** Groups (S7/S8) theo review.

## 3. Dialog (6)

| ID | FXML | Mở từ | Phase |
|---|---|---|---|
| D1 | `dialogs/create-group.fxml` | rail `+`, Discover, Groups sidebar | P6 |
| D2 | `dialogs/create-room.fxml` | Group sidebar `+`, Group settings → Rooms | P6 |
| D3 | `dialogs/add-email.fxml` | Settings → Security | P7 |
| D4 | `dialogs/change-password.fxml` | Settings → Security | P7 |
| D5 | `dialogs/verify-code.fxml` | dùng chung cho D3/D4/A3 (component `OtpInput`) | P2 (component) |
| D6 | `dialogs/confirm.fxml` | Kick, Leave, Delete room, Sign out | P1 (component) |

## 4. Overlay (8)

| ID | Thành phần | Kích thước | Phase |
|---|---|---|---|
| O1 | Emoji picker | 360×420 popup | P4 |
| O2 | Sticker picker | 360×300 popup | P4 |
| O3 | Voice recording bar | thay composer, cao 56 | P4 |
| O4 | Attachment tray | 320×96 popup | P4 |
| O5 | Incoming call | card 320×360 | P7 |
| O6 | Call window | panel 900×560 | P7 |
| O7 | Context menu | 200×auto | P6 |
| O8 | Toast + Badge | 360×56, badge 18 | P1 |

## 5. Điều hướng

```text
auth/sign-in ──▶ auth/sign-up
     │            auth/reset (state 1 → 2 → 3)
     └──(login ok)──▶ app/welcome
app/welcome ──▶ app/dm/:id | app/group/:g/:c
rail  Chats   ──▶ app/welcome          (sidebar Chats)
      Friends ──▶ app/friends          (sidebar Friends)
      Groups  ──▶ app/groups/discover  (sidebar Groups)
      Profile ──▶ app/settings/profile (sidebar Profile)
sidebar Chats row      ──▶ app/dm/:id | app/group/:g/:c
sidebar GroupChannels: # channel ──▶ app/group/:g/:c
                       🔊 room   ──▶ app/group/:g/room/:r
group header ⋯ ──▶ app/groups/:g/{members|requests|rooms|settings}
friends row    ──▶ app/dm/:id
search result  ──▶ app/dm/:id | app/groups/:g/overview
```

**Quy tắc**
- `Back` = `router.pop()`; stack rỗng → `app/welcome`.
- Đổi rail: reset stack content, **giữ** state sidebar (scroll/filter).
- `Esc`: đóng overlay → rồi mới pop route.
- Route lạ → `app/welcome` + toast `ERROR "Screen not found"`.
- **Mỗi route phải implement `Disposable.onDispose()`** (huỷ `EventSubscription`, đóng media).

## 6. Sidebar variant

| Variant | Header | Nội dung | Footer |
|---|---|---|---|
| `Chats` | "Chats" + search + `+` | chip `All / Unread / Groups` + list `ConversationRow` | avatar + tên + `⚙` |
| `Friends` | "Friends" + search | tab `All / Online / Pending` + list `FriendRow` | như trên |
| `Groups` | "Groups" + search | `MY GROUPS` + nút `+ Discover` | như trên |
| `GroupChannels` | tên group + `▾` + `+` | `TEXT CHANNELS`, `VOICE ROOMS`, `MEMBERS · N` | như trên |
| `Profile` | "You" | menu `Profile / Security / Preferences / Sign out` | như trên |

## 7. Ma trận trạng thái

| Màn | Empty | Loading | Error | Disabled |
|---|---|---|---|---|
| S1 Welcome | "No conversations yet" + CTA | skeleton 3 row | banner mất kết nối | — |
| S2/S3 Chat | "Say hello 👋" | skeleton bubble | banner + composer disabled | không có quyền gửi |
| S4 Room | "No one is here yet" | tile xám | "Can't join room" | room đầy (>10) |
| S5 Friends | "No friends yet" + Add | skeleton | retry | — |
| S6 Search | "No results for …" | skeleton | retry | — |
| S7 Discover | "No groups found" + Clear filter | skeleton card | retry | — |
| S8 Group page | tab rỗng có CTA riêng | skeleton | retry | ⋯ ẩn nếu thiếu quyền |
| S9 Settings | — | — | lỗi inline | Save disabled khi không dirty |
| S10 Notifications | "You're all caught up" | skeleton | retry | mark-all disabled |
| A3 Reset | — | Verify disabled khi <6 số | mã sai inline / hết hạn | resend 60 s |

## 8. Phím tắt

`Ctrl+K` search · `Ctrl+,` settings · `Enter` gửi/submit · `Shift+Enter` xuống dòng · `Esc` đóng overlay/pop · `Ctrl+Shift+M` toggle mic ở room/call.

## 9. Nút chưa hoạt động trong P1–P7 (mock)

Gọi điện · share màn hình · gửi/tải file thật · đăng xuất thật · xoá group · ban · đổi mật khẩu thật · gửi mail thật → hiện toast `INFO "Not available in preview"`. Danh sách này in trong `style-guide` để QA đối chiếu.
