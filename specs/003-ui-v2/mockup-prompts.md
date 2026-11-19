# Mockup prompts — sinh ảnh UI cho LANCord v2

> **TRẠNG THÁI: OPTIONAL — KHÔNG dùng làm cổng duyệt (Rev 2).**
> Quyết định sau review: bỏ bước sinh/QA 32 ảnh AI. Chuẩn để code là `design-system.md` + `wireframes.md` + token px.
> Giữ file này chỉ để tham khảo nếu sau này cần ảnh cho slide báo cáo. Không chặn P1.

> Dùng cho công cụ sinh ảnh (Antigravity / Midjourney / DALL·E / Figma AI…). Mục tiêu: ảnh **khớp** `wireframes.md` + `design-system.md` đến mức dùng làm chuẩn khi code FXML.
> Cách dùng: dán **System style** (A) + **Prompt** của từng màn. Sinh 1280×800 (auth/overlay: 1280×800 khung nền, thành phần đúng tỉ lệ). Lưu ảnh theo tên ở §D để đối chiếu.

---

## A. System style — dán vào **mọi** prompt

```text
Desktop chat application UI mockup, flat modern design system, 1280x800, pixel-perfect,
straight-on screenshot, no device frame, no perspective, no 3D.

Color tokens:
- primary / active / CTA: Zalo blue #0068FF (hover #0052CC, deep #0047B3)
- canvas: pure white #FFFFFF
- chat thread backdrop: cool blue-grey #E8ECF1
- surface for inputs/hover: #F4F5F7 / #EBEDF0
- outgoing bubble: #DBEBFF with text #14223A
- incoming bubble: #FFFFFF with text #1A1A1A
- text primary #1A1A1A, secondary #6B7280, tertiary #9AA0AA
- hairline divider #E4E6EB (1px)
- notification red #F5325B, success green #18A957, warning amber #FF9500

Typography: Be Vietnam Pro (or a very close geometric humanist sans with full Vietnamese
diacritics). Sizes: display 28 bold, h1 24 bold, h2 20 bold, titles 17 semibold,
body 15 regular, meta 13 regular, caption 11 semibold.

Shapes: hairline dividers, mostly flat. Only incoming bubbles get a very soft shadow
(0 1px 2px rgba(0,0,0,0.06)). Corner radii: 8 for buttons/inputs, 12 for cards/dialogs,
16 for bubbles (one 5px tail corner), 19 for capsule fields, full circle for avatars.

Chat bubbles are asymmetric: incoming white with a 5px tail at bottom-LEFT, outgoing
#DBEBFF with a 5px tail at bottom-RIGHT, max width 78% of the thread, padding 9x13.

Icons: thin 1.5px stroke outline icons, single color, 20px in headers and 18px in rows.
No gradients except the auth brand panel and group cover. No emoji PNGs, no fake photos.

Quality bar: like a polished production messenger app screenshot (Zalo/Telegram desktop
level of craft), dense but readable, consistent 4px spacing grid, sharp text, no lorem ipsum
where the spec gives exact copy.
```

## B. Negative prompt — dán kèm

```text
No dark mode, no purple/indigo brand color, no neon, no glassmorphism, no heavy drop
shadows, no rounded-everything (avoid 24px+ radius on cards), no skeuomorphism, no 3D
mockup, no phone frame, no laptop frame, no hands, no people photos, no browser chrome,
no watermark, no misspelled English, no clipped Vietnamese diacritics, no overlapping
elements, no stretched icons, no lorem ipsum, no duplicated sidebar, no mac/windows title bar
difference (keep a neutral thin window bar).
```

## C. Quy tắc nhất quán

| Quy tắc | Kiểm tra trên ảnh |
|---|---|
| Rail 72 · Sidebar 280 · Content phần còn lại | đo tỉ lệ: rail : sidebar : content ≈ 1 : 4 : 13 |
| Chỉ **một** màu thương hiệu | không có xanh lá/tím làm CTA |
| Thread nền `#E8ECF1`, header/sidebar/composer trắng | 4 vùng rõ ràng |
| Row hội thoại 68, avatar 44 | 3–4 row nhìn thấy trong sidebar |
| Bubble ra nằm phải, vào nằm trái | tail đúng góc |
| Copy đúng từng chữ | đối chiếu bảng `fx:id` trong `wireframes.md` |
| Không có ảnh người thật | avatar = initials trên gradient |
| Ảnh phải "phẳng", không nghiêng | reject nếu là mockup 3D |

