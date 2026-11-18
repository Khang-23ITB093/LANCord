# Project charter — LANCord

- **Chartered:** 2026-11-04
- **Mode:** inherited (đã có 4.528 dòng Java + 5 tài liệu, chưa có cấu hình agent)
- **Hosts:** DeepSeek Harness, Antigravity, Claude Code (+ Cursor/Codex đọc chung `.agents/`)
- **Charter owner:** Khang — người duyệt mọi thay đổi kiến trúc

## 1. Goal

Các máy trong cùng mạng LAN kết nối, trò chuyện và chia sẻ màn hình như một app Discord thật.

**Success criteria**
- Server + 2–3 client trên LAN thật: login → chat text (DM + group) → gửi file → Go Live → DM video call, không treo, không phải restart server.
- `.\mvnw.cmd clean package` ra `target\LANCord.jar`, chạy được ngoài IDE.
- Báo cáo/slide khớp với hành vi thật của code.
- Tính năng "gần như Discord" của phạm vi đã chốt chạy được, phần còn lại nằm trong `PROGRESS.md` backlog.

**Out of scope** (chưa làm, có thể bổ sung sau)
- Nitro/Store, quest, sticker/emoji picker nâng cao, reactions, threads, pinned messages, search.
- Cây kênh phân cấp (channel tree) như Discord.
- Mobile/web client, mã hoá E2E, voice channel N–N thật sự (mesh nhiều chiều).
- Hơn 10 client đồng thời; không cam kết chạy qua Internet/WAN.

## 2. Architecture

- **Style:** layered + event dispatch theo `MessageType`; media plane P2P qua UDP multicast, control plane qua TCP.
- **Boundary rule:** `common` không import `client`/`server`; `server` không import `client`; `client/ui` không mở `Socket`, không gọi `Repo`; `Repo` không import `ui`.
- **Data:** MySQL 8 database `lancord`; `schema.sql` là nguồn duy nhất (không có migration tool); DB local được phép tạo lại.
- **Hard constraints:** TCP **mặc định** `8888` (đổi được khi khởi chạy — decision #10) newline-delimited JSON · multicast `230.0.0.x:9999` · header UDP 12 byte · `MAX_PAYLOAD` 1388 · file chunk TCP 512 KiB · **35** `MessageType`.
- **Frozen interfaces:** tên `MessageType`, tên field JSON, cấu trúc bảng trong `schema.sql`, layout header UDP, multicast `230.0.0.x:9999`. Port TCP `8888` chỉ còn là **giá trị mặc định**, không đóng băng. Đổi = ADR trước, code sau.

## 3. Code & quality

- **Stack:** Java 17, JavaFX 21, JPMS, Maven wrapper, MySQL JDBC thuần, Jackson, jBCrypt, webcam-capture, AtlantaFX.
- **Commands:** build `.\mvnw.cmd clean package` · check nhanh `.\mvnw.cmd -q compile` · không có test runner đang dùng.
- **Test strategy:** unit test cho lớp pure-logic (`JsonUtil`, `UDPHeader`, `FragmentBuffer`, model DTO) khi đã có hạ tầng test; UI/network verify bằng kịch bản 3 client trong `60-verify-protocol.md`. Không đặt % coverage.
- **Definition of done:** xem `AGENTS.md`. Tóm tắt: build xanh + kịch bản verify + flow doc cập nhật nếu đổi protocol.
- **Forbidden:** `catch {}` rỗng · hard-code port/IP/credential · cập nhật UI ngoài `Platform.runLater` · lambda lồng/chain `stream()` dài · class trùng chức năng · nhồi feature vào `MainController` · I/O file hoặc decode ảnh trên FX thread.

## 4. Working agreement

- **Language:** tiếng Việt, gọn, bảng thay văn xuôi, không filler.
- **Approval gate:** luôn plan trước → chờ duyệt → code → verify → báo cáo. Từ khoá duyệt: `duyệt`, `ok`, `làm đi`, `approve`, `lgtm`, `proceed`. "chắc là ổn" **không** phải duyệt.
- **Decide alone:** chi tiết nội bộ, format, cấu trúc test, tên biến cục bộ.
- **Ask first:** kiến trúc, interface công khai, schema, dependency mới, xoá bất cứ thứ gì, hành động không thể hoàn tác.
- **Git:** tác giả `Khang khangvq.23itb@vku.udn.vn`; Conventional Commits (`feat(ui):`, `fix(p2p):`…); commit khi được yêu cầu hoặc ở milestone đã verify; **không tự commit `wip`**, **không push khi chưa hỏi**; không thêm trailer AI.
- **Trạng thái & resume:** mỗi bước mở bằng block `in-progress` trong `WORKLOG.md` và đóng bằng block `done`; phiên mới đọc block cuối + đối chiếu `git status`; khi worklog mâu thuẫn với git thì **git thắng** (`.agents/rules/70-resume-protocol.md`).
- **Commands:** được chạy không hỏi — đọc file, `git status/log/diff`, `.\mvnw.cmd compile|package`. Phải hỏi — cài đặt, chạy server dài hạn, migration/xoá DB, mọi lệnh đổi dữ liệu.
- **Report format:** file đã đổi · lệnh đã chạy + kết quả thật · còn lại · cần gì từ người dùng.

## 5. Skills

- **Installed:** `living-docs-governance`, `architecture-decision-records`, `change-impact`, `security-review`, `mysql-patterns` (xem `.agents/skills/REGISTRY.md`).
- **Available on demand (global):** `codegraph`, `mistake-memory`, `orimise-deep-planning`, `multi-model-orchestration`, `git-clean-workflow`, `project-charter`.
- **Recommended, not installed:** không có. `java-coding-standards` bị loại vì viết cho Spring/Quarkus — dự án không dùng cả hai.

## Open questions

- Heartbeat/keep-alive cho TCP: chưa có; hiện xử lý bằng cách cho login mới "đá" session cũ. Cần chốt có làm PING–PONG không (owner: Khang) — không chặn demo.
- Upload dở dang (file "ma"): chưa có trạng thái upload trong schema; cần chốt có thêm cột `status` hay dọn rác khi khởi động — không chặn demo.
- Giới hạn 10MB/file là tạm thời trước demo; sau demo có thể nâng và làm download theo chunk.
