# Verify — UI v2

> Điền **bằng kết quả thật**. Phase chưa chạy ghi rõ "chưa chạy".

- **Ngày:** 2026-11-18 (Rev 2 — sau review)
- **Commit:** `95c8637` · tag **`v1-working`** · working tree: chỉ docs `specs/003-ui-v2/` + 3 file sổ
- **Người chạy:** dsh (P0 — chỉ tài liệu)

## Definition of Done — áp cho **mọi** phase kể từ P1

- [ ] `.\mvnw.cmd clean package` = `BUILD SUCCESS`, 0 warning mới
- [ ] Chạy **từ JAR** (không chỉ IDE): `java -jar target\LANCord.jar "-Dlancord.ui=v2"` → font/CSS/FXML load được
- [ ] `-Dlancord.shot=all` tạo ảnh cho **mọi** route của phase, ảnh mở được
- [ ] **Route churn**: chuyển qua lại 10 lần giữa các route → không nhân đôi listener/tin nhắn, số thread không tăng, RAM ổn định
- [ ] Rời room/call 5 lần → `TargetDataLine` + `MulticastSocket` đóng, không còn thread nền
- [ ] Không `catch {}` mới, không hard-code credential, `ui.v2` không import `Message`/`MessageType`
- [ ] `contracts.md` không lệch (lệch = ADR trước, sửa file trước, code sau)
- [ ] Block `done` trong `WORKLOG.md` + 1 dòng `PROGRESS.md`

## Build

```text
$ .\mvnw.cmd -q compile
EXIT=0
```

Kết quả: **đạt** (P0 không sửa code Java). Build `clean package` gần nhất: **BUILD SUCCESS** 2026-11-18 16:39 (block `antigravity 16:39` trong `WORKLOG.md`).

## P0 — Kịch bản đã chạy