---

## D. Danh sách ảnh cần sinh

Tên file gợi ý: `build/mockups/<ID>-<slug>.png`

### D1. Auth

**A1 · sign-in**
```text
Two-column sign-in screen. Left: a 460px brand panel with a diagonal gradient from
#0068FF to #0047B3, containing a circular "LC" logo, the wordmark "LANCord" in white
28px bold, three lines of body copy "Chat, call and share your screen on the same LAN.",
and three checklist items with white check icons: "No internet required", "Files stay on
your network", "Screen share in one click". Right: a #E8ECF1 canvas with a centered white
card 380px wide, radius 12, padding 24, containing: "Sign in" (24 bold), "Welcome back to
LANCord" (13 secondary), a label "Username" with a 40px #F4F5F7 rounded input showing
"khang", a label row "Password" with a right-aligned blue link "Forgot?", a password input
with 8 dots and an eye icon, a checkbox "Keep me signed in", a full-width 48px #0068FF
button "Sign in" in white semibold, a hairline divider with the word "or", a soft button
"Create an account" (#DBEBFF background, #0068FF text), and a collapsed row "Server
settings" with a chevron. Bottom centered caption "LANCord 1.0 · LAN only".
```

**A2 · sign-up**
```text
Same two-column auth layout and left brand panel, left tagline "Create your account and
start chatting." Right card titled "Create your account" with subtitle "Join the LAN
workspace", fields: Username, Display name (optional), Password, Confirm password (all
40px #F4F5F7 inputs, 8px radius), a checkbox "I agree to the LAN rules", full-width
#0068FF button "Create account", and a footer line "Already have one? Sign in" with the
link in #0068FF. Show one field in error state: Confirm password has a #F5325B border and
helper text "Passwords do not match" in 12px red.
```

**A3 · forgot-password**
```text
Auth layout, right card: a small "Back" row with a left chevron, title "Reset your
password", two-line description "We'll send a 6-digit code to the email linked to your
account.", a Username input, a full-width #0068FF button "Send code". Below the button a
muted info note with a small ⓘ icon: "No verified email? Ask your group owner." Keep the
left brand panel identical to the sign-in screen.
```

**A4 · verify-code**
```text
Auth layout, right card: "Back" row, title "Enter your code", subtitle "Sent to
k•••@gmail.com", six separate 48x56 rounded-square inputs (12px radius, #F4F5F7 fill,
1.5px #0068FF border on the focused one) containing digits "3 1 0 8 _ _", a 11px gray
countdown "Code expires in 09:41", a full-width #0068FF button "Verify", and a centered
blue link "Resend code (60s)" in disabled gray. Calm, no error state.
```

**A5 · new-password**
```text
Auth layout, right card: title "Set a new password", subtitle "Your code is verified.",
a New password input, a 3-segment strength meter under it (2 segments filled: amber and
green), a Confirm password input with a green check, a full-width #0068FF button
"Save password". Show a success banner at the bottom of the card: pale green background
#E9F9F0, green check icon, text "Password changed → Sign in".
```

### D2. Shell & chat

**S1 · app-shell-welcome**
```text
Full application shell, 1280x800. Far left: a 72px white icon rail with a 44px circular
"LC" gradient logo at top, four 44px rounded-square nav buttons (chat bubble, two people,
grid, plus) where the first is active with a #DBEBFF background and #0068FF icon, and at
the bottom a 36px avatar with a green online dot plus a small gear. Rail has a 1px
#E4E6EB right border.
Next: a 280px white sidebar with a 56px header "Chats" (17 semibold) plus search and plus
icon buttons, a 38px capsule search field (#F4F5F7, radius 19, placeholder "Search"), a
segmented filter row "All | Unread | Groups", and four 68px conversation rows: avatar 44
with online dot, name 15 semibold, one-line preview 13 #6B7280, right column with time
11 and a red #F5325B badge "2" on the first row. Footer strip with a 32px avatar, name
"khang", "● Online" in 11 green and a gear icon.
Right: white canvas centered content, small "LC" logo, "Welcome back, Khang" 28 bold,
subtitle "Pick up where you left off." in #6B7280, two side-by-side 160x80 soft cards
"New group" and "Add friend" (#DBEBFF fill, blue text), and below a section label "RECENT"
with a white card listing two rows (avatar, name, preview, time) separated by hairlines.
```

