<div align="center">

# LANCord

**Ứng dụng nhắn tin, gọi thoại/video và chia sẻ màn hình theo mô hình Discord hoạt động trong mạng LAN**

[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![JavaFX](https://img.shields.io/badge/JavaFX-21-4285F4?style=for-the-badge&logo=java&logoColor=white)](https://openjfx.io/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0%2B-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Maven](https://img.shields.io/badge/Maven-Wrapper-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![Protocol](https://img.shields.io/badge/Protocol-TCP%20%2B%20UDP%20Multicast-2EA44F?style=for-the-badge)](#kiến-trúc-hệ-thống)

[Tính năng](#-tính-năng-đã-hoàn-thiện) · [Giao diện](#️-giao-diện-ứng-dụng) · [Kiến trúc](#-kiến-trúc-hệ-thống) · [Cài đặt & Chạy](#-cài-đặt--khởi-chạy) · [Checklist LAN](#-checklist-trước-khi-demo-trên-lan)

<br/>

<img src="docs/screenshots/chat-dm.png" alt="LANCord Client Chat DM" width="820" />

<br/>

<img src="docs/screenshots/admin-console.png" alt="LANCord Server Admin Console" width="820" />

</div>

---

## 📑 Mục lục

- [Giới thiệu](#-giới-thiệu)
- [Công nghệ sử dụng](#-công-nghệ-sử-dụng)
- [Tính năng đã hoàn thiện](#-tính-năng-đã-hoàn-thiện)
- [Giao diện ứng dụng](#️-giao-diện-ứng-dụng)
- [Kiến trúc hệ thống](#-kiến-trúc-hệ-thống)
- [Cấu trúc thư mục](#-cấu-trúc-thư-mục)
- [Cài đặt & Khởi chạy](#-cài-đặt--khởi-chạy)
- [Checklist trước khi demo trên LAN](#-checklist-trước-khi-demo-trên-lan)
- [Kiểm thử & Xác minh](#-kiểm-thử--xác-minh)
- [Tài liệu & Lộ trình](#-tài-liệu--lộ-trình)
- [Tác giả](#-tác-giả)

---

## 💡 Giới thiệu

**LANCord** là đồ án môn học **Lập trình Mạng (Network Programming)**, xây dựng một nền tảng giao tiếp thời gian thực trong mạng nội bộ (LAN) không phụ thuộc Internet. Hệ thống kết hợp hai mô hình truyền tải:

- **TCP Control Plane (Client–Server):** Đảm bảo tin cậy cho xác thực, đồng bộ trạng thái, nhắn tin, quản lý bạn bè/nhóm, phân quyền, truyền tải tệp tin và cấp phát địa chỉ phiên media.
- **UDP Multicast Media Plane (P2P):** Truyền thẳng luồng âm thanh, webcam và chia sẻ màn hình (*Go Live*) giữa các máy trong LAN thông qua nhóm Multicast (`230.0.0.x:9999`) mà không đi qua Server, giảm tải băng thông và độ trễ.

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 🛠️ Công nghệ sử dụng

| Thành phần | Công nghệ / Thư viện | Vai trò |
|---|---|---|
| **Ngôn ngữ & Runtime** | Java 17 (JPMS `module-info.java`) | Nền tảng biên dịch và đóng gói |
| **Giao diện (UI)** | JavaFX 21 + AtlantaFX 2.0.1 (`PrimerLight`) + Font `Be Vietnam Pro` | Giao diện Client & Server Admin Console phẳng tối giản |
| **Truyền thông mạng** | Java `Socket` / `ServerSocket` (TCP) & `MulticastSocket` (UDP) | Control plane JSON & Media streaming P2P |
| **Cơ sở dữ liệu** | MySQL 8.0+ (`mysql-connector-j 8.3.0`, JDBC thuần) | Lưu trữ tài khoản, tin nhắn, nhóm, kênh, file, reaction |
| **Tuần tự hóa & Bảo mật** | Jackson Databind 2.17.0 · jBCrypt 0.4 · SMTP SSL/STARTTLS | Parse JSON UTF-8, hash mật khẩu, gửi OTP qua email |
| **Thu/Phát Media** | `webcam-capture` 0.3.12 · `java.awt.Robot` · Java Sound (`TargetDataLine`) | Capture webcam, màn hình, ghi âm voice note 16kHz WAV |
| **Build & Đóng gói** | Maven Wrapper (`mvnw.cmd`) + `maven-shade-plugin` | Đóng gói Fat JAR `target/LANCord.jar` chạy độc lập |

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## ✨ Tính năng đã hoàn thiện

### 1. Xác thực, Tài khoản & Bảo mật
- Đăng ký, đăng nhập với mật khẩu băm **BCrypt**, kiểm soát **single-session** (từ chối đăng nhập trùng khi phiên cũ đang online).
- Gắn & xác thực **Email qua OTP 6 số** (hỗ trợ SMTP SSL 465 / STARTTLS 587 hoặc dev-mode in OTP trực tiếp trên Server Console).
- Quên mật khẩu (3 bước với OTP), đổi mật khẩu, cập nhật hồ sơ cá nhân và **đổi Avatar** (tự động center-crop 1:1 256×256, cache cục bộ).
- Chống brute-force OTP (giới hạn 5 lần nhập sai, mã hết hạn tự động).

### 2. Nhắn tin Realtime & Tương tác
- **Direct Messages (DM)** và **Group Channel Chat** đồng bộ lịch sử từ MySQL.
- Hỗ trợ đa dạng nội dung: **Văn bản**, **Emoji**, **Sticker**, **Voice Note** (ghi âm trực tiếp WAV 16kHz mono tối đa 60 giây), **Hình ảnh** (xem preview) và **Tệp đính kèm** (upload/download theo chunk 512 KiB, cache tại `client_downloads/<user>/`).
- **Typing Indicator** (`TYPING_START` / `TYPING_STOP`), **Thả cảm xúc (Reactions)** lưu bền vững vào MySQL, **Trạng thái đã gửi / đã xem (`Seen`)** và đếm số tin chưa đọc (**Unread badge**).

### 3. Bạn bè, Tìm kiếm & Thông báo
- Tìm kiếm người dùng và nhóm công khai/riêng tư trong LAN.
- Kết bạn 2 chiều (gửi lời mời, hủy lời mời, chấp nhận/từ chối), lọc danh sách **All / Online / Pending**.
- Trung tâm **Thông báo (Notifications)** realtime (lời mời kết bạn, duyệt/từ chối/kick khỏi nhóm), đánh dấu đã đọc.

### 4. Nhóm, Kênh, Phòng họp & Phân quyền (RBAC)
- Tạo nhóm với chính sách tham gia (mở tự do / cần duyệt), khám phá nhóm (**Discover Groups**).
- Tạo kênh chat (`TEXT`) và phòng thoại/video (`ROOM`).
- **Phân quyền 3 cấp** (`OWNER` / `ADMIN` / `MEMBER`): duyệt/từ chối yêu cầu tham gia, thăng/giáng chức Admin, chuyển quyền Owner, kick/ban thành viên, đổi cài đặt nhóm.

### 5. Gọi Video/Voice P2P & Chia sẻ màn hình (Go Live)
- **Cuộc gọi DM 1–1** (Voice / Video / Screen Share) với hộp thoại cuộc gọi đến (`IncomingCallOverlay`) và cửa sổ cuộc gọi (`CallWindow`), đồng bộ thẻ lịch sử cuộc gọi vào đoạn chat.
- **Phòng họp đa người (`ROOM`)** đồng bộ trạng thái Mic / Cam / Share realtime giữa các thành viên qua RAM RoomState.
- Bộ cấp phát IP Multicast **`BitSet(255)`** (`230.0.0.1–254:9999`) tách namespace `"DM:min_max"` và `"CH:channelId"`, tự động thu hồi IP khi rời phòng hoặc ngắt kết nối.

### 6. Server Admin Console (Giao diện quản trị)
- Thiết kế phẳng tối giản, không phụ thuộc IDE khi chạy (`java -jar target/LANCord.jar server`).
- Chọn port TCP trước khi Start/Stop, xem **danh sách User Online** (Avatar, Display Name, `@username`, `ip:port`), **nhật ký hoạt động realtime** (bôi chọn/đọc chi tiết, lọc, xuất/nhập `.txt` và `.csv`).
- Tab cấu hình **SMTP** (SSL 465 / STARTTLS 587) kèm nút **Test Connection / Send Test Mail** trực tiếp trên giao diện.
- Hỗ trợ chế độ **`--headless`** cho môi trường server không có màn hình GUI.

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 🖼️ Giao diện ứng dụng

### Giao diện Client (JavaFX 21)

| Màn hình | Mô tả | Xem trước |
|---|---|---|
| **Đăng nhập** | Kết nối tới Server IP/Port trong LAN, chuyển đổi Đăng nhập / Đăng ký / Quên mật khẩu | <img src="docs/screenshots/auth-sign-in.png" width="380" /> |
| **Trang chào mừng** | Điều hướng nhanh sau khi đăng nhập, thanh bên trái (Rail) & danh sách hội thoại | <img src="docs/screenshots/app-shell-welcome.png" width="380" /> |
| **Chat 1–1 (DM)** | Nhắn tin realtime, file/ảnh/voice/sticker, reaction, trạng thái `Seen`, nút gọi Voice/Video | <img src="docs/screenshots/chat-dm.png" width="380" /> |
| **Chat Nhóm** | Danh sách kênh văn bản & phòng thoại/video của nhóm, phân tách ngày & unread | <img src="docs/screenshots/chat-group.png" width="380" /> |
| **Phòng Voice / Video** | Phòng họp đa người đồng bộ trạng thái Mic / Cam / Screen Share | <img src="docs/screenshots/chat-room.png" width="380" /> |
| **Cửa sổ Cuộc gọi** | Luồng video/chia sẻ màn hình P2P, self-preview và thanh điều khiển Mic/Cam/Share/End | <img src="docs/screenshots/overlay-call-window.png" width="380" /> |

<details>
<summary><b>Xem thêm các màn hình Bạn bè, Quản trị Nhóm, Cài đặt & Server Console</b></summary>

<br/>

| Màn hình | Mô tả | Xem trước |
|---|---|---|
| **Bạn bè** | Tab All / Online / Pending, tìm kiếm và gửi lời mời kết bạn | <img src="docs/screenshots/friends-all.png" width="380" /> |
| **Khám phá Nhóm** | Tìm kiếm nhóm trong LAN, xem số thành viên & gửi yêu cầu tham gia | <img src="docs/screenshots/groups-discover.png" width="380" /> |
| **Quản trị Nhóm** | Quản lý thành viên, duyệt yêu cầu tham gia, phân quyền Admin/Owner, kick/ban | <img src="docs/screenshots/group-manage-members.png" width="380" /> |
| **Cài đặt Tài khoản** | Cập nhật hồ sơ, đổi Avatar center-crop 1:1, bảo mật Email OTP & đổi mật khẩu | <img src="docs/screenshots/settings-profile.png" width="380" /> |
| **Server Admin Console** | Giám sát kết nối `ip:port`, log hệ thống realtime, export `.txt/.csv`, cấu hình SMTP | <img src="docs/screenshots/admin-console.png" width="380" /> |

</details>

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 🏗️ Kiến trúc hệ thống

### Luồng truyền thông Hybrid (TCP Control + UDP Multicast Media)

```text
LAN                         ┌────────────── Server (TCP 8888) ──────────────┐
┌──────────┐  TCP JSON     │ ServerMain ──► ServerRuntime                  │
│ Client A │──────────────►│   └─ ServerManager (online, BitSet IP, rooms) │
│ (JavaFX) │◄──────────────│        └─ ClientHandler (1 thread/client)     │
└────┬─────┘  UTF-8 lines  │             ├─ Account/Friend/Group/Conv      │
     │                     │             └─ Repos ──► MySQL 8              │
     │  UDP Multicast      │   server.observe ──► server.ui (Admin GUI)    │
     │  230.0.0.x:9999     └───────────────────────────────────────────────┘
     │  (12B header, max 1388B payload)
     ▼
┌──────────┐
│ Client B │  Media (Audio / Webcam / Screen) đi thẳng A ──► B
└──────────┘  Server chỉ cấp phát IP Multicast & chuyển tiếp tín hiệu
```

### Quy ước giao thức & phân lớp
- **Control Plane:** TCP newline-delimited JSON (UTF-8), gồm **88 `MessageType`** (xác thực, hồ sơ, OTP, bạn bè, hội thoại, nhóm/kênh/phòng, file, cuộc gọi, typing, reaction). Mặc định cổng `8888` (đổi được trên Server Console hoặc qua CLI/env).
- **Media Plane:** UDP Multicast `230.0.0.1–254:9999`, header nhị phân **12 byte**, `MAX_PAYLOAD = 1388` byte, tái lắp ráp khung hình qua `FragmentBuffer`.
- **Phân tách tầng phụ thuộc:** `common` độc lập hoàn toàn; `server` không import `client`; `client.ui.v2` giao tiếp qua seam `api/*` và `NetworkBackend` (không mở `Socket` hay gọi `Repo` trực tiếp); `server.ui` chỉ quan sát qua `ServerEventBus`.

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 📂 Cấu trúc thư mục

```text
LANCord/
├── docs/
│   ├── flows/                  # Sơ đồ luồng & catalog 88 MessageType
│   └── screenshots/            # Ảnh chụp giao diện Client & Server Console
├── src/main/
│   ├── java/edu/vku/lancord/
│   │   ├── common/
│   │   │   ├── model/          # DTO dùng chung (User, ChatMessage, GroupDetail, RoomState...)
│   │   │   └── protocol/       # Message, MessageType (88 loại), JsonUtil
│   │   ├── client/
│   │   │   ├── ClientMain.java # Entrypoint Client (JavaFX UI)
│   │   │   ├── Launcher.java   # Fat JAR launcher (Client / Server dispatch)
│   │   │   ├── network/        # TCPConnection (newline JSON, listen thread)
│   │   │   ├── udp/            # UDPHeader (12B), FragmentBuffer, UDPStreamSender/Receiver
│   │   │   ├── media/          # Audio/Webcam/Screen capture, VoiceRecorder, Playback
│   │   │   └── ui/v2/          # Giao diện chính: api, net, media, shell, pages, dialogs, overlays
│   │   └── server/
│   │       ├── ServerMain.java # Entrypoint Server (GUI mặc định hoặc --headless)
│   │       ├── core/           # ServerRuntime, ServerManager, ClientHandler & *Handler
│   │       ├── db/             # DatabaseManager, DatabaseSeeder & 8 Repositories (JDBC)
│   │       ├── mail/           # MailService (SMTP SSL 465 / STARTTLS 587 thuần SSLSocket)
│   │       ├── observe/        # ServerEventBus (queue 5000), ServerEvent, EventKind
│   │       └── ui/             # Admin Console (ServerConsoleApp, OnlineUsersView, ActivityLogView)
│   └── resources/
│       ├── fonts/              # Be Vietnam Pro
│       └── migration/          # SQL migration scripts
├── schema.sql                  # Schema MySQL chuẩn (nguồn duy nhất)
├── pom.xml                     # Cấu hình Maven & Shade Fat JAR
├── mvnw.cmd / mvnw             # Maven Wrapper (không cần cài sẵn Maven)
├── SYSTEM_ARCHITECTURE.md      # Tài liệu phân tích kiến trúc chi tiết
├── UDP_P2P_FLOW.md             # Tài liệu chi tiết luồng UDP Multicast
└── PROGRESS.md                 # Theo dõi tiến độ & backlog
```

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 🚀 Cài đặt & Khởi chạy

### Yêu cầu môi trường
- **Java JDK 17+** (`JAVA_HOME` trỏ tới JDK 17)
- **MySQL Server 8.0+**
- Dự án dùng **Maven Wrapper** (`.\mvnw.cmd` trên Windows hoặc `./mvnw` trên Linux/macOS), không cần cài `mvn` toàn cục.

### 1. Khởi tạo Cơ sở dữ liệu
Chạy MySQL server và nạp file [`schema.sql`](./schema.sql) ở thư mục gốc để tạo database `lancord`, các bảng và index.

Mặc định `DatabaseManager` kết nối `localhost:3306`, database `lancord`, user `root`, mật khẩu rỗng. Có thể ghi đè bằng biến môi trường (không cần sửa code):

```powershell
$env:LANCORD_DB_URL      = "jdbc:mysql://localhost:3306/lancord?allowPublicKeyRetrieval=true&useSSL=false"
$env:LANCORD_DB_USER     = "root"
$env:LANCORD_DB_PASSWORD = "your_mysql_password"
```

### 2. Build Fat JAR
```powershell
.\mvnw.cmd clean package
```
Kết quả tạo ra `target\LANCord.jar` (đã đóng gói sẵn JavaFX và toàn bộ thư viện phụ thuộc, chạy trực tiếp ngoài IDE).

### 3. Chạy Server

**Cách 1 — Chế độ có giao diện Admin Console (mặc định):**
```powershell
java -jar target\LANCord.jar server
```
Trên cửa sổ Server Console, kiểm tra/chỉnh Port TCP (mặc định `8888`) và nhấn **Start** để bắt đầu nhận kết nối. File upload được lưu tại `server_storage/`.

**Cách 2 — Chế độ dòng lệnh (`--headless`):**
```powershell
java -jar target\LANCord.jar server --headless
java -jar target\LANCord.jar server --headless --port 8890
```
*Thứ tự ưu tiên port:* `--port` → biến môi trường `LANCORD_PORT` → giá trị đã lưu trong GUI → `8888`.

### 4. Chạy Client
```powershell
java -jar target\LANCord.jar
```
Tại màn hình đăng nhập, nhập **Server IP** (dùng IP LAN của máy chạy server nếu test nhiều máy, tránh dùng `127.0.0.1`) và **Port** (để trống = `8888`).

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## ✅ Checklist trước khi demo trên LAN

- [ ] Các máy Server và Client nằm cùng subnet và `ping` thông nhau.
- [ ] **Windows Firewall:** cho phép `java.exe` trên mạng **Private** ở cả Server và Client; mở cổng `8888/TCP` (hoặc port đã chọn) và `9999/UDP`.
- [ ] Client nhập đúng **IP LAN** của máy Server (ví dụ `192.168.1.x`), không dùng `127.0.0.1`.
- [ ] Tắt hoặc kiểm tra các card mạng ảo (VPN, VirtualBox, Hyper-V) để đảm bảo Multicast gửi đúng card mạng LAN vật lý.
- [ ] Một số router Wi-Fi bật *AP Isolation* hoặc chặn IGMP Multicast — ưu tiên dùng **cáp LAN** hoặc hotspot nội bộ nếu stream video/màn hình không lên hình.

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 🧪 Kiểm thử & Xác minh

Dự án tích hợp các bộ tự kiểm thử nội bộ (self-checks & visual checks) chạy trực tiếp trên Fat JAR:

| Bộ kiểm thử | Phạm vi kiểm tra |
|---|---|
| `ServerLogicSelfCheck` | Logic server, phân quyền RBAC, trạng thái friend/group (18/18 PASS) |
| `SecurityAndLogicSelfCheck` | Bảo mật payload, CSS & đồng bộ trạng thái Client (17/17 PASS) |
| `ServerConsoleVisualCheck` | Render Server Admin Console, 0 CSS warning, export/import log `.txt/.csv` (9/9 PASS) |
| `ComposerVisualCheck` | Render ô soạn thảo tin nhắn, emoji picker, scroll đa dòng (4/4 PASS) |

Xuất lại bộ ảnh snapshot giao diện Client vào `build/ui-shots/`:
```powershell
java -Dlancord.shot=all -jar target\LANCord.jar
```

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 📚 Tài liệu & Lộ trình

- [`docs/flows/00-overview.md`](./docs/flows/00-overview.md) — Sơ đồ luồng hoạt động tổng quan.
- [`docs/flows/message-catalog.md`](./docs/flows/message-catalog.md) — Danh mục chi tiết 88 `MessageType`.
- [`SYSTEM_ARCHITECTURE.md`](./SYSTEM_ARCHITECTURE.md) — Phân tích kiến trúc hệ thống (dùng cho báo cáo/thuyết trình).
- [`UDP_P2P_FLOW.md`](./UDP_P2P_FLOW.md) — Chi tiết kỹ thuật phân mảnh & lắp ráp gói tin UDP Multicast.
- [`PROGRESS.md`](./PROGRESS.md) — Tiến độ phát triển và các hạng mục mở rộng (download chunking cho file >10MB, TCP heartbeat).

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>

---

## 👤 Tác giả

- **Khang** — [Khang-23ITB093](https://github.com/Khang-23ITB093) (`khangvq.23itb@vku.udn.vn`)
- Đồ án học phần **Network Programming** — Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn (VKU).

<div align="right">(<a href="#lancord">lên đầu trang</a>)</div>
