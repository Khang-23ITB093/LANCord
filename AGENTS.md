# LANCord

Ứng dụng chat + chia sẻ màn hình kiểu Discord chạy trong mạng LAN: JavaFX client, TCP control-plane (newline-delimited JSON), UDP multicast cho media, server MySQL. Đồ án Network Programming.

## Stack
- Java 17 (`JAVA_HOME=jdk-17`) · JavaFX 21 · JPMS (`module-info.java`) · Maven wrapper
- Build: `.\mvnw.cmd clean package` → `target\LANCord.jar`
- Chạy: `java -jar target\LANCord.jar` (client) · `java -jar target\LANCord.jar server` (server + cửa sổ console)
- Server không GUI: `java -jar target\LANCord.jar server --headless [--port N]` · port: `--port` > `LANCORD_PORT` > nhớ trong GUI > `8888`
- Data: MySQL 8, `schema.sql` là nguồn duy nhất · Test: **chưa có** `src/test`

## Process (bắt buộc)
0. **Bước 0 — vào phiên:** đọc 3 file charter + **block cuối `WORKLOG.md`** → `git status --short` + `git log --oneline -3` → nếu block cuối ≠ `done` thì chạy `.\mvnw.cmd -q compile` → in 1 dòng: "đang ở bước X, còn Y việc, build xanh/đỏ".
1. Plan trước, code sau. Trình plan rồi **dừng chờ duyệt** (`duyệt`, `ok`, `làm đi`, `approve`, `lgtm`, `proceed`). Không sửa file trong chính lượt trình plan.
2. **Ghi `WORKLOG.md` trước mỗi bước** (block `in-progress`: doing/files/next/verify/ngoài-repo), thêm block `done` khi xong. Trạng thái chỉ nằm trong chat thì coi như sẽ mất.
3. Verify bằng lệnh thật: `.\mvnw.cmd clean package` phải `BUILD SUCCESS`. Không nhận "xong" khi chưa chạy — **chưa có test tự động** nên "xanh" chỉ là compile + đóng gói.
4. Phải dừng giữa chừng khi code đang hỏng → block `status: broken`, ghi rõ "đừng build rồi kết luận xong".
5. Request trái kiến trúc hoặc luật bên dưới → nói rõ và đưa lựa chọn. Không lặng lẽ đi lệch.
6. Báo cáo cuối: file đã đổi · lệnh đã chạy + kết quả thật · còn lại · cần gì từ người dùng.

## Architecture rule
- Layered + dispatch theo `MessageType`: `MainController` → `TCPConnection` → `ServerMain`/`ServerRuntime` → `ServerManager` → `ClientHandler` → `Repo` → MySQL. Media đi thẳng UDP multicast, không qua server.
- Server console chỉ **quan sát**: `ClientHandler`/`ServerManager` → `ServerEventBus` (queue chặn-trên) → `server.ui` (FX thread). Không đổi wire protocol, `server.ui` không mở `Socket`, không gọi `Repo`.
- Luật phụ thuộc: `common` không import `client`/`server` · `server` không import `client` · `client/ui` không mở `Socket`, không gọi `Repo` · `Repo` không import `ui`.
- Đổi module boundary, interface công khai, schema DB hoặc wire protocol → ghi quyết định vào `.agents/context/architecture.md` **trước** khi sửa code.

## Boundaries
- Always: giữ tương thích wire protocol (`MessageType` + tên field JSON) và `schema.sql`; dùng `.\mvnw.cmd` (máy này **không có** `mvn` trên PATH).
- Ask first: dependency mới, đổi schema, đổi tên/ý nghĩa `MessageType`, xoá file.
- Never: hard-code credential hoặc secret · `catch {}` rỗng · cập nhật UI ngoài `Platform.runLater` · chain `stream()` dài, lambda lồng · nhồi tính năng mới vào `MainController` · tạo class trùng chức năng thứ hai.

## Definition of done
- `.\mvnw.cmd clean package` = `BUILD SUCCESS`, không warning mới.
- Feature: chạy được kịch bản trong `.agents/rules/60-verify-protocol.md`, hoặc nói rõ phần chưa chạy được.
- Đổi protocol/luồng dữ liệu → cập nhật `docs/flows/message-catalog.md` trong cùng lượt.
- Đổi tiến độ → cập nhật `PROGRESS.md`.
- Bước dở/việc còn lại đã nằm trong `WORKLOG.md`; bước xong đã tóm 1 dòng vào `PROGRESS.md`.

## Skills
Đã cài trong `.agents/skills/` (+ mirror `.claude/skills/`): `codegraph`, `living-docs-governance`, `architecture-decision-records`, `change-impact`, `security-review`, `mysql-patterns`. Thư viện chung: `SKILLS_HOME`. Đọc `SKILL.md` trước khi dùng, và nói rõ đang dùng skill nào. Clone mới thì cài lại theo `.agents/skills.manifest.json`.

## Detail
- Verify LAN + cập nhật flow doc: `.agents/rules/60-verify-protocol.md`
- Resume / nhật ký từng bước: `.agents/rules/70-resume-protocol.md`
- Làm việc với tôi: `.agents/rules/30-collaboration.md`
- Code standards: `.agents/rules/20-code-standards.md`
- Git: `.agents/rules/40-git-workflow.md`
- An toàn: `.agents/rules/50-security-safety.md`
- Kiến trúc: `.agents/rules/10-architecture.md`
- Charter: `.agents/context/charter.md` · Kiến trúc bản ghi: `.agents/context/architecture.md`
- Sơ đồ luồng: `docs/flows/00-overview.md` + `docs/flows/message-catalog.md`
- Template feature: `specs/_TEMPLATE/`

## Bắt đầu phiên mới
"Đọc `AGENTS.md`, `.agents/context/charter.md`, `.agents/context/architecture.md` và block cuối `WORKLOG.md` rồi tiếp tục công việc theo đúng charter."