**S2 · dm-conversation**
```text
Same shell. Sidebar shows conversation rows with the second row selected: #DBEBFF
background with a 3px #0068FF left bar. Content header 56px white: 38px avatar of a person
with a green dot, name "bob" 17 semibold, beneath it "● Active now" in 11 green, then on
the right four 36px icon buttons (phone, video, search, more) in #6B7280.
Thread area on #E8ECF1 backdrop with a centered pill separator "Today" (white 70% pill,
11 gray). Below it three message rows: incoming white bubble "Hey, are you free at 3?"
with tail bottom-left; outgoing #DBEBFF bubble right-aligned "Yeah. Sending the file now."
with tail bottom-right; an outgoing file card (#FFFFFF, 8px radius, 1px #E4E6EB border)
with a PDF icon, "report_v2.pdf" 14 semibold, "2.4 MB" 12 gray, and a blue "Download"
button; right-aligned tiny caption "Seen 10:04".
Bottom composer 64px white with 1px top divider: an emoji icon, a paperclip icon, a 38px
capsule #F4F5F7 input with placeholder "Message…", and a 36px circular #0068FF send button
with a white paper plane.
```

**S3 · group-text-channel**
```text
Same shell, but the sidebar is a group sidebar: 56px header "VKU Network" with a chevron
and a plus button; a section label "TEXT CHANNELS" in 11 letterspaced #9AA0AA; three 36px
rows "# general" (active, #DBEBFF background, blue text), "# announcements", "# homework";
a second section label "VOICE ROOMS"; two 36px rows with a speaker icon: "Room A" with a
small "2 ●" count in blue, and "Study room" with "Empty" in gray; a ghost row "+ Create
room"; a footer row "MEMBERS · 9" then two member rows with avatars and a crown icon on the
owner.
Content header: "# general" 17 semibold plus a muted topic line "Ask anything about the
course" beneath, right side "12 members" 13 gray and three icon buttons.
Thread on #E8ECF1 with a "Today" pill, an incoming bubble with a 28px avatar and sender
name "alice" in 14 semibold above the white bubble, and an outgoing #DBEBFF bubble with
three lines of text. Composer placeholder "Message #general…".
```

**S4 · room-voice-screen**
```text
Same group sidebar with "Room A" row highlighted. Content header: a speaker icon, "Room A"
17 semibold, "2 in room" 13 gray, and a small outline danger button "Leave" on the right.
Body split horizontally: left 2/3 is a dark-neutral stage (#1F2329) with two 16:9 rounded
video tiles arranged in a 2-column grid; the first tile shows a screen-share frame with a
red "LIVE" pill in the corner and a thin #F5325B border, the second tile shows a person
placeholder (initials avatar) with "Camera off" caption. Under the tiles a centered control
cluster: three 36px toggle buttons (mic on green, camera off red, screen share off) and a
36px red circular end button.
Right 1/3: a white chat panel with the channel name, two short system rows ("alice joined
the room"), one message row, and a compact composer at the bottom.
```

### D3. Friends & search

**S5 · friends-list**
```text
Shell with Friends nav active (two-people icon in the rail). Sidebar titled "Friends" with
the same search field and segmented "All | Online | Pending ②" row, then four friend rows
64px (avatar with green dot, name, "@username" 12 gray). Content: page title "Friends" 24
bold, a segmented tab row "All | Online | Pending ②" (active All underlined blue), and a
list of three 64px rows each with avatar, name 15 semibold, presence line "● Active now"
in green 12, a soft blue "Message" button and a ⋯ icon. One row shows "Last seen 2h ago"
in gray instead of the green dot. Hairline dividers between rows.
```

