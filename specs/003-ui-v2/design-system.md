# Design system — LANCord v2 (Zalo light)

> Nguồn tham chiếu: Zalo iOS design spec (một anchor xanh `#0068FF`, canvas trắng, chat backdrop `#E8ECF1`, bubble bất đối xứng) + ràng buộc JavaFX.
> Mọi giá trị ở đây là **hợp đồng**: `mockup-prompts.md` và `theme/*.css` phải khớp file này. Đổi token = đổi cả 3 nơi.

## 1. Nguyên tắc

1. **Một anchor xanh.** `#0068FF` chỉ dùng cho: header/nav active, CTA chính, send button, link, trạng thái chọn. Không thêm màu thương hiệu thứ hai.
2. **Nền trắng, thread xám-xanh.** Canvas `#FFFFFF`; riêng vùng thread chat dùng `#E8ECF1` để bubble trắng nổi lên.
3. **Bubble bất đối xứng.** Vào: trắng, tail góc **dưới-trái** 5 px; ra: `#DBEBFF`, tail góc **dưới-phải** 5 px; 3 góc còn lại 16 px.
4. **Phẳng + hairline.** Chỉ bubble-in có shadow `0 1px 2px rgba(0,0,0,.06)`. Còn lại dùng divider 1 px.
5. **Tiếng Việt không bị cắt dấu.** Line-height ≥ 1.35 cho mọi text; không fix chiều cao row làm tràn dấu.
6. **Không có CSS `var()`.** JavaFX dùng *looked-up color* khai báo trong `.root`.

## 2. Color tokens

Khai báo trong `theme/tokens.css`:

```css
.root {
    -zc-blue:        #0068FF;
    -zc-blue-hover:  #0052CC;
    -zc-blue-deep:   #0047B3;
    -zc-blue-soft:   #DBEBFF;
    -zc-blue-ink:    #14223A;

    -zc-canvas:      #FFFFFF;
    -zc-backdrop:    #E8ECF1;
    -zc-surface-1:   #F4F5F7;
    -zc-surface-2:   #EBEDF0;
    -zc-divider:     #E4E6EB;

    -zc-ink:         #1A1A1A;
    -zc-ink-2:       #6B7280;
    -zc-ink-3:       #9AA0AA;
    -zc-ink-on-blue: #FFFFFF;

    -zc-danger:      #F5325B;
    -zc-danger-soft: #FDE8ED;
    -zc-success:     #18A957;
    -zc-warning:     #FF9500;

    -zc-scrim:       rgba(0, 0, 0, 0.45);
}
```

| Token | Giá trị | Dùng ở đâu | Không dùng ở đâu |
|---|---|---|---|
| `-zc-blue` | `#0068FF` | rail active, CTA, send, link, focus ring, header auth | nền bubble của mình (dùng soft) |
| `-zc-blue-hover` | `#0052CC` | hover/pressed của CTA | text |
| `-zc-blue-deep` | `#0047B3` | gradient avatar, gradient panel auth | nền lớn |
| `-zc-blue-soft` | `#DBEBFF` | bubble ra, secondary button, chip chọn | text dài |
| `-zc-blue-ink` | `#14223A` | text trong bubble ra | nền |
| `-zc-canvas` | `#FFFFFF` | rail, sidebar, header, composer, card, dialog | thread |
| `-zc-backdrop` | `#E8ECF1` | nền thread chat, nền auth panel phải | row list |
| `-zc-surface-1` | `#F4F5F7` | search field, composer field, setting group | text |
| `-zc-surface-2` | `#EBEDF0` | hover row, segmented track, skeleton | nền chính |
| `-zc-divider` | `#E4E6EB` | hairline 1 px (border-right rail, border-bottom row) | shadow |
| `-zc-ink` | `#1A1A1A` | tên, tiêu đề, text bubble-in | meta |
| `-zc-ink-2` | `#6B7280` | preview, presence text, mô tả | tiêu đề |
| `-zc-ink-3` | `#9AA0AA` | timestamp, placeholder, disabled | body |
| `-zc-danger` | `#F5325B` | badge chưa đọc, nút destructive, lỗi | nhấn mạnh thường |
| `-zc-success` | `#18A957` | online dot, chip verified, toast thành công | nền lớn |
| `-zc-warning` | `#FF9500` | pending chip, cảnh báo | CTA |