| # | Kịch bản | Kỳ vọng | Thực tế | Đạt |
|---|---|---|---|---|
| 1 | Đọc `AGENTS.md` + charter + architecture + block cuối `WORKLOG.md` | nắm quy trình, biết block cuối `done` | block cuối `antigravity 16:39 · done` | ✅ |
| 2 | `git status --short` + `git log --oneline -3` | biết 12 file dirty, HEAD `482f53d` | đúng | ✅ |
| 3 | `.\mvnw.cmd -q compile` | exit 0 | exit 0 | ✅ |
| 4 | Đếm `MessageType` | 35 | 35 | ✅ |
| 5 | Grep `CREATE_GROUP` trong `client/` | 0 match (chưa có UI tạo group) | 0 match | ✅ |
| 6 | Bộ tài liệu P0 đủ 10 file | đủ, không TODO | đủ | ✅ |
| 7 | Freeze `contracts.md` (điều kiện của review) | 13 DTO + 28 MessageType + 5 ALTER/3 bảng + công thức unread + hợp đồng multicast | đủ, khớp `BRIEF.md` §7 | ✅ |
| 8 | Tag mốc an toàn | `v1-working` trỏ `95c8637` | `git rev-list -n 1 v1-working` = `95c8637…` | ✅ |
| 9 | ADR #20–#23 ghi trước khi code | có trong decision log | dòng 63–66 `architecture.md` | ✅ |
| 10 | Cắt scope theo review (ADR #23) | 13 màn, bỏ P12, bỏ ảnh mockup | `screens-map.md` 13 route; `mockup-prompts.md` có banner OPTIONAL | ✅ |

## P1–P7 — Checklist khi làm UI tĩnh (chưa chạy)

| # | Kịch bản | Kỳ vọng | Thực tế | Đạt |
|---|---|---|---|---|
| 1 | `java -jar target\LANCord.jar --ui-v2` không có server | mở Sign in, 0 exception FXML/CSS | — | — |
| 2 | `--ui-shot` | PNG cho **mọi** route trong `screens-map.md`, đúng kích thước | — | — |
| 3 | Điều hướng rail/sidebar/back | mọi route tới được, không màn trắng | — | — |
| 4 | Resize 1000×640 và 1600×900 | không cắt chữ, không tràn bubble, scrollbar đúng | — | — |
| 5 | Tiếng Việt có dấu | "Nguyễn Văn Ậ" hiển thị đủ dấu, không clip | — | — |
| 6 | Gửi tin DM/group | bubble xuất hiện ngay, auto-scroll, input rỗng | — | — |
| 7 | Emoji + sticker | chèn/gửi đúng, render không ô vuông | — | — |
| 8 | Ghi âm (mock) | timer chạy, huỷ/gửi đúng, không kẹt mic | — | — |
| 9 | Wizard tạo group | validate tên trống, back/next không mất dữ liệu | — | — |
| 10 | Join group 3 policy | nút đổi đúng Open/Pending/Member | — | — |
| 11 | Kick | confirm → row mất → toast, số member giảm | — | — |
| 12 | Friends | Add → Requested; Pending → Accept → All | — | — |
| 13 | Avatar crop | khung 1:1, zoom, xuất 256×256 | — | — |
| 14 | OTP | 6 ô, paste được, sai mã báo lỗi, hết hạn chặn | — | — |
| 15 | Empty/loading/disconnected | 3 trạng thái đều có hình, không nhảy layout | — | — |

## P8–P11 — Kịch bản 2 client (chưa chạy)

| # | Kịch bản | Kỳ vọng |
|---|---|---|
| 1 | Thêm mail: nhập mail → OTP | mail tới hộp thư thật, mã 6 số, hết hạn 10 phút |
| 2 | Đổi mật khẩu 2 bước | sai mã 3 lần → chặn; đúng → login bằng mật khẩu mới |
| 3 | Quên mật khẩu | chỉ gửi tới mail đã xác thực; mã dùng 1 lần |
| 4 | Server console → SMTP → Test connection | thành công: chip `● SMTP OK`; sai App Password: `● Auth failed` |
| 5 | Gửi tin cho người offline | người nhận login thấy banner + badge đúng số |
| 6 | Mở hội thoại | badge 0, người gửi thấy "Seen" |
| 7 | Join group APPROVAL | owner thấy request; approve → requester vào; decline → bị từ chối |
| 8 | Join group OPEN | vào ngay, member list cập nhật ở client khác |
| 9 | Kick | người bị kick mất group + bị đuổi khỏi room; owner thấy toast |
| 10 | Room | 2 client cùng room thấy nhau; client ở kênh text **không** thấy stream |
| 11 | Share màn hình trong room | IP multicast **khác** IP của kênh text/group khác |
| 12 | Ghi âm thật | gửi/nhận bubble audio, phát lại được cả 2 phía |
| 13 | Sticker | hiển thị đúng sau khi load lại lịch sử |
| 14 | **Multicast pool** | tạo 3 room + 1 DM call cùng lúc → 4 địa chỉ IP **khác nhau**; rời hết → IP được thu hồi, tạo lại không trùng |
| 15 | **Kick khi đang trong room** | người bị kick bị đẩy khỏi room ngay, không còn nhận media |

## Chưa kiểm được

- Toàn bộ P1–P11: chưa bắt đầu code UI.
- Gửi mail thật: **chưa có Gmail App Password** của chủ dự án — sẽ chạy dev-mode (mã in console) trước.
- 2 máy LAN thật: cần desktop thứ hai + firewall Private cho `java.exe` (TCP 8888, UDP 9999).

## Ghi chú / lỗi phát hiện thêm

- `PROGRESS.md` từng ghi "Đợt 1 phần 2 đã xong" khi block `WORKLOG.md` còn `in-progress`; nay đã có block `done` (16:39) → khớp.
- `ServerManager.getMulticastIpForChannel` cấp IP vòng 1→254, **không thu hồi** trong một phiên chạy, và DM call dùng `userId` làm `channelId` → **hai lỗi này phải sửa ở P10** (ADR #22), nếu không tạo 2–3 room là đụng IP với DM.
- 12 file Java dirty của đợt fix trước đã được phiên khác commit thành `95c8637`; tag `v1-working` trỏ đúng commit này.
- Reviewer bổ sung 3 rủi ro (rò rỉ listener/media, resource trong fat JAR, OOM decode ảnh) — đã vào `BRIEF.md` §8 và DoD ở trên.