**S6 · add-friend**
```text
Friends nav active. Content: title "Add friend" 24 bold, subtitle "Find people on LANCord
by username." in gray, a row with a 38px capsule search input (placeholder "Search
username…") and a blue "Search" button. Below, a "RESULTS" section label and a card with
three 64px rows: avatar, name 15 semibold, "@alice" 12 gray, and on the right a button in
one of three states — "Add friend" (#DBEBFF), "Requested" (outline, gray text),
"Friends" (outline, disabled). Footer hint in 13 gray: "You can also invite from a group's
member list."
```

**S7 · search-results**
```text
Shell, content is a search screen: a large 40px search field at the top with the query
"network" and an "Esc" keycap hint on the right. Two sections: "PEOPLE" with two 56px rows
(avatar, "alice", "@alice", small "Message" soft button) and "GROUPS" with two 72px rows
(group avatar, group name 15 semibold, "Approval · 12 members · 3 rooms" in 12 gray, and a
right-side button that reads "Request" for the approval group and "Join" for the open
group). Keep 16px spacing between sections, hairline dividers between rows.
```

### D4. Groups

**S8 · discover-groups**
```text
Groups nav active (grid icon). Sidebar "Groups": a section "MY GROUPS" with three 44px
rows (small group avatar, name, member count at right) and a full-width soft button
"+ Discover". Content: title "Discover groups" 24 bold, a search field "Search groups…",
a chip filter row "All | Open | Need approval" (All active blue), then a 2-column grid of
four 296x176 white cards, each with an 48px group avatar, name 17 semibold, a policy chip
("Approval" amber-tinted / "Open" green-tinted), a meta line "12 members · 3 rooms", and a
bottom-right button: "Request" (soft blue) on approval groups, "Join" (solid #0068FF) on
open groups. 16px gap, 12px radius, 1px #E4E6EB border.
```

**S9 · create-group-wizard**
```text
Centered modal 640x560 over a 45% black scrim, white, 12px radius. Header "Create a group"
17 semibold with an ✕ on the right, and a 3-step stepper: step 1 filled blue with check,
step 2 and 3 outlined gray with connecting lines. Body shows step 1: a 72px rounded-square
avatar placeholder with "LC" initials and a small upload badge, a "Group name" label and
input containing "VKU Network", a "Description (optional)" label and 3-line textarea with
"For the network programming course", and a right-aligned "0 / 200" counter. Footer with
an outline "Cancel" and a solid blue "Continue" button.
```

**S10 · group-profile**
```text
Centered content card 760 wide on white. Top: a 160px cover with a blue gradient
(#0068FF → #0047B3), then a 72px group avatar overlapping the cover edge, group name
"VKU Network" 20 bold, one-line description in gray, a row with an amber "Approval" chip
and "12 members" in gray, and a solid blue 40px "Request to join" button.
Below: a segmented tab row "About | Members", then an "About" block with the description,
and four labeled facts separated by hairlines: Owner (avatar + "khang"), Created
"Nov 12, 2026", Channels "# general, # homework", Rooms "🔊 Room A, 🔊 Study".
```

**S11 · join-requests**
```text
Group sidebar with group header and channel rows, content titled "Join requests" with a
small "3 pending" counter in gray at the right of the title. A white card with two 72px
request rows: 44px avatar, name "dave" 15 semibold, "@dave" 12 gray beneath, a meta line
"Requested 2h ago" in 11 gray, and on the right two buttons: solid blue "Approve" and
outline "Decline". 1px hairline between rows. No pagination.
```

**S12 · group-settings**
```text
Group sidebar. Content: title "Group settings" 24 bold, split into a 200px left sub-nav
list ("Overview" active with blue left bar, "Members", "Join policy", "Rooms", "Danger
zone") and a right form area with grouped setting rows separated by hairlines: "Group
name" input "VKU Network", "Description" textarea, an "Avatar" row with a 48px avatar and
a "Change" soft button, a "Join policy" group with three radio cards (Open / Need approval
selected / Invite only, each with a one-line explanation), a "List in Discover" row with a
blue switch on, and a sticky footer bar with a right-aligned solid blue "Save changes"
button.
```