**Contrast (đã kiểm):** `-zc-ink` trên `-zc-canvas` = 16.1:1 · `-zc-ink-2` trên canvas = 4.8:1 · trắng trên `-zc-blue` = 4.6:1 · `-zc-blue-ink` trên `-zc-blue-soft` = 10.9:1 → đều đạt WCAG AA cho text thường.

## 3. Typography

**Font:** Be Vietnam Pro (OFL), nhúng tại `resources/fonts/`:

| File | Weight | Dùng |
|---|---|---|
| `BeVietnamPro-Regular.ttf` | 400 | body, bubble, preview |
| `BeVietnamPro-Medium.ttf` | 500 | tab label, chip |
| `BeVietnamPro-SemiBold.ttf` | 600 | tên, list title, cell title |
| `BeVietnamPro-Bold.ttf` | 700 | tiêu đề màn, CTA, badge |

Load một lần trong `ClientMain.start`:

```java
for (String f : new String[]{"Regular", "Medium", "SemiBold", "Bold"}) {
    Font.loadFont(ClientMain.class.getResourceAsStream("/fonts/BeVietnamPro-" + f + ".ttf"), 13);
}
```

Fallback (nếu load lỗi): `"Segoe UI", "Noto Sans", Arial, sans-serif`.

| Vai trò | Size / Weight | Line-height | Dùng |
|---|---|---|---|
| Display | 28 / 700 | 1.30 | Tiêu đề auth, welcome |
| H1 | 24 / 700 | 1.30 | Tiêu đề trang (Friends, Discover) |
| H2 | 20 / 700 | 1.35 | Section header, tên group ở profile |
| Title | 17 / 600 | 1.35 | Tên hội thoại ở header, tên bạn bè |
| Body | 15 / 400 | 1.45 | Bubble, nội dung |
| Body-strong | 15 / 600 | 1.45 | Tên người gửi trong nhóm |
| Cell | 14 / 600 | 1.35 | Row setting, nút |
| Meta | 13 / 400 | 1.40 | Preview tin nhắn, mô tả |
| Caption | 11 / 600 | 1.30 | Timestamp, badge, chip |
| Micro | 10 / 600 | 1.30 | Nhãn rail, step indicator |

Quy ước CSS: class `.t-display`, `.t-h1`, `.t-h2`, `.t-title`, `.t-body`, `.t-body-strong`, `.t-cell`, `.t-meta`, `.t-caption`, `.t-micro`.

## 4. Spacing

Bội số **4**: `4 · 8 · 12 · 16 · 20 · 24 · 32 · 40 · 48`.
- Inset dọc của row: 12 (row 68 px = 44 avatar + 12×2).
- Inset ngang sidebar/header: 16.
- Khoảng cách bubble cùng người: 2; khác người: 12; trước day pill: 20.
- Padding trong bubble: 9 dọc / 13 ngang.
- Gap grid card: 16.

## 5. Radius

| Giá trị | Dùng |
|---|---|
| 5 | tail góc bubble, ảnh trong bubble |
| 8 | button, input vuông, card nhỏ |
| 12 | card lớn, modal, tile rail |
| 16 | bubble (3 góc) |
| 19 | search field, composer field (capsule) |
| 999 | pill, badge, day separator |
| 50 % | avatar, online dot, send button |

## 6. Elevation

