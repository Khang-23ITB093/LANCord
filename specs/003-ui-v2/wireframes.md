# Wireframes — LANCord v2 (Rev 2: 13 màn + 8 overlay)

> **Rev 2 (ADR #23):** cắt từ 24 màn xuống **13 màn**. Các khối vẽ dưới đây **vẫn giữ nguyên** và trở thành nội dung của tab/pane/dialog. Bảng quy đổi:

| Màn Rev 2 (`screens-map.md`) | Dùng những khối vẽ nào dưới đây |
|---|---|
| A1 Sign in | A1 |
| A2 Sign up | A2 |
| **A3 Reset password** | A3 (state 1: username) → **A4** (state 2: OTP) → **A5** (state 3: mật khẩu mới) — **1 file FXML, 3 state** |
| S1 Shell + Welcome | S1 |
| S2 DM conversation | S2 |
| S3 Group text channel | S3 |
| S4 Room | S4 |
| **S5 Friends** | S5; **S6 trở thành dialog** `dialogs/add-friend.fxml` |
| S6 Search | S7 (đổi số) |
| S7 Discover groups | S8 (đổi số) |
| **S8 Group page** | **S10** (tab Overview) + **S11** (tab Requests) + **S12** (tab Settings) + **S13** (tab Members) + tab Rooms (dùng `S17` làm dialog tạo room) |
| **S9 Settings** | **S14** (pane Profile) + **S15** (pane Security) + **S19** (pane Preferences) — **1 file FXML, 3 pane** |
| S10 Notifications | S16 (đổi số) |
| Dialog | S9 → `dialogs/create-group.fxml` (**1 bước thay 3 bước**: giữ bước 2 Access + thêm tên/avatar ở cùng màn) · S17 → `dialogs/create-room.fxml` · S18 → component popover (không phải route) |

> Vẽ theo token trong `design-system.md`; ID khớp `screens-map.md`.
> Quy ước: `[ ]` = button, `( )` = radio/checkbox, `▸` = selected, `···` = menu, `●` = online dot, `✕` = close, `▾` = dropdown.
> Cửa sổ 1280 × 800. Mọi kích thước tính bằng px. Chữ trong ngoặc kép là **copy tiếng Anh** chính xác cần hiển thị.

---

# A. Auth (khung `auth-shell`)

## A1 · Sign in — `auth/sign-in.fxml`

```text
┌─────────────────────────────────┬──────────────────────────────────────────┐
│  BRAND PANEL 460                │  FORM PANEL (nền #E8ECF1)                │
│  gradient 135° #0068FF→#0047B3  │                                          │
│                                 │        ┌────────────────────────┐        │
│   ⬤ LC  LANCord                 │        │  card 380 × auto       │        │
│                                 │        │  (nền trắng, r12)      │        │
│   Chat, call and share your     │        │                        │        │
│   screen on the same LAN.       │        │  Sign in               │        │
│                                 │        │  Welcome back to LANCord│       │
│   ✓ No internet required        │        │                        │        │
│   ✓ Files stay on your network  │        │  Username              │        │
│   ✓ Screen share in one click   │        │  ┌──────────────────┐  │        │
│                                 │        │  │ khang            │  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  Password        Forgot?│       │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  │ ••••••••    (eye)│  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  ( ) Keep me signed in │        │
│                                 │        │  [    Sign in     ]    │        │
│                                 │        │  ────────  or  ────────│        │
│                                 │        │  [ Create an account ] │        │
│                                 │        │  ▸ Server settings  ▾  │        │
│                                 │        │    IP  [10.0.0.5   ]   │        │
│                                 │        │    Port[8888       ]   │        │
│                                 │        └────────────────────────┘        │
│                                 │        LANCord 1.0 · LAN only            │
└─────────────────────────────────┴──────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `usernameField` | TextField 40 | placeholder `khang` | error border đỏ | submit khi Enter |
| 2 | `passwordField` | PasswordField 40 + eye toggle | `••••••••` | hiện/ẩn | — |
| 3 | `forgotLink` | Hyperlink 13 | `Forgot?` | — | → A3 |
| 4 | `rememberCheck` | CheckBox | `Keep me signed in` | — | lưu `Preferences` |
| 5 | `signInBtn` | Button primary 48 full | `Sign in` | loading spinner | → `app/welcome` (mock: `khang/123456`) |
| 6 | `createAccountLink` | Button soft 40 full | `Create an account` | — | → A2 |
| 7 | `serverSettingsToggle` | Hyperlink + chevron | `Server settings` | mở/đóng | mở 2 field dưới |
| 8 | `serverIpField`, `serverPortField` | TextField 36 | `10.0.0.5` / `8888` | validate 1024–65535 | prefill `Preferences` |
| 9 | `formError` | Label 13 `-zc-danger` | `Wrong username or password` | ẩn/hiện | hiện dưới field |

**Ghi chú:** panel trái ẩn khi cửa sổ < 1100 → form căn giữa toàn cửa sổ. Không auto-login ở P2.

## A2 · Sign up — `auth/sign-up.fxml`

```text
┌─────────────────────────────────┬──────────────────────────────────────────┐
│  BRAND PANEL 460 (như A1,       │        ┌────────────────────────┐        │
│  tagline: "Create your account  │        │  Create your account   │        │
│  and start chatting.")          │        │  Join the LAN workspace│        │
│                                 │        │                        │        │
│                                 │        │  Username              │        │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  Display name (optional)│       │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  Password              │        │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  Confirm password      │        │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  ( ) I agree to the    │        │
│                                 │        │      LAN rules         │        │
│                                 │        │  [   Create account  ] │        │
│                                 │        │  Already have one? Sign in│     │
│                                 │        └────────────────────────┘        │
└─────────────────────────────────┴──────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | Rule | Behavior |
|---|---|---|---|---|---|
| 1 | `usernameField` | TextField | `Username` | ≥3, không dấu cách, unique | validate on blur |
| 2 | `displayNameField` | TextField | `Display name (optional)` | trống → dùng username | — |
| 3 | `passwordField` | PasswordField | `Password` | ≥6 | — |
| 4 | `confirmField` | PasswordField | `Confirm password` | phải khớp | lỗi inline |
| 5 | `rulesCheck` | CheckBox | `I agree to the LAN rules` | bắt buộc | disable button |
| 6 | `createBtn` | Button primary | `Create account` | — | → A1 + toast `SUCCESS "Account created"` |

## A3 · Forgot password — `auth/forgot-password.fxml`

```text
┌─────────────────────────────────┬──────────────────────────────────────────┐
│  BRAND PANEL 460                │        ┌────────────────────────┐        │
│                                 │        │  ← Back                │        │
│                                 │        │  Reset your password   │        │
│                                 │        │  We'll send a 6-digit  │        │
│                                 │        │  code to the email     │        │
│                                 │        │  linked to your account│        │
│                                 │        │                        │        │
│                                 │        │  Username              │        │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  [   Send code    ]    │        │
│                                 │        │                        │        │
│                                 │        │  ⓘ No verified email?  │        │
│                                 │        │  Ask your group owner. │        │
│                                 │        └────────────────────────┘        │
└─────────────────────────────────┴──────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `backBtn` | IconButton chevron-left | `Back` | — | → A1 |
| 2 | `usernameField` | TextField | `Username` | error | — |
| 3 | `sendBtn` | Button primary | `Send code` | loading | → A4, toast `INFO "Code sent"` |
| 4 | `noEmailHint` | Label 13 | `No verified email? Ask your group owner.` | luôn hiện | — |

## A4 · Verify code — `auth/verify-code.fxml`

```text
┌─────────────────────────────────┬──────────────────────────────────────────┐
│  BRAND PANEL 460                │        ┌────────────────────────┐        │
│                                 │        │  ← Back                │        │
│                                 │        │  Enter your code       │        │
│                                 │        │  Sent to k•••@gmail.com│        │
│                                 │        │                        │        │
│                                 │        │  ┌──┐┌──┐┌──┐┌──┐┌──┐┌──┐│       │
│                                 │        │  │ 3││ 1││  ││  ││  ││  ││       │
│                                 │        │  └──┘└──┘└──┘└──┘└──┘└──┘│       │
│                                 │        │  Code expires in 09:41 │        │
│                                 │        │  [     Verify      ]   │        │
│                                 │        │  Resend code (60s)     │        │
│                                 │        └────────────────────────┘        │
└─────────────────────────────────┴──────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `otpInput` | OtpInput 6 × 48×56 | — | focus / đủ / lỗi đỏ | tự nhảy ô, paste 6 số, `Enter` submit |
| 2 | `countdownLabel` | Label 13 | `Code expires in 09:41` | đổi mỗi giây | hết hạn → khoá nút + hiện resend |
| 3 | `verifyBtn` | Button primary | `Verify` | disabled khi < 6 số | đúng → A5; sai → rung + `Invalid code` |
| 4 | `resendBtn` | Hyperlink | `Resend code (60s)` | disable 60 s | gửi lại |
| 5 | `maskedEmailLabel` | Label 13 `-zc-ink-2` | `Sent to k•••@gmail.com` | — | — |

## A5 · New password — `auth/new-password.fxml`

```text
┌─────────────────────────────────┬──────────────────────────────────────────┐
│  BRAND PANEL 460                │        ┌────────────────────────┐        │
│                                 │        │  Set a new password    │        │
│                                 │        │  Your code is verified.│        │
│                                 │        │                        │        │
│                                 │        │  New password          │        │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  ▮▮▮▯ weak/strong     │        │
│                                 │        │  Confirm password      │        │
│                                 │        │  ┌──────────────────┐  │        │
│                                 │        │  └──────────────────┘  │        │
│                                 │        │  [  Save password  ]   │        │
│                                 │        └────────────────────────┘        │
│                                 │        [✓] Password changed → Sign in    │
└─────────────────────────────────┴──────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `newPasswordField` | PasswordField | `New password` | lỗi | ≥6 |
| 2 | `strengthBar` | HBox 3 segment 4×32 | — | 1/2/3 đỏ-cam-xanh | theo độ dài + loại ký tự |
| 3 | `confirmField` | PasswordField | `Confirm password` | lỗi khớp | — |
| 4 | `saveBtn` | Button primary | `Save password` | — | → A1 + toast success |
| 5 | `successBanner` | HBox xanh nhạt | `Password changed → Sign in` | ẩn/hiện | — |

---

# B. Shell & Chat

## S1 · App shell + Welcome — `app/welcome`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Chats (280)      │ CONTENT · Welcome                   │
│ 72     │ ┌────────────────────────┐ │                                     │
│        │ │ Chats          ⌕   [+] │ │            ⬤ LC                     │
│  ⬤LC   │ ├────────────────────────┤ │       Welcome back, Khang           │
│        │ │ ⌕ Search               │ │   Pick up where you left off.       │
│  ▸💬   │ ├────────────────────────┤ │                                     │
│   👥   │ │ [All][Unread][Groups]  │ │   ┌──────────┐ ┌──────────┐        │
│   ⊞    │ ├────────────────────────┤ │   │  New     │ │  Add     │        │
│        │ │ ⬤ bob           12:04  │ │   │  group   │ │  friend  │        │
│   ⊕    │ │   "see you at 3"   ②   │ │   └──────────┘ └──────────┘        │
│        │ ├────────────────────────┤ │                                     │
│        │ │ ⬤ VKU Network    11:48 │ │   RECENT                            │
│        │ │   alice: hi all        │ │   ┌───────────────────────────────┐ │
│        │ ├────────────────────────┤ │   │ bob · "see you at 3"    12:04 │ │
│        │ │   Design Team     hôm  │ │   ├───────────────────────────────┤ │
│        │ │   you: ok              │ │   │ VKU Network · alice: hi 11:48 │ │
│        │ │                        │ │   └───────────────────────────────┘ │
│  ⬤K    │ └────────────────────────┘ │                                     │
│  ⚙     │  ⬤ khang  ● Online    ⚙  │                                     │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `railLogo` | Button 44 tròn gradient | `LC` | — | → `app/welcome` |
| 2 | `railChatsBtn` … `railGroupsBtn` | ToggleButton 44 radius 12 | tooltip `Chats/Friends/Groups` | active nền `-zc-blue-soft`, icon xanh | đổi route + đổi sidebar variant |
| 3 | `railCreateBtn` | IconButton plus | `Create` | — | menu: New group / Add friend |
| 4 | `railProfileBtn` | `AvatarView` 36 + `StatusDot` | — | online | → `app/me/profile` |
| 5 | `sidebarTitle` | Label 24/700 | `Chats` | đổi theo variant | — |
| 6 | `sidebarSearch` | SearchField | `Search` | focus | `Ctrl+K` → S7 |
| 7 | `filterChips` | ToggleGroup 3 chip | `All` `Unread` `Groups` | active xanh | lọc list |
| 8 | `conversationList` | ListView / VBox scroll | 6 row | empty/loading | click → S2/S3 |
| 9 | `unreadBadgeRail` | Badge trên icon | `②` | ẩn khi 0 | — |
| 10 | `userFooter` | HBox 56 | `khang` + `● Online` | disconnected → đỏ | click → menu sign out |

**Ghi chú:** title bar OS hiện `LANCord — Preview (MOCK)` ở P1–P7.

## S2 · DM conversation — `app/dm/:userId`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Chats            │ HEADER 56                           │
│        │  … (như S1)                │ ┌──┐ bob            ● Online  ☎ 🎥 ⌕ ⋯│
│        │                            │ │⬤ │ Active now                        │
│        │                            │ └──┘ ─────────────────────────────────│
│        │                            │                                     │
│        │                            │  Thread nền #E8ECF1                 │
│        │                            │                                     │
│        │                            │        ┌─── Today ───┐               │
│        │                            │        └─────────────┘               │
│        │                            │  ┌───────────────────────┐          │
│        │                            │  │ Hey, are you free at 3?│          │
│        │                            │  └────────────────────────┘ 10:02    │
│        │                            │  ┌───────────────────────┐  tail ◣  │
│        │                            │  │ Yeah. Sending the file │          │
│        │                            │  └────────────────────────┘ 10:03    │
│        │                            │              ┌────────────────────┐  │
│        │                            │              │ 📎 report_v2.pdf   │  │
│        │                            │              │ 2.4 MB   [Download]│  │
│        │                            │              └────────────────────┘◢ │
│        │                            │                            Seen 10:04 │
│        │                            │ ┌───────────────────────────────────┐│
│        │                            │ │ 😊 📎  Message…              🎤   ││
│        │                            │ └───────────────────────────────────┘│
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `dmHeaderAvatar` | AvatarView 38 + StatusDot | initials | online/offline | click → S18 popover |
| 2 | `dmHeaderName` | Label 17/600 | `bob` | — | — |
| 3 | `dmHeaderPresence` | Label 11 | `● Active now` | `● Offline` xám | — |
| 4 | `callBtn` / `videoBtn` | IconButton 36 | tooltip `Voice call` / `Video call` | disabled nếu offline (P8) | P1–P7: toast `Not available in preview` |
| 5 | `headerMoreBtn` | IconButton ⋯ | `More` | — | menu: Mute, Block, Clear history |
| 6 | `threadScroll` + `threadBox` | ScrollPane + VBox | — | empty: "Say hello 👋" | auto-scroll khi gửi/nhận; load 50 tin |
| 7 | `daySeparator` | DaySeparator | `Today` / `Yesterday` / `Nov 12` | — | chèn theo ngày |
| 8 | `chatBubble` | ChatBubble | — | in/out, run, failed | xem C11 |
| 9 | `composer` | MessageComposer | `Message…` | disabled nếu mất kết nối | Enter gửi |
| 10 | `seenLabel` | Label 10 | `Seen 10:04` | chỉ tin cuối của mình | P9 |

**Bubble spec:** ra `#DBEBFF`, text `#14223A`, tail góc **dưới-phải** 5; vào `#FFFFFF`, text `#1A1A1A`, tail **dưới-trái** 5, shadow level 1; radius còn lại 16; max-width 78 % (≈ 700 px); padding 9/13; cùng người: gap 2, khác người 12, ngày mới 20.

## S3 · Group text channel — `app/group/:groupId/:channelId`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · GroupChannels    │ HEADER 56                           │
│        │ ┌────────────────────────┐ │ # general         12 members  ⌕ 👥 ⋯│
│        │ │ VKU Network        ▾ + │ │ Ask anything about the course        │
│        │ ├────────────────────────┤ ├─────────────────────────────────────┤
│        │ │ TEXT CHANNELS          │ │  ┌─ Today ─┐                        │
│        │ │ # ▸general             │ │  ┌──┐ alice  10:12                   │
│        │ │ # announcements        │ │  │⬤ │ Did anyone try the UDP fix?   │
│        │ │ # homework             │ │  └──┘                                │
│        │ │                        │ │  ┌──┐ khang                    │
│        │ │ VOICE ROOMS            │ │  │⬤ │ ┌─────────────────────────┐   │
│        │ │ 🔊 Room A        2 ●   │ │  └──┘ │ Yes, it was the MTU.    │   │
│        │ │ 🔊 Study room          │ │       │ Sending the patch now.  │   │
│        │ │ + Create room          │ │       └─────────────────────────┘   │
│        │ │                        │ │                                     │
│        │ │ MEMBERS · 9            │ │ ┌───────────────────────────────────┐│
│        │ │ ⬤ alice  👑            │ │ │ 😊 📎  Message #general…     🎤   ││
│        │ │ ⬤ khang                │ │ └───────────────────────────────────┘│
│  ⬤K    │ └────────────────────────┘ │                                     │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `groupSidebarHeader` | HBox 56 | tên group + `▾` + `+` | — | `▾` → menu Leave/Settings; `+` → create channel/room |
| 2 | `textChannelsSection` | VBox + Label section 11/600 | `TEXT CHANNELS` | — | — |
| 3 | `channelRow` | ChannelRow 36 | `# general` | active `blue-soft` + vạch trái 3 | → S3 |
| 4 | `roomsSection` | VBox | `VOICE ROOMS` | — | — |
| 5 | `roomRow` | RoomRow 36 | `🔊 Room A` + `2 ●` | trống: `Empty` | → S4 (join) |
| 6 | `createRoomLink` | Button ghost | `+ Create room` | chỉ owner/admin | → S17 |
| 7 | `membersShortcut` | Button ghost | `MEMBERS · 9` | — | → S13 |
| 8 | `channelHeader` | Label 17/600 | `# general` | — | — |
| 9 | `channelTopic` | Label 13/400 | `Ask anything about the course` | sửa được nếu owner | — |
| 10 | `membersBtn` | IconButton users | `Members` | — | → S13 |
| 11 | `thread` + `composer` | như S2 | `Message #general…` | disabled nếu không phải member | — |

## S4 · Room (voice/screen) — `app/group/:groupId/room/:roomId`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · GroupChannels    │ HEADER 56                           │
│        │  …                         │ 🔊 Room A         2 in room  [Leave]│
│        │                            ├─────────────────────────────────────┤
│        │                            │ ┌───────────────────┬─────────────┐ │
│        │                            │ │ PARTICIPANTS      │ TEXT 320    │ │
│        │                            │ │ ┌───────────────┐ │ ┌─────────┐ │ │
│        │                            │ │ │   ( alice )   │ │ │ alice   │ │ │
│        │                            │ │ │   screen      │ │ │ joined  │ │ │
│        │                            │ │ │   sharing 🔴  │ │ ├─────────┤ │ │
│        │                            │ │ └───────────────┘ │ │ khang   │ │ │
│        │                            │ │ ┌───────────────┐ │ │ hi      │ │ │
│        │                            │ │ │   ( khang )   │ │ └─────────┘ │ │
│        │                            │ │ │   camera off  │ │             │ │
│        │                            │ │ └───────────────┘ │ ┌─────────┐ │ │
│        │                            │ │                   │ │Message… │ │ │
│        │                            │ │ [🎙][📷][🖥]  [✖] │ │         │ │ │
│        │                            │ └───────────────────┴─────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `roomHeaderName` | Label 17/600 | `🔊 Room A` | — | — |
| 2 | `roomCountLabel` | Label 13 | `2 in room` | `No one is here yet` | đổi theo `ROOM_STATE` |
| 3 | `leaveBtn` | Button danger 32 | `Leave` | — | rời room, về S3 |
| 4 | `participantGrid` | TilePane 2 cột | tile 320×180 | camera off → avatar; share → viền đỏ + badge `LIVE` | click tile → phóng to (P12) |
| 5 | `micBtn` | ToggleButton 36 | icon mic | on xanh / off đỏ gạch chéo | P1–P7 toast |
| 6 | `camBtn` | ToggleButton 36 | icon camera | như trên | — |
| 7 | `screenBtn` | ToggleButton 36 | icon screen | đang share = đỏ | chỉ 1 người share (P10) |
| 8 | `hangupBtn` | Button 36 danger | `✖` | — | rời + dừng stream |
| 9 | `roomThread` + `roomComposer` | như S2 | `Message Room A…` | — | chat trong room |

**Ghi chú:** room riêng có IP multicast riêng → người ở `# general` không thấy stream của room.

---

# C. Friends & Search

## S5 · Friends — `app/friends`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Friends          │ CONTENT                             │
│        │ ┌────────────────────────┐ │ Friends                             │
│        │ │ Friends        ⌕   [+] │ │ ┌───────────────────────────────┐   │
│        │ ├────────────────────────┤ │ │ All │ Online │ Pending  ②     │   │
│        │ │ ⌕ Search               │ │ └───────────────────────────────┘   │
│        │ ├────────────────────────┤ │ ┌───────────────────────────────┐   │
│        │ │ [All][Online][Pending②]│ │ │ ⬤ alice  ● Active now         │   │
│        │ ├────────────────────────┤ │ │   [Message]              ⋯   │   │
│        │ │ ⬤ alice        alice   │ │ ├───────────────────────────────┤   │
│        │ │ ⬤ bob          bob     │ │ │ ⬤ bob  ● Active now           │   │
│        │ │ ⬤ carol        carol   │ │ │   [Message]              ⋯   │   │
│        │ │   dave (offline)       │ │ ├───────────────────────────────┤   │
│        │ │                        │ │ │   carol  Last seen 2h ago     │   │
│        │ └────────────────────────┘ │ │   [Message]              ⋯   │   │
│        │  ⬤ khang ● Online    ⚙  │ └───────────────────────────────┘   │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `friendsTabs` | Segmented 3 + Badge | `All` `Online` `Pending` | active xanh | lọc list |
| 2 | `friendsList` | VBox scroll row 64 | 6 bạn | empty: "No friends yet" + `Add friend` | — |
| 3 | `friendRow` | FriendRow | tên + `● Active now` / `Last seen 2h ago` | online nhạt | click → S2 |
| 4 | `messageBtn` | Button soft 32 | `Message` | — | → S2 |
| 5 | `moreBtn` | IconButton ⋯ | — | — | Remove friend / Block |
| 6 | `addFriendBtn` | Button primary 32 | `Add friend` | — | → S6 |
| 7 | `pendingBadge` | Badge | `②` | ẩn khi 0 | — |

## S6 · Add friend — `app/friends/add`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Friends          │ Add friend                          │
│        │  …                         │ Find people on LANCord by username. │
│        │                            │ ┌─────────────────────────────────┐ │
│        │                            │ │ ⌕ Search username…     [Search] │ │
│        │                            │ └─────────────────────────────────┘ │
│        │                            │ RESULTS                             │
│        │                            │ ┌─────────────────────────────────┐ │
│        │                            │ │ ⬤ alice   @alice                │ │
│        │                            │ │                [ Add friend ]   │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ⬤ dave    @dave                 │ │
│        │                            │ │                [ Requested  ]   │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ⬤ erin    @erin                 │ │
│        │                            │ │                [ Friends  ]     │ │
│        │                            │ └─────────────────────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `searchField` | SearchField + Button primary | `Search username…` / `Search` | loading | debounce 300 ms (mock) |
| 2 | `resultList` | VBox row 64 | — | empty: "No user found" | — |
| 3 | `addBtn` | Button soft/primary 32 | `Add friend` / `Requested` / `Friends` | 3 trạng thái | Add → đổi `Requested` + toast |
| 4 | `hintLabel` | Label 13 | `You can also invite from a group's member list.` | — | — |

## S7 · Search results — `app/search`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Chats            │ ⌕ network group…              [Esc] │
│        │  …                         ├─────────────────────────────────────┤
│        │                            │ PEOPLE                              │
│        │                            │ ┌─────────────────────────────────┐ │
│        │                            │ │ ⬤ alice  @alice   [Message]     │ │
│        │                            │ │ ⬤ bob    @bob     [Message]     │ │
│        │                            │ └─────────────────────────────────┘ │
│        │                            │ GROUPS                              │
│        │                            │ ┌─────────────────────────────────┐ │
│        │                            │ │ ⬤ VKU Network  Approval · 12    │ │
│        │                            │ │                       [Request] │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ⬤ LAN Gamers   Open · 7         │ │
│        │                            │ │                       [Join   ] │ │
│        │                            │ └─────────────────────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `globalSearchField` | SearchField 40 lớn | `Search people and groups…` | focus khi mở | `Ctrl+K` mở route này |
| 2 | `peopleSection` | VBox + section title | `PEOPLE` | ẩn nếu 0 | — |
| 3 | `groupsSection` | VBox | `GROUPS` | ẩn nếu 0 | — |
| 4 | `joinBtn` | Button soft/primary 32 | `Join` / `Request` / `Member` | theo `join_policy` + membership | → toast / S10 |
| 5 | `noResults` | EmptyState | `No results for "…"` | — | — |

---

# D. Groups

## S8 · Discover groups — `app/groups/discover`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Groups           │ Discover groups                     │
│        │ ┌────────────────────────┐ │ ┌─────────────────────────────────┐ │
│        │ │ Groups         ⌕   [+] │ │ │ ⌕ Search groups…                │ │
│        │ ├────────────────────────┤ │ └─────────────────────────────────┘ │
│        │ │ ⌕ Search               │ │ (All) (Open) (Need approval)        │
│        │ ├────────────────────────┤ │ ┌─────────────────┐┌──────────────┐ │
│        │ │ MY GROUPS              │ │ │ ⬤ VKU Network   ││ ⬤ LAN Gamers │ │
│        │ │ ⊞ VKU Network      12  │ │ │ Approval · 12   ││ Open · 7     │ │
│        │ │ ⊞ Design Team      5  │ │ │ 3 rooms         ││ 1 room       │ │
│        │ │ ⊞ LAN Gamers       7  │ │ │ [ Request    ]  ││ [ Join     ] │ │
│        │ │                        │ │ ├─────────────────┤├──────────────┤ │
│        │ │ [ + Discover ]         │ │ │ ⬤ Study Hall    ││ …            │ │
│        │ └────────────────────────┘ │ │ Open · 20       ││              │ │
│        │  ⬤ khang ● Online    ⚙  │ └─────────────────┘└──────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `myGroupsList` | VBox row 44 | `MY GROUPS` | empty: "No groups yet" | click → S10 profile / S3 |
| 2 | `discoverBtn` | Button soft full | `+ Discover` | — | chuyển focus sang content |
| 3 | `groupSearch` | SearchField | `Search groups…` | loading | debounce 300 ms |
| 4 | `policyChips` | ToggleGroup 3 | `All` `Open` `Need approval` | active xanh | lọc |
| 5 | `groupGrid` | GridPane 2 cột, gap 16 | `GroupCard` 296×176 | empty: "No groups found" + Clear filter | — |
| 6 | `joinBtn` (trong card) | Button 32 | `Join` `Request` `Pending` `Member` | 4 trạng thái | Join → immediate; Request → `Pending`; Member → mở group |

## S9 · Create group wizard — `dialogs/create-group.fxml`

```text
┌──────────────────────────────────────────────────────────────┐
│  Create a group                                          ✕   │
│  ①───②───③                                                   │
├──────────────────────────────────────────────────────────────┤
│  STEP 1 · Group details                                      │
│                                                              │
│   ┌────┐   Group name                                        │
│   │ LC │   ┌───────────────────────────────────────────────┐  │
│   │ ⬆  │   │ VKU Network                                   │  │
│   └────┘   └───────────────────────────────────────────────┘  │
│  Upload                                                     │
│            Description (optional)                            │
│            ┌───────────────────────────────────────────────┐  │
│            │ For the network programming course            │  │
│            └───────────────────────────────────────────────┘  │
│                                            0 / 200           │
├──────────────────────────────────────────────────────────────┤
│                                     [ Cancel ]  [ Continue ] │
└──────────────────────────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `stepper` | Stepper 3 bước | `Details / Access / Invite` | bước xong = check xanh | — |
| 2 | `avatarPicker` | StackPane 72 + nút `⬆` | `Upload` | placeholder initials | chọn file → crop (P7 dùng chung) |
| 3 | `nameField` | TextField 40 | `VKU Network` | error nếu trống | disable `Continue` |
| 4 | `descField` | TextArea 3 dòng | `For the network programming course` | đếm 0/200 | — |

**Step 2 · Access**

```text
│  STEP 2 · Who can join                                       │
│   (•) Open          Anyone can join instantly                │
│   ( ) Need approval The owner approves each request          │
│   ( ) Invite only   Only people you invite can join          │
│   ( ) List this group in Discover          [on]              │
│                                     [ Back ]  [ Continue ]   │
```

**Step 3 · Invite**

```text
│  STEP 3 · Invite friends (optional)                          │
│   ┌────────────────────────────────────────────────────────┐ │
│   │ ⌕ Search friends…                                      │ │
│   ├────────────────────────────────────────────────────────┤ │
│   │ (✓) ⬤ alice  @alice                                    │ │
│   │ ( ) ⬤ bob    @bob                                      │ │
│   │ (✓) ⬤ carol  @carol                                    │ │
│   └────────────────────────────────────────────────────────┘ │
│                                      [ Back ]  [ Create ]    │
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 5 | `policyOpen/Approval/Invite` | RadioButton card 64 | `Open` / `Need approval` / `Invite only` + mô tả | chọn 1 |
| 6 | `listedToggle` | Switch | `List this group in Discover` | — |
| 7 | `inviteSearch` + `inviteList` | SearchField + CheckBox list | `Search friends…` | chọn nhiều |
| 8 | `createBtn` | Button primary | `Create` | tạo group + toast + vào S3 `# general` |

## S10 · Group profile — `app/groups/:groupId`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Groups           │ ┌─────────────────────────────────┐ │
│        │  …                         │ │  cover gradient 160             │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ┌────┐ VKU Network              │ │
│        │                            │ │ │ LC │ Network programming      │ │
│        │                            │ │ └────┘ [Approval] 12 members    │ │
│        │                            │ │        [ Request to join ]      │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ About │ Members ├────────────── │ │
│        │                            │ │ For the network programming     │ │
│        │                            │ │ course. Weekly lab at 3pm.      │ │
│        │                            │ │                                 │ │
│        │                            │ │ Owner      ⬤ khang             │ │
│        │                            │ │ Created    Nov 12, 2026         │ │
│        │                            │ │ Channels   # general, # homework│ │
│        │                            │ │ Rooms      🔊 Room A, 🔊 Study  │ │
│        │                            │ └─────────────────────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `coverPane` | Region 160 gradient | — | ảnh nếu có | — |
| 2 | `groupAvatar` | AvatarView 72 | `LC` | — | — |
| 3 | `groupName` / `groupDesc` | Label 20/700, 13 | `VKU Network` / mô tả | — | — |
| 4 | `policyChip` | Chip | `Approval` / `Open` / `Invite only` | màu theo policy | tooltip giải thích |
| 5 | `memberCount` | Label 13 | `12 members` | — | → S13 |
| 6 | `primaryAction` | Button 40 | `Request to join` / `Pending` / `Open group` / `Leave group` | 4 trạng thái | đổi trạng thái + toast |
| 7 | `tabs` | Segmented | `About` `Members` | — | — |
| 8 | `ownerRow` | HBox | `Owner  ⬤ khang` | — | click → S18 |

## S11 · Join requests — `app/groups/:groupId/requests`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · GroupChannels    │ Join requests          3 pending    │
│        │  …                         │ ┌─────────────────────────────────┐ │
│        │                            │ │ ⬤ dave   @dave                 │ │
│        │                            │ │   Requested 2h ago              │ │
│        │                            │ │   [ Approve ]      [ Decline ]  │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ⬤ erin   @erin                 │ │
│        │                            │ │   Requested 5h ago              │ │
│        │                            │ │   [ Approve ]      [ Decline ]  │ │
│        │                            │ └─────────────────────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `pendingCount` | Label 13 | `3 pending` | 0 → `No pending requests` | — |
| 2 | `requestList` | VBox row 72 | — | empty state | — |
| 3 | `approveBtn` | Button primary 32 | `Approve` | — | row rời list + toast + member count +1 |
| 4 | `declineBtn` | Button outline 32 | `Decline` | — | row rời list |
| 5 | `requesterName` | Label + `@username` | `dave` | — | click → S18 |

**Quyền:** chỉ OWNER/ADMIN thấy màn này (menu ⋯ của group). Member thường không thấy.

## S12 · Group settings — `app/groups/:groupId/settings`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · GroupChannels    │ Group settings                      │
│        │  …                         │ ┌──────────────┬──────────────────┐ │
│        │                            │ │ Overview   ▸ │ Group name       │ │
│        │                            │ │ Members      │ ┌──────────────┐ │ │
│        │                            │ │ Join policy  │ │ VKU Network  │ │ │
│        │                            │ │ Rooms        │ └──────────────┘ │ │
│        │                            │ │ Danger zone  │ Description      │ │
│        │                            │ │              │ ┌──────────────┐ │ │
│        │                            │ │              │ │ …            │ │ │
│        │                            │ │              │ └──────────────┘ │ │
│        │                            │ │              │ [Avatar] Change  │ │
│        │                            │ │              │                  │ │
│        │                            │ │              │ [ Save changes ] │ │
│        │                            │ └──────────────┴──────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 1 | `settingsNav` | ListView 200 | `Overview` `Members` `Join policy` `Rooms` `Danger zone` | đổi panel phải |
| 2 | `nameField` / `descField` | TextField / TextArea | `Group name` / `Description` | dirty → bật Save |
| 3 | `policyRadio` | 3 RadioButton card | `Open` / `Need approval` / `Invite only` | đổi policy (chỉ owner) |
| 4 | `listedSwitch` | Switch | `List in Discover` | — |
| 5 | `roomManager` | VBox row 44 + `+ Create room` | danh sách room | xoá room (confirm) |
| 6 | `saveBar` | HBox sticky bottom | `[ Save changes ]` | disabled khi không dirty |
| 7 | `dangerZone` | HBox | `Delete group` (đỏ) | confirm 2 bước (P12) |

## S13 · Members & roles — `app/groups/:groupId/members`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · GroupChannels    │ Members · 9        ⌕ Search  [Role ▾]│
│        │  …                         │ ┌─────────────────────────────────┐ │
│        │                            │ │ ⬤ khang   @khang   [Owner]  ⋯   │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ⬤ alice   @alice   [Admin]  ⋯   │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ⬤ bob     @bob              ⋯   │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ⬤ carol   @carol  ● Active  ⋯   │ │
│        │                            │ └─────────────────────────────────┘ │
│        │                            │ ┌──────────────┐                    │
│        │                            │ │ Make admin   │  ← menu ⋯          │
│        │                            │ │ Transfer own.│                    │
│        │                            │ │ Kick         │                    │
│        │                            │ └──────────────┘                    │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `memberSearch` | SearchField 32 | `Search` | — | lọc client-side |
| 2 | `roleFilter` | MenuButton 32 | `Role  ▾` → All/Owner/Admin/Member | — | lọc |
| 3 | `memberList` | VBox row 56 | 9 member | empty | — |
| 4 | `roleChip` | Chip | `Owner` `Admin` — | màu: owner xanh đậm, admin xanh nhạt | — |
| 5 | `memberMore` | IconButton ⋯ | — | ẩn nếu không có quyền hoặc target = mình | mở menu O7 |
| 6 | `kickItem` | MenuItem đỏ | `Kick` | — | → `ConfirmDialog` "Kick bob?" → row mất + toast |
| 7 | `transferItem` | MenuItem | `Transfer ownership` | chỉ owner | confirm 2 bước |

---

# E. Account

## S14 · Profile — `app/me/profile`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Profile          │ Profile                             │
│        │ ┌────────────────────────┐ │ ┌─────────────────────────────────┐ │
│        │ │ You                    │ │ │        ┌──────┐                 │ │
│        │ ├────────────────────────┤ │ │        │  LC  │   [Change photo]│ │
│        │ │ ▸ Profile              │ │ │        └──────┘                 │ │
│        │ │   Security             │ │ │   Display name                  │ │
│        │ │   Preferences          │ │ │   ┌───────────────────────────┐ │ │
│        │ │                        │ │ │   │ Khang                     │ │ │
│        │ │                        │ │ │   └───────────────────────────┘ │ │
│        │ │                        │ │ │   Username  @khang  (read-only) │ │
│        │ │                        │ │ │   ┌───────────────────────────┐ │ │
│        │ │                        │ │ │   │ khang                     │ │ │
│        │ │                        │ │ │   └───────────────────────────┘ │ │
│        │ │                        │ │ │   Email                         │ │
│        │ │                        │ │ │   khang@gmail.com  [Verified ✓] │ │
│        │ │                        │ │ │   [ Save changes ]              │ │
│        │ │                        │ │ └─────────────────────────────────┘ │
│        │ │  ⬤ khang ● Online   ⚙ │ │                                     │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `avatarBig` | AvatarView 96 | initials/ảnh | hover hiện overlay camera | click → `AvatarCropDialog` |
| 2 | `changePhotoBtn` | Button soft 32 | `Change photo` | — | chọn PNG/JPG ≤ 2 MB |
| 3 | `displayNameField` | TextField 40 | `Khang` | ≥2 ký tự | dirty → bật Save |
| 4 | `usernameField` | TextField read-only | `khang` | disabled | tooltip "Username can't be changed" |
| 5 | `emailValue` | Label + Chip | `khang@gmail.com` + `Verified ✓` | chưa có → `Add email` button | → S15 |
| 6 | `saveBtn` | Button primary 40 | `Save changes` | disabled khi không dirty | toast `Profile updated` |

## S15 · Security — `app/me/security`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Profile          │ Security                            │
│        │  …                         │ ┌─────────────────────────────────┐ │
│        │                            │ │ EMAIL                           │ │
│        │                            │ │ khang@gmail.com    [Verified ✓] │ │
│        │                            │ │ [ Change email ]                │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ PASSWORD                        │ │
│        │                            │ │ Last changed Nov 12, 2026       │ │
│        │                            │ │ [ Change password ]             │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ RECOVERY                        │ │
│        │                            │ │ Forgot your password?           │ │
│        │                            │ │ [ Send reset code to email ]    │ │
│        │                            │ └─────────────────────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `emailStatus` | HBox | `khang@gmail.com` + Chip `Verified ✓` | chưa xác thực → `Not verified` vàng + `Verify now` | — |
| 2 | `changeEmailBtn` | Button soft | `Change email` | — | → `AddEmailDialog` (nhập mail → OTP) |
| 3 | `passwordStatus` | Label 13 | `Last changed Nov 12, 2026` | — | — |
| 4 | `changePasswordBtn` | Button soft | `Change password` | — | → `ChangePasswordDialog` (mật khẩu hiện tại → OTP → mật khẩu mới) |
| 5 | `sendResetBtn` | Button outline | `Send reset code to email` | disabled nếu chưa verify email | → toast + A4 |

## S16 · Notifications — `app/notifications`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Chats            │ Notifications      [ Mark all read ]│
│        │  …                         │ ┌─────────────────────────────────┐ │
│        │                            │ │ ● 💬 bob sent you 2 messages    │ │
│        │                            │ │     2 minutes ago                │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ ● 👥 alice requested to join    │ │
│        │                            │ │     VKU Network · 1 hour ago     │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │   ✓ khang approved your request │ │
│        │                            │ │     Yesterday                    │ │
│        │                            │ └─────────────────────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `markAllBtn` | Button soft 32 | `Mark all read` | disabled khi 0 unread | badge về 0 |
| 2 | `notificationList` | VBox row 64 | — | empty: "You're all caught up" | — |
| 3 | `unreadDot` | Circle 8 xanh | — | ẩn khi đã đọc | — |
| 4 | `notificationRow` | HBox icon + 2 dòng text | — | click → điều hướng tới hội thoại/group | đánh dấu đã đọc |

## S17 · Create room — `dialogs/create-room.fxml`

```text
┌──────────────────────────────────────────────┐
│  Create a room                           ✕   │
├──────────────────────────────────────────────┤
│  Room name                                   │
│  ┌────────────────────────────────────────┐  │
│  │ Study room                             │  │
│  └────────────────────────────────────────┘  │
│  ( ) Private — only invited members can see  │
│  ⓘ Each room has its own multicast address.  │
│                                              │
│                        [ Cancel ] [ Create ] │
└──────────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 1 | `roomNameField` | TextField 40 | `Study room` | ≥1 ký tự, ≤ 40 |
| 2 | `privateCheck` | CheckBox | `Private — only invited members can see` | P12 |
| 3 | `createBtn` | Button primary | `Create` | thêm `RoomRow` vào sidebar + toast |

## S18 · User card popover — `popover/user-card`

```text
        ┌─────────────────────────────┐
        │        ┌──────┐             │
        │        │  ⬤   │             │
        │        └──────┘             │
        │        alice                │
        │        @alice · ● Active now│
        │  ─────────────────────────  │
        │  [ Message ]  [ Add friend ]│
        └─────────────────────────────┘
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 1 | `avatar` | AvatarView 72 | — | — |
| 2 | `name` / `handle` | Label 17/600, 13 | `alice` / `@alice · ● Active now` | — |
| 3 | `messageBtn` | Button primary 32 | `Message` | → S2 |
| 4 | `friendBtn` | Button soft 32 | `Add friend` / `Friends` | đổi trạng thái |

## S19 · Preferences — `app/me/preferences`

```text
┌────────┬────────────────────────────┬─────────────────────────────────────┐
│ rail   │ SIDEBAR · Profile          │ Preferences                         │
│        │  …                         │ ┌─────────────────────────────────┐ │
│        │                            │ │ Notifications                   │ │
│        │                            │ │ Desktop toast            [on]   │ │
│        │                            │ │ Message sound            [off]  │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ Appearance                      │ │
│        │                            │ │ Theme            Light (fixed)  │ │
│        │                            │ │ Compact list rows        [off]  │ │
│        │                            │ ├─────────────────────────────────┤ │
│        │                            │ │ Connection                      │ │
│        │                            │ │ Server IP   10.0.0.5            │ │
│        │                            │ │ Port        8888                │ │
│        │                            │ └─────────────────────────────────┘ │
└────────┴────────────────────────────┴─────────────────────────────────────┘
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 1 | `toastSwitch` | Switch | `Desktop toast` | ghi `Preferences`, hiệu lực ngay |
| 2 | `soundSwitch` | Switch | `Message sound` | P12 |
| 3 | `compactSwitch` | Switch | `Compact list rows` | row 56 thay 68 |
| 4 | `serverInfo` | 2 Label read-only | `Server IP` / `Port` | lấy từ `Preferences` lúc login |
| 5 | `signOutBtn` | Button outline đỏ | `Sign out` | confirm → A1 (P11) |

---

# F. Overlays

## O1 · Emoji picker — 360 × 420

```text
┌────────────────────────────────────────┐
│ ⌕ Search emoji                         │
├────────────────────────────────────────┤
│ 😀 😃 😄 😁 😆 😅 😂 🤣 😊 😇 🙂 😉 😍 │
│ 😘 😗 😙 😚 🥲 😋 😛 😜 🤪 😝 🤑 🤗 🤭 │
│ 🫢 🤫 🤔 🫡 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 │
│ …                                      │
├────────────────────────────────────────┤
│ [😀][🧑][🐻][🍔][⚽][✈][💡][❤]        │  8 category tabs
└────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `emojiSearch` | SearchField 36 | `Search emoji` | không kết quả → `No emoji` | lọc client-side |
| 2 | `emojiGrid` | TilePane 8 cột × 36 | 240 emoji | hover nền surface-2 | click → chèn vào composer + đóng |
| 3 | `categoryTabs` | HBox 8 icon | — | active xanh | nhảy nhóm |

## O2 · Sticker picker — 360 × 300

```text
┌────────────────────────────────────────┐
│ LANCord                        ✕       │
├────────────────────────────────────────┤
│ ┌──────┐ ┌──────┐ ┌──────┐             │
│ │ 👋   │ │ 🎉   │ │ 😴   │             │
│ └──────┘ └──────┘ └──────┘             │
│ ┌──────┐ ┌──────┐ ┌──────┐             │
│ │ 👍   │ │ 🤔   │ │ 🥳   │             │
│ └──────┘ └──────┘ └──────┘             │
│ ┌──────┐ ┌──────┐ ┌──────┐             │
│ │ ❤️   │ │ 🔥   │ │ ☕   │             │
│ └──────┘ └──────┘ └──────┘             │
└────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 1 | `stickerGrid` | TilePane 3 cột × 96 | 12 sticker | click → gửi sticker (bubble không nền, 96×96) |
| 2 | `stickerTab` | Label 11/600 | `LANCord` | P12 nhiều bộ |

## O3 · Voice recording bar — thay composer (cao 56)

```text
┌───────────────────────────────────────────────────────────────┐
│ ● 00:12   ▁▂▃▅▆▇▆▅▃▂▁▂▃▄▆▇▆▄▃▂▁  ▁▂▃▅▆▇▆▅▃▂▁▂▃▄▆   [🗑] [➤]  │
└───────────────────────────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `recordingDot` | Circle 8 đỏ nhấp nháy | — | nhấp nháy 1 s | — |
| 2 | `timerLabel` | Label 14 mono | `00:12` | đỏ khi > 50 s | dừng ở 60 s |
| 3 | `waveform` | Canvas 320×28 | 40 thanh | giả lập biên độ | P11: biên độ thật |
| 4 | `trashBtn` | IconButton 32 | `Discard` | — | confirm nếu > 5 s → huỷ |
| 5 | `sendVoiceBtn` | Button tròn 36 xanh | icon send | disabled nếu < 1 s | gửi → bubble audio |

## O4 · Attachment tray — popup trên composer

```text
        ┌───────────────────────────────┐
        │ ┌────────┐┌────────┐┌────────┐│
        │ │   📄   ││   🖼   ││   📷   ││
        │ │  File  ││ Image  ││ Camera ││
        │ └────────┘└────────┘└────────┘│
        └───────────────────────────────┘
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 1 | `fileTile` | Button 96×72 | `File` | `FileChooser` → gửi file (P11) |
| 2 | `imageTile` | Button 96×72 | `Image` | `FileChooser` PNG/JPG → gửi ảnh |
| 3 | `cameraTile` | Button 96×72 | `Camera` | P8 chụp webcam |

## O5 · Incoming call — overlay giữa màn hình

```text
┌─────────────────────────────── scrim 45% ───────────────────────────────┐
│                                                                          │
│                    ┌──────────────────────────────┐                      │
│                    │        ┌──────┐              │                      │
│                    │        │  ⬤   │              │                      │
│                    │        └──────┘              │                      │
│                    │        alice                 │                      │
│                    │   Incoming video call         │                      │
│                    │   Ringing…                    │                      │
│                    │   [ Decline ]   [ Accept ]    │                      │
│                    └──────────────────────────────┘                      │
│                                                                          │
└──────────────────────────────────────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | Behavior |
|---|---|---|---|---|
| 1 | `callerAvatar` | AvatarView 96 | — | pulse 1.2 s |
| 2 | `callerName` | Label 20/700 | `alice` | — |
| 3 | `callTypeLabel` | Label 14 | `Incoming video call` | `Incoming voice call` |
| 4 | `acceptBtn` | Button success 40 | `Accept` | → O6 |
| 5 | `declineBtn` | Button danger 40 | `Decline` | toast `Call declined` |

## O6 · Call window — overlay lớn

```text
┌──────────────────────────────────────────────────────────────────────────┐
│  alice · 04:12                                              [—] [✖]     │
│ ┌───────────────────────────────────────┬──────────────────────────────┐ │
│ │                                       │ ┌──────────────────────────┐ │ │
│ │           ( remote video )            │ │   ( self preview 160×90 )│ │ │
│ │                                       │ └──────────────────────────┘ │ │
│ │                                       │                              │ │
│ └───────────────────────────────────────┴──────────────────────────────┘ │
│              [🎙 Mic]  [📷 Camera]  [🖥 Share]      [✖ End call]         │
└──────────────────────────────────────────────────────────────────────────┘
```

| # | fx:id | Control | Copy | States | Behavior |
|---|---|---|---|---|---|
| 1 | `callTimer` | Label 14 | `04:12` | chạy mỗi giây | — |
| 2 | `remoteView` | ImageView fit | — | chờ: "Connecting…" | nhận frame UDP |
| 3 | `selfPreview` | ImageView 160×90 | — | ẩn khi cam off | — |
| 4 | `micToggle` / `camToggle` / `shareToggle` | ToggleButton | `Mic` / `Camera` / `Share` | off = đỏ | P1–P7 toast |
| 5 | `endBtn` | Button danger | `End call` | — | đóng overlay + reset |

## O7 · Context menu — 200 × auto

```text
┌──────────────────────┐
│ View profile         │
│ Make admin           │
│ Transfer ownership   │
├──────────────────────┤
│ Kick                 │  ← đỏ
└──────────────────────┘
```

| # | fx:id | Control | Copy | Rule |
|---|---|---|---|---|
| 1 | `viewProfile` | MenuItem | `View profile` | mọi người |
| 2 | `makeAdmin` | MenuItem | `Make admin` | chỉ owner, target là member |
| 3 | `transfer` | MenuItem | `Transfer ownership` | chỉ owner |
| 4 | `kick` | MenuItem `-zc-danger` | `Kick` | owner/admin, target thấp hơn mình |

## O8 · Toast + badge

```text
                                                     ┌──────────────────────┐
                                                     │ ✓  Profile updated   │
                                                     └──────────────────────┘
                                                        (cách phải/đáy 24)

Badge:  ⬤②   (18 px, nền #F5325B, chữ trắng 9/700, viền trắng 2)
        ⬤99+ (pill khi > 9)
```

| # | fx:id | Control | Copy | States |
|---|---|---|---|---|
| 1 | `toastIcon` | Icon 18 | ✓ / ⓘ / ⚠ | theo `Kind` |
| 2 | `toastTitle` | Label 14/600 | `Profile updated` | — |
| 3 | `toastAction` | Hyperlink (optional) | `View` | chỉ toast tin nhắn |
| 4 | `badgeCount` | Badge | `2` / `99+` | ẩn khi 0 |

---

## G. Ghi chú dùng chung

- **Đường kẻ:** rail `border-right 1`; sidebar `border-right 1`; header/ composer `border-bottom/top 1`; row `border-bottom 1` inset trái 72.
- **Chat backdrop** `#E8ECF1` chỉ ở thread; header/sidebar/composer trắng.
- **Không** dùng ảnh nền, pattern, gradient lớn ngoài cover group và panel auth.
- **Đa ngôn ngữ:** tất cả copy là tiếng Anh đúng như bảng; tên người dùng/tin nhắn có thể là tiếng Việt.
- **Không** hiển thị số liệu giả gây hiểu nhầm: chip `MOCK` ở title + footer `LANCord 1.0 · LAN only` ở auth.