**S13 · members-roles**
```text
Group sidebar. Content: title "Members · 9" 24 bold, a 32px search field and a "Role ▾"
menu button on the right. A white list of four 56px member rows: 36px avatar, name 15
semibold, "@username" 12 gray, a role chip ("Owner" in solid blue text on pale blue,
"Admin" in lighter blue), a green "● Active" on one row, and a ⋯ icon at the far right.
Below the third row, show an open 200px context menu with hairline separators containing
"View profile", "Make admin", "Transfer ownership", and a red "Kick" item.
```

### D5. Account

**S14 · profile**
```text
Profile nav active (avatar icon at bottom of rail). Sidebar titled "You" with four menu
rows: "Profile" active, "Security", "Preferences", and at the bottom the user strip.
Content: title "Profile" 24 bold, a centered 96px avatar with initials "K" on a blue
gradient and a soft "Change photo" button beneath, then a form: "Display name" label +
input "Khang", "Username" label + read-only input "khang" with a small lock icon,
"Email" label + value "khang@gmail.com" with a green "Verified ✓" chip and a soft
"Change email" button, and a right-aligned solid blue "Save changes" button.
```

**S15 · security**
```text
Profile sidebar. Content: title "Security" 24 bold with three grouped sections separated
by hairlines inside one white card: "EMAIL" (value "khang@gmail.com", green "Verified ✓"
chip, soft "Change email" button), "PASSWORD" (muted line "Last changed Nov 12, 2026" and
an outline "Change password" button), "RECOVERY" (text "Forgot your password?" and an
outline button "Send reset code to email"). Small 11px section labels in letterspaced gray.
```

**S16 · notifications**
```text
Chats nav active. Content: title row "Notifications" 24 bold with a right-aligned soft
button "Mark all read". A white list of three 64px rows, each with an icon tile (chat
bubble / two people / check) and two lines: primary text "bob sent you 2 messages" 15
semibold, secondary "2 minutes ago" 12 gray; the first two rows have a small blue unread
dot at the far left, the third is read (grayed). Hairline dividers.
```

**S17 · create-room-dialog**
```text
Small centered modal 480x300 over scrim, white, 12px radius. Title "Create a room",
✕ at right. A "Room name" label with a 40px input containing "Study room", a checkbox
"Private — only invited members can see", a muted info line with ⓘ "Each room has its own
multicast address.", and a footer with outline "Cancel" and solid blue "Create".
```

**S18 · user-card-popover**
```text
A floating 260x220 white popover with 12px radius and a soft shadow, anchored over a chat
area: centered 72px avatar with green dot, name "alice" 17 semibold, handle line "@alice ·
● Active now" 12 gray, a hairline divider, and two full-width buttons side by side:
solid blue "Message" and soft blue "Add friend". Background behind it is a blurred
conversation thread, not a different page.
```

**S19 · preferences**
```text
Profile sidebar. Content: title "Preferences" 24 bold, one white card with three grouped
sections separated by hairlines: "Notifications" (rows "Desktop toast" with a blue switch
on, "Message sound" with a switch off, each row has a right-aligned control and a 56px
height), "Appearance" (rows "Theme" with read-only value "Light (fixed)" and "Compact list
rows" with a switch off), "Connection" (rows "Server IP" value "10.0.0.5" and "Port" value
"8888" in 13 monospace gray). Section labels 11px uppercase gray.
```

### D6. Overlays

**O1 · emoji-picker**
```text
A floating 360x420 white popover, 12px radius, soft shadow, attached above the composer:
a 36px capsule search field with placeholder "Search emoji", a grid of 8 columns of 36px
emoji glyphs on white with a hovered cell showing a #EBEDF0 rounded background, and at the
bottom a row of 8 small category icons where the first is tinted #0068FF.
```