| Level | Giá trị | Dùng |
|---|---|---|
| 0 | none | row, card, bubble ra, rail, sidebar |
| 0.5 | `border 1px -zc-divider` | divider row, top composer, top tab bar |
| 1 | `dropshadow(gaussian, rgba(0,0,0,0.06), 3, 0, 0, 1)` | bubble vào |
| 2 | `dropshadow(gaussian, rgba(0,0,0,0.10), 16, 0, 0, 4)` | FAB, attachment tray, emoji picker |
| 3 | `dropshadow(gaussian, rgba(0,0,0,0.12), 24, 0, 0, -4)` | bottom sheet, sticker picker |
| Modal | scrim `rgba(0,0,0,0.45)` + level 2 | dialog |

## 7. Motion

| Hiệu ứng | Thời lượng | Easing |
|---|---|---|
| Chuyển trang (fade) | 120 ms | ease-out |
| Bubble xuất hiện | 200 ms | scale 0.9→1.0 + fade |
| Hover row / button | 90 ms | linear |
| Mở/đóng picker, dialog | 160 ms | ease-out, translateY 8→0 |
| Toast vào/ra | 180 / 140 ms | ease-out / ease-in |
| Badge pop khi tăng | 200 ms | scale 1→1.15→1 |

Không dùng animation > 300 ms; không animate `width/height` của layout lớn.

## 8. Layout & kích thước

| Vùng | Kích thước |
|---|---|
| Cửa sổ mặc định | 1280 × 800 |
| Cửa sổ tối thiểu | 1000 × 640 |
| Rail | 72 (cố định) |
| Sidebar | 280 (co 240–320 theo cửa sổ) |
| Content header | 56 |
| Chat thread row | cao tự động (bubble) |
| Composer | 64 (voice bar 56 thay thế) |
| Auth form | rộng 380, canh giữa panel phải; panel trái 460 (ẩn khi < 1100) |
| Dialog mặc định | 480 × auto; wizard 640 × 560; emoji picker 360 × 420 |

Gap giữa rail/sidebar/content: 0 (dùng divider 1 px).

## 9. Style control

### Button
| Variant | Nền | Text | Border | Dùng |
|---|---|---|---|---|
| `.btn-primary` | `-zc-blue` | trắng | — | CTA chính (Sign in, Send, Join, Approve) |
| `.btn-soft` | `-zc-blue-soft` | `-zc-blue` | — | hành động phụ (Message, Requested) |
| `.btn-outline` | transparent | `-zc-ink` | 1 `-zc-divider` | Cancel, Back |
| `.btn-ghost` | transparent | `-zc-ink-2` | — | icon button trong header |
| `.btn-danger` | `-zc-danger` | trắng | — | Kick, Delete |
| `.icon-btn` | transparent | `-zc-ink-2` | — | 32 × 32, hover `-zc-surface-2`, radius 8 |
| `.btn-send` | `-zc-blue` | trắng | — | tròn 36, icon paper-plane |

Chiều cao: 40 (mặc định), 32 (small), 48 (auth CTA). Padding ngang 16–24. Disabled: opacity 40 %, không cursor hand.

### Input
- `TextField`/`PasswordField`: cao 40, nền `-zc-surface-1`, radius 8, padding 0 12, focus ring 1.5 `-zc-blue`.
- `.field-capsule` (search, composer): radius 19, cao 38.
- Lỗi: border `-zc-danger` + helper text 12 `-zc-danger` bên dưới.
- `TextArea` (composer nhiều dòng): cao 40–120 tự động, tối đa 5 dòng.

### List row
- Cao 68 (hội thoại), 64 (bạn bè), 56 (setting), 44 (member).
- Hover `-zc-surface-2`; selected `-zc-blue-soft` + vạch trái 3 px `-zc-blue` (chỉ ở conversation).
- Unread: tên weight 700, preview `-zc-ink`, badge đỏ.
- Divider dưới row: 1 px `-zc-divider`, inset từ mép avatar (left 72).

### Scrollbar
- Rộng 8, thumb `#C7CBD1` radius 4, không mũi tên, track trong suốt. Hover đậm `#AEB3BA`.

### Dialog / Alert
- Nền canvas, radius 12, padding 24, title 17/600, body 15/400, footer button phải (outline trái, primary phải).
- Không dùng `Alert` mặc định của JavaFX cho luồng chính (style lệch) — dùng `Dialog` component của v2; `Alert` chỉ cho lỗi khẩn cấp.

### Toast
- Rộng tối đa 360, cao 56, nền `#1F2329` (dark) hoặc trắng + border (light variant), radius 12, icon 18 + text 14, tự ẩn 3 s, xếp chồng từ dưới lên, cách đáy 24, phải 24.

### Chip / tag
- Cao 24, padding 0 10, radius 999, caption 11/600.
- `chip-neutral` (surface-2, ink-2), `chip-success` (success 12 % + success), `chip-pending` (warning 12 % + warning), `chip-owner` (blue-soft + blue).

### Avatar
- Size: 24 (inline), 28 (bubble thread), 38 (header), 44 (list row), 72 (profile), 96 (profile big).
- Initials 1–2 ký tự, trắng, weight 600, size = 40 % đường kính.
- Nền: gradient 135° giữa 2 màu chọn theo `hash(username)` trong 6 cặp (`#4D9FFF→#0047B3`, `#18A957→#0B7A3D`, `#FF9500→#C46A00`, `#F5325B→#B01439`, `#7B5CFF→#4A2EBB`, `#00B8D4→#00707F`).
- Online dot 10 (ring trắng 2) ở góc dưới-phải.

## 10. Icon

`components/Icon.java` — enum + `SVGPath` path data, `fill` theo màu truyền vào, size 16/18/20/24. **Không** thêm icon font/dependency.

Danh sách bắt buộc (30): `chat, users, groups, plus, settings, search, bell, send, mic, mic-off, paperclip, image, camera, camera-off, screen, phone, video, more, close, check, chevron-down, chevron-left, chevron-right, log-out, user-plus, shield, shield-half, crown, mail, key, trash, edit, download, play, pause, clock, alert, wifi-off`.

## 11. Accessibility & keyboard

- Focus ring: 2 px `-zc-blue` opacity 40 %, không bỏ focus (JavaFX mặc định có `-fx-focus-color`).
- Mọi icon-only button có `accessibleText` (Screen reader).
- Contrast đã kiểm ở §2; không dùng `-zc-ink-3` cho text quan trọng.
- Phím tắt: `Ctrl+K` search, `Esc` đóng overlay/dialog, `Enter` gửi, `Shift+Enter` xuống dòng, `Ctrl+,` mở Settings, `↑` sửa tin gần nhất (P12).
- Kích thước click tối thiểu 32 × 32 (desktop).

## 12. Thứ tự nạp stylesheet

```java
scene.getStylesheets().addAll(
    atlantaTheme,                                  // PrimerLight (user agent)
    css("/theme/tokens.css"),                      // token
    css("/theme/zalo-light.css"),                  // control + layout
    css("/theme/components.css")                   // component riêng
);
```

Thứ tự quan trọng: token trước, component sau. Không dùng `setStyle()` inline trong controller (trừ animation runtime).

## 13. Do / Don't

| Do | Don't |
|---|---|
| Dùng token đã khai báo | Hard-code `#0068FF` trong FXML |
| Bubble in trắng + shadow nhẹ | Bubble in xám/xanh nhạt |
| Header/rail dùng trắng, chỉ *active* mới xanh | Tô cả header xanh đặc như mobile Zalo (desktop cần diện tích) |
| Row cao theo nội dung khi có dấu tiếng Việt | Fix `prefHeight` cho row có text 2 dòng |
| Icon 20 trong header, 18 trong row | Trộn 3 kích thước icon trong cùng một row |
| Animation ≤ 200 ms cho micro-interaction | Fade cả trang 500 ms |