**O2 · sticker-picker**
```text
A floating 360x300 white popover above the composer with a small header row "LANCord" and
an ✕: a 3-column grid of 96x96 rounded-square sticker tiles, each showing a simple flat
emoji-style illustration (wave, party, sleepy, thumbs up, thinking, celebrate, heart, fire,
coffee) on a very light #F4F5F7 background. No text inside tiles.
```

**O3 · voice-recording-bar**
```text
Close-up of a chat composer in recording state: a 56px white bar replacing the input,
with a pulsing red dot, a monospace timer "00:12" in dark, a 320x28 waveform of ~40 thin
#0068FF vertical bars of varying height, and on the right a gray trash icon button and a
36px circular #0068FF send button. Behind it the chat thread is visible but slightly
dimmed.
```

**O4 · attachment-tray**
```text
A small floating tray 320x96 above the composer, white, 12px radius, soft shadow,
containing three 96x72 tiles with light #F4F5F7 backgrounds and outline icons: document +
label "File", image + label "Image", camera + label "Camera". Labels 11px gray centered.
```

**O5 · incoming-call**
```text
Full-screen 45% black scrim over the chat app. Centered white card 320x360, 16px radius:
a 96px avatar with a soft blue glow ring, name "alice" 20 bold, "Incoming video call" 14
gray, a subtle "Ringing…" line, and two 44px buttons at the bottom: green #18A957
"Decline"→ no, use red #F5325B "Decline" outlined on the left and solid green "Accept" on
the right. Calm, no other elements.
```

**O6 · call-window**
```text
Large centered call panel 900x560 over a dimmed chat background: a thin header with
"alice · 04:12" on the left and minimize/close icons on the right; a dark stage
(#1F2329) showing a remote video placeholder tile filling most of the area and a small
160x90 self-preview rounded tile in the top-right corner; a bottom control bar on white
with three 36px toggle buttons (mic on green, camera on green, share off) and a red solid
"End call" button with a phone-down icon.
```

**O7 · context-menu**
```text
A 200px wide white context menu, 8px radius, soft shadow, 4 items separated by a hairline:
"View profile", "Make admin", "Transfer ownership", then a divider and a red "Kick" item.
Shown anchored to the ⋯ icon of a member row in a members list.
```

**O8 · toast-and-badge**
```text
A 360x56 dark toast (#1F2329, 12px radius) in the bottom-right corner of the app with a
green check icon and white text "Profile updated", plus a close ✕. Separately show badge
specimens on a light strip: a circular 18px #F5325B badge with white "2", a pill badge with
"99+", and a badge on a rail icon with a 2px white ring.
```

---

## E. QA ảnh sinh ra (reject nếu)

| # | Lỗi | Cách phát hiện |
|---|---|---|
| 1 | Dùng tím/indigo làm màu chính | mắt thường: CTA không phải `#0068FF` |
| 2 | Thread nền trắng, không phải `#E8ECF1` | thiếu tương phản bubble-in |
| 3 | Bubble đối xứng (bo tròn đều 4 góc) | mất tail 5px |
| 4 | Sidebar quá rộng/hẹp so với 280 | rail:sidebar:content lệch |
| 5 | Có ảnh người thật/thumbnail photo | avatar phải là initials |
| 6 | Chữ bị cắt dấu tiếng Việt | zoom vào "Nguyễn Văn Ậ" |
| 7 | Sai copy (thay bằng lorem ipsum) | đối chiếu §D |
| 8 | Ảnh mockup 3D/nghiêng/điện thoại | phải là screenshot phẳng 1280×800 |
| 9 | Quá nhiều shadow/glassmorphism | phẳng + hairline |
| 10 | Icon trộn nhiều kích thước/kiểu | outline 1.5px, 18–20px |

## F. Cách nạp ảnh đã duyệt vào repo

1. Lưu ảnh vào `docs/ui-v2/mockups/<ID>-<slug>.png` (commit kèm).
2. Ghi 1 dòng vào `specs/003-ui-v2/mockup-log.md`: ID · file · ngày · ghi chú khác biệt so với wireframe.
3. Khi code P1–P7: đặt ảnh cạnh màn hình tương ứng, so từng vùng; khác biệt phải **ghi lại** (không tự ý đổi spec).
