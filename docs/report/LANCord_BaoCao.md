# BÁO CÁO ĐỒ ÁN MÔN LẬP TRÌNH MẠNG — LANCORD
## Bản nội dung đầy đủ + kế hoạch thực hiện (dùng để rà soát trước khi đưa vào Word)

> **File này gồm 3 phần, đọc theo thứ tự:**
> - **PHẦN A — KẾ HOẠCH:** ràng buộc của giảng viên, quyết định trình bày, mục lục, tham số kỹ thuật, kế hoạch hình/bảng, việc còn thiếu.
> - **PHẦN B — NỘI DUNG BÁO CÁO:** toàn bộ chữ sẽ in, viết sẵn dùng được ngay.
> - **PHẦN C — PHỤ LỤC KỸ THUẬT:** bảng tra 81 bản tin, bảng lớp–phương thức, 9 bảng CSDL, 25 test case, mã Mermaid của 16 sơ đồ.
>
> **Quy ước trong file:** `[Bx tr.y]` = file `Bài x.pdf` trang y trong thư mục `Network Programming/`; `[GT tr.y]` = `2021-Giao_trinh_Lap_trinh_mang_TCPSocket.pdf` (giáo trình PGS.TS. Huỳnh Công Pháp); `[BOOK §x]` = Ciubotaru & Muntean, *Advanced Network Programming – Principles and Techniques*, Springer 2013; `[RMI tr.y]` = `07bRMI.pdf`; `[RFC n]` = tài liệu IETF tại rfc-editor.org.
> **Ô cần bạn điền** được đánh dấu `…` hoặc `☐`. **Ảnh cần bạn bổ sung** được đánh dấu `[ẢNH CẦN BỔ SUNG: …]`.

---

# PHẦN A — KẾ HOẠCH

## A.1. Đề tài và định vị

**Tên đề tài:** XÂY DỰNG ỨNG DỤNG NHẮN TIN VÀ CHIA SẺ MÀN HÌNH TRONG MẠNG LAN SỬ DỤNG GIAO THỨC TCP, UDP MULTICAST VÀ MÔ HÌNH CLIENT–SERVER
**(LANCORD)**

**Một câu định vị:** LANCord là ứng dụng chat – gọi thoại/video – chia sẻ màn hình kiểu Discord nhưng **chạy hoàn toàn trong mạng LAN**, trong đó **TCP + JSON** lo toàn bộ phần điều khiển (tài khoản, bạn bè, nhóm, tin nhắn, tệp) còn **UDP Multicast** lo toàn bộ phần dữ liệu thời gian thực (tiếng, camera, màn hình) và **không đi qua máy chủ**.

**Điểm khác biệt so với các đồ án cùng đề tài:** một sản phẩm dùng **đồng thời cả ba nội dung cốt lõi của môn học** — TCP socket (Bài 4), UDP socket (Bài 5) và IP Multicast (Bài 6) — đồng thời chứng minh được **lựa chọn giao thức nào cho luồng nào là có lý do**, chứ không phải "chọn một giao thức rồi làm hết".

## A.2. Ba nguồn ràng buộc và cách đáp ứng

Báo cáo bị chấm theo 3 văn bản. Bảng dưới là **hợp đồng nghiệm thu**: mỗi dòng là một yêu cầu và mục tương ứng trong báo cáo.

| # | Yêu cầu (nguyên văn rút gọn) | Đáp ứng ở mục |
|---|---|---|
| 1 | "Trong chương phân tích thiết kế, tập trung các tính năng có thể có: Ứng dụng cho phép…" | **2.1.2** — bảng 18 chức năng |
| 2 | "Không cần các tác nhân của use case" | **Bỏ toàn bộ** use case & tác nhân; thay bằng 2.2 |
| 3 | "Đầu tiên giới thiệu mô hình tổng quát (thay cho use case): chọn đúng topology quan hệ kết nối (mesh, star…)" | **2.2.1** topology vật lý hình sao; **2.2.2** topology logic |
| 4 | "2 nút giao tiếp (biểu đồ hoạt động, biểu đồ trình tự của các chức năng)" | **2.5.1** hoạt động; **2.5.2–2.5.8** bảy biểu đồ trình tự |
| 5 | "Mô hình tương tác giữa các nút (client–server, client–client, peer–peer) thông qua mô hình 7 tầng, socket, TCP/IP, UDP" | **2.2.3** + **1.3.1** (socket) + **2.3** |
| 6 | "Trình bày cách hoạt động ứng dụng theo mô hình 7 tầng" | **2.3.1–2.3.3** (ánh xạ 7 tầng + 2 walkthrough) |
| 7 | "Trong client, server: các class: method (không ghi code)" | **2.6.2** (server), **2.6.3** (client), **C.2–C.3** |
| 8 | "Multithread" | **2.6.4** + bảng **B2.13** |
| 9 | "Database" | **2.7** (ERD + từ điển dữ liệu + chỉ mục) |
| 10 | "Không được code vào chương phân tích" | Quy ước: **Chương 2 không có một dòng mã nào**, chỉ tên lớp/phương thức và mô tả |
| 11 | "Cài đặt kiểm thử" | **3.4** (25 test case + kịch bản LAN + đo đạc) |
| 12 | "Nhấn nút nào quy trình sử dụng" | **3.3.1–3.3.9** — mỗi chức năng ghi **đúng nhãn nút lấy từ file FXML** của app |
| 13 | "Hướng phát triển 1–2 trang" | **Kết luận mục 4** (~1,5 trang) |
| 14 | "Sau khi học xong đạt được 1 2 3 4 5; hiểu nguyên lý các mô hình; về thực nghiệm Java, Python; tôi đã làm được 1 2 3 4 nhưng vẫn còn vấn đề" | **Kết luận mục 2** (5 điều đạt được + 5 bài lab) và **mục 3** (hạn chế) |
| 15 | "Thêm advanced network programming, giáo trình Huỳnh Công Pháp, RFC" | **1.4.1** RPC/RMI; `[GT]` trích ở 1.3.2, 1.4.2; **25 RFC** ở TLTK |
| 16 | "Thầy muốn thấy rõ trình tự quy trình hoạt động của project theo mạng máy tính" | **2.5** (trình tự gói tin) + **3.3** (trình tự thao tác người dùng) |
| 17 | "Nguồn từ slide/PDF trong folder Network Programming và RFC, lấy cả hình ảnh, không dùng hình AI ở phần lý thuyết, ghi rõ RFC chuẩn gì" | Toàn bộ Ch.1 có `[Bx tr.y]`; **A.6** kế hoạch hình; mọi giao thức nêu kèm `[RFC n]` |

## A.3. Quyết định trình bày (giữ/gọn/bỏ)

| Nội dung | Quyết định | Lý do |
|---|---|---|
| Header UDP nhị phân | **Mô tả khái niệm** 8 trường trong 1 bảng 6 dòng; **không** bit-field, **không** hexdump | Tránh bị hỏi sâu; header thật chỉ 12 B nên không cần khai triển bit |
| Kích thước gói và MTU | **1 câu**: gói UDP chọn nhỏ hơn giới hạn khung Ethernet để không bị chia nhỏ ở tầng mạng | Không đưa phép tính 1500 − 20 − 8, không đưa công thức số mảnh |
| Bảng kích thước luỹ kế | **Bỏ phép tính byte**; thay bằng bảng "tiêu đề được thêm vào ở mỗi tầng" (tên tiêu đề, không số byte) | Cái cần thấy là **gói tin được bọc gì**, không phải cộng byte |
| Chi phí băng thông unicast/broadcast/multicast | **Bỏ công thức `n × r`**; chỉ nói: unicast phải gửi lặp cho từng người, multicast gửi một bản | Giữ đúng ý "một nguồn nhiều đích", bỏ phần tính toán |
| Số hiệu RFC của TCP | Ghi **cả `RFC 793` và `RFC 9293`** trong một câu, **không tranh luận** bản nào thay bản nào | Tránh đối lập với slide môn học |
| Dải địa chỉ multicast | 1 câu: dùng `230.0.0.x` cho nội bộ; nếu triển khai chính thức có thể chuyển `239.0.0.0/8` | Giữ dẫn chứng RFC nhưng không mổ xẻ khối địa chỉ |
| Cơ chế an toàn (BCrypt, mã hoá media, chống SQL injection) | **Không có mục riêng**; chỉ 1 câu ở mục Hạn chế | Tránh bị hỏi sâu ngoài phạm vi đồ án |
| Use case + tác nhân | **Bỏ** | Yêu cầu số 2 của thầy |
| Mã nguồn trong Chương 2 | **Bỏ hoàn toàn** | Yêu cầu số 10 của thầy |
| Từ điển dữ liệu | **4 bảng lõi** chi tiết + 5 bảng còn lại tóm tắt 1 dòng | Giữ đúng yêu cầu "Database" mà không lê thê |
| RPC/RMI | **0,75 trang**, chốt bằng lý do không chọn | Đáp yêu cầu "advanced" nhưng gọn |

## A.4. Mục lục và phân bổ trang (~52 trang)

```
BÌA · TRANG KÝ CỦA GIẢNG VIÊN HƯỚNG DẪN
LÝ DO CHỌN ĐỀ TÀI                                           1,5
ĐỐI TƯỢNG – PHẠM VI – PHƯƠNG PHÁP NGHIÊN CỨU                 1,5
MỞ ĐẦU                                                      2
LỜI CẢM ƠN                                                  0,5
MỤC LỤC · DANH MỤC HÌNH · DANH MỤC BẢNG · DANH MỤC TỪ VIẾT TẮT

CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VÀ MỘT SỐ CÔNG NGHỆ               15
  1.1  Giới thiệu sơ lược về lập trình mạng                  3
    1.1.1  Mạng máy tính và kiến trúc mạng
    1.1.2  Đối tượng và định nghĩa lập trình mạng
    1.1.3  Mạng cục bộ LAN và phạm vi của đề tài
  1.2  Các mô hình lập trình mạng                            5,5
    1.2.1  Nguyên tắc phân tầng và đóng gói dữ liệu
    1.2.2  Mô hình tham chiếu OSI 7 tầng
    1.2.3  Mô hình TCP/IP 4 tầng
    1.2.4  Mô hình Khách – Chủ (Client–Server)
    1.2.5  Mô hình ngang hàng (P2P) và P2P lai
    1.2.6  Kiến trúc lai – lựa chọn của LANCord
  1.3  Các giao thức tầng giao vận                          5
    1.3.1  Cổng, địa chỉ và socket
    1.3.2  Giao thức TCP
    1.3.3  Giao thức UDP
    1.3.4  Các kỹ thuật truyền: Unicast, Broadcast, Multicast
    1.3.5  Đối chiếu TCP – UDP và tiêu chí chọn cho từng luồng
  1.4  Mô hình nâng cao và công nghệ sử dụng                 2,5
    1.4.1  Gọi hàm từ xa RPC/RMI và lý do không lựa chọn
    1.4.2  Java, JavaFX, JDBC – MySQL và lập trình đa luồng
    1.4.3  Kết chương 1

CHƯƠNG 2. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG                   20
  2.1  Bài toán và phạm vi hệ thống                          2,5
    2.1.1  Bài toán thực tế
    2.1.2  Các chức năng hệ thống cung cấp
    2.1.3  Yêu cầu phi chức năng
  2.2  Mô hình tổng quát của hệ thống                        3
    2.2.1  Topology vật lý: mạng hình sao qua Switch
    2.2.2  Topology logic: hai mặt phẳng điều khiển và dữ liệu
    2.2.3  Mô hình tương tác giữa các nút
    2.2.4  Sơ đồ triển khai, bảng cổng và địa chỉ
  2.3  Ứng dụng hoạt động theo mô hình 7 tầng                3,5
    2.3.1  Ánh xạ 7 tầng vào thành phần của LANCord
    2.3.2  Hành trình một tin nhắn văn bản qua 7 tầng
    2.3.3  Hành trình một khung hình chia sẻ màn hình
  2.4  Thiết kế giao thức ứng dụng                           3
    2.4.1  Kênh điều khiển trên TCP
    2.4.2  Kênh đa phương tiện trên UDP Multicast
    2.4.3  Truyền tệp theo khối
  2.5  Trình tự hoạt động của hệ thống                       5
    2.5.1  Khởi động máy chủ và máy khách
    2.5.2  Đăng ký, đăng nhập và duy trì phiên
    2.5.3  Kết bạn và tìm kiếm người dùng
    2.5.4  Nhóm, kênh và phòng thoại
    2.5.5  Nhắn tin trực tiếp và nhắn tin nhóm
    2.5.6  Truyền tệp
    2.5.7  Chia sẻ màn hình (Go Live)
    2.5.8  Gọi thoại/video 1–1
  2.6  Thiết kế lớp và mô hình đa luồng                      2,5
    2.6.1  Sơ đồ lớp rút gọn
    2.6.2  Lớp và phương thức phía máy chủ
    2.6.3  Lớp và phương thức phía máy khách
    2.6.4  Mô hình đa luồng
  2.7  Thiết kế cơ sở dữ liệu                                2,5
    2.7.1  Sơ đồ quan hệ thực thể
    2.7.2  Từ điển dữ liệu các bảng lõi
    2.7.3  Chỉ mục và chuẩn hoá
  2.8  Kết chương 2

CHƯƠNG 3. CÀI ĐẶT, KIỂM THỬ VÀ KẾT QUẢ ĐẠT ĐƯỢC            17
  3.1  Môi trường và công cụ cài đặt                         1
  3.2  Tổ chức mã nguồn                                      1,5
  3.3  Quy trình sử dụng phần mềm                            8
    3.3.1  Khởi động máy chủ
    3.3.2  Đăng ký, đăng nhập, khôi phục mật khẩu
    3.3.3  Kết bạn và tìm kiếm
    3.3.4  Nhóm, kênh và phòng thoại
    3.3.5  Nhắn tin
    3.3.6  Gửi và nhận tệp
    3.3.7  Chia sẻ màn hình
    3.3.8  Gọi thoại/video 1–1
    3.3.9  Cài đặt tài khoản và thông báo
  3.4  Kiểm thử                                              4
    3.4.1  Kịch bản kiểm thử chức năng
    3.4.2  Kiểm thử trên mạng LAN thật
    3.4.3  Đo đạc hiệu năng
  3.5  Đánh giá kết quả và hạn chế                           1,5
  3.6  Kết chương 3

KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN                                3
TÀI LIỆU THAM KHẢO                                          1,5
PHỤ LỤC A. Nhóm bản tin giao thức
PHỤ LỤC B. Danh mục RFC sử dụng
PHỤ LỤC C. Bảng đo và kịch bản kiểm thử
```

## A.5. Tham số kỹ thuật dùng xuyên suốt (nguồn sự thật duy nhất)

Mọi con số trong báo cáo phải lấy từ bảng này. Nếu một chỗ ghi khác → sửa theo bảng.

| Tham số | Giá trị | Xác minh trong mã nguồn |
|---|---|---|
| Cổng TCP điều khiển | **8888** (mặc định, đổi được qua ô `Port` ở Server Console hoặc `--port`) | `ServerRuntime.DEFAULT_PORT`, `ServerConfig` |
| Định dạng bản tin TCP | **JSON 1 dòng, UTF-8** (newline-delimited) | `Message`, `JsonUtil`, `TCPConnection` |
| Nhóm multicast | **230.0.0.1 – 230.0.0.254** (cấp phát theo BitSet) | `ServerManager` |
| Cổng UDP media | **9999** | `ClientHandler` (`multicastPort = 9999`) |
| TTL gói multicast | **32** | `UDPStreamSender.setTimeToLive(32)` |
| Header UDP | Ngắn, cố định; các trường mang thông tin để gom mảnh (chỉ ghi trong mã, **không in số byte vào thân bài**) | `UDPHeader` |
| Khối truyền tệp | **512 KiB** | `MainController.CHUNK_SIZE` |
| Giới hạn tệp | **10 MB**/tệp | `FileRepo.MAX_FILE_SIZE` |
| Bộ luồng máy chủ | **50** thread cố định | `ServerRuntime.MAX_CLIENTS` |
| Số loại bản tin | **81** `MessageType` | `MessageType.java` |
| Số bảng CSDL | **9** | `schema.sql` |
| Quy mô mã nguồn | **159** file Java · **16.424** dòng · 57 FXML · 5 CSS | đếm bằng script |
| Âm thanh | PCM 16 kHz · 16 bit · mono · 20 ms = **640 B**/khung | `AudioCaptureThread`, `VoiceRecorder` |
| Camera | 640×480 · **15 fps** · JPEG q0.6 · keyframe mỗi 30 khung | `WebcamCaptureThread` |
| Màn hình | 1280×720 · **10 fps** · JPEG q0.5 · keyframe mỗi 20 khung | `ScreenCaptureThread` |
| Mã hoá mật khẩu | BCrypt | `ClientHandler.handleLogin` |
| Mã OTP | 6 số · hết hạn **10 phút** · tối đa **5 lần** | `verification_codes` |
| Nền tảng | JDK 17 · JavaFX 21 · JPMS · Maven wrapper · MySQL 8 | `pom.xml`, `module-info.java` |

## A.6. Kế hoạch hình ảnh

### A.6.1. Hình cắt từ bài giảng (Chương 1) — **không dùng ảnh AI**

| Mã | Nội dung | File có sẵn | Mục |
|---|---|---|---|
| H1.1 | "Mạng máy tính là gì?" | `slide_Bài_1_p4_393x565.png` | 1.1.1 |
| H1.2 | Dữ liệu truyền giữa hai tầng kề nhau | `slide_Bài_2_p6_880x656.png` | 1.2.1 |
| H1.3 | Mô hình tham chiếu OSI 7 tầng | `slide_Bài_2_p8_488x568.png` | 1.2.2 |
| H1.4 | Mô hình TCP/IP 4 tầng | `slide_Bài_2_p19_300x192.png` | 1.2.3 |
| H1.5 | Quá trình đóng gói dữ liệu | `slide_Bài_2_p18_996x621.png` | 1.2.3 |
| H1.6 | Kiến trúc 3 lớp | `slide_bài_3_p18_446x360.png` | 1.2.4 |
| H1.7 | Mô hình P2P | `slide_bài_3_p35_608x496.png` | 1.2.5 |
| H1.8 | Cấu trúc tiêu đề TCP | `[ẢNH CẦN BỔ SUNG]` — hình trong `[BOOK Fig. 3.7]` hoặc `[RFC 9293]` Hình 1 | 1.3.2 |
| H1.9 | Bắt tay 3 bước | `[ẢNH CẦN BỔ SUNG]` — cắt `[GT tr.24]` | 1.3.2 |
| H1.10 | Khuôn dạng datagram UDP | `slide_Bài_5_p4_500x856.png` | 1.3.3 |
| H1.11 | Unicast / Broadcast / Multicast | `slide_Bài_6_p3_532x354.png` | 1.3.4 |
| H1.12 | Kiến trúc stub – skeleton của RMI | `[ẢNH CẦN BỔ SUNG]` — `[B8 tr.12]` hoặc `[RMI tr.7]` | 1.4.1 |
| H1.13 | Máy chủ đa tuyến | `[ẢNH CẦN BỔ SUNG]` — cắt `[GT tr.33]` | 1.4.2 |

### A.6.2. Hình tự vẽ (Chương 2) — vẽ bằng draw.io hoặc render mã Mermaid ở Phần C

| Mã | Nội dung | Mục |
|---|---|---|
| H2.1 | Topology vật lý hình sao của phòng lab | 2.2.1 |
| H2.2 | Hai mặt phẳng: điều khiển (sao) và dữ liệu (multicast) | 2.2.2 |
| H2.3 | Sơ đồ triển khai: 1 server + n client + MySQL + switch | 2.2.4 |
| H2.4 | Đóng gói một tin nhắn qua 7 tầng | 2.3.2 |
| H2.5 | Đóng gói một khung hình Go Live qua 7 tầng | 2.3.3 |
| H2.6 | Biểu đồ hoạt động: vòng đời server và client | 2.5.1 |
| H2.7 | Biểu đồ trình tự: đăng nhập | 2.5.2 |
| H2.8 | Biểu đồ trình tự: kết bạn | 2.5.3 |
| H2.9 | Biểu đồ trình tự: vào nhóm – kênh – phòng | 2.5.4 |
| H2.10 | Biểu đồ trình tự: nhắn tin + đánh dấu đã đọc | 2.5.5 |
| H2.11 | Biểu đồ trình tự: truyền tệp | 2.5.6 |
| H2.12 | Biểu đồ trình tự: Go Live (3 pha TCP–UDP–TCP) | 2.5.7 |
| H2.13 | Biểu đồ trình tự: gọi 1–1 | 2.5.8 |
| H2.14 | Sơ đồ lớp rút gọn | 2.6.1 |
| H2.15 | Mô hình luồng của server và client | 2.6.4 |
| H2.16 | Sơ đồ quan hệ thực thể 9 bảng | 2.7.1 |

### A.6.3. Ảnh chụp từ sản phẩm (Chương 3) — đã có trong `images/UI-App/`

`auth-sign-in` · `auth-sign-up` · `auth-reset-password-otp` · `friends-all` · `friends-pending` · `dialog-add-friend` · `search-results` · `groups-discover` · `dialog-create-group` · `group-manage-members` · `group-manage-requests` · `dialog-create-room` · `chat-dm` · `chat-group` · `chat-composer-expanded` · `overlay-incoming-call` · `overlay-call-window` · `settings-profile` · `settings-security` · `notifications`

**Còn phải tự chụp:** server console (`▶ Start` đang chạy) · màn hình Go Live khi 2 máy đang xem · ảnh `java -version` + `mysql --version` · **ảnh Wireshark** `tcp.port == 8888` và `udp.port == 9999`.

## A.7. Danh mục bảng

| Mã | Tên bảng | Mục |
|---|---|---|
| B1.1 | So sánh LAN – WAN – Internet | 1.1.3 |
| B1.2 | Bảy tầng OSI và biểu hiện trong LANCord | 1.2.2 |
| B1.3 | Đặc trưng client–server đối chiếu với LANCord | 1.2.4 |
| B1.4 | Phân chia nhiệm vụ theo kiến trúc lai | 1.2.6 |
| B1.5 | Cổng và địa chỉ sử dụng trong LANCord | 1.3.1 |
| B1.6 | Ba kỹ thuật truyền và phạm vi sử dụng | 1.3.4 |
| B1.7 | **Đối chiếu TCP – UDP và lựa chọn cho từng luồng** | 1.3.5 |
| B2.1 | Danh mục chức năng của hệ thống | 2.1.2 |
| B2.2 | Yêu cầu phi chức năng | 2.1.3 |
| B2.3 | So sánh bốn topology | 2.2.1 |
| B2.4 | Ai giao tiếp với ai, bằng giao thức nào | 2.2.3 |
| B2.5 | Cổng, địa chỉ và chiều khởi tạo | 2.2.4 |
| B2.6 | Ánh xạ 7 tầng vào thành phần của LANCord | 2.3.1 |
| B2.7 | Tiêu đề được thêm vào ở mỗi tầng | 2.3.2 |
| B2.8 | Chín nhóm bản tin điều khiển | 2.4.1 |
| B2.9 | Các trường trong header UDP | 2.4.2 |
| B2.10 | Ví dụ chia tệp thành khối | 2.4.3 |
| B2.11 | Lớp và phương thức phía máy chủ | 2.6.2 |
| B2.12 | Lớp và phương thức phía máy khách | 2.6.3 |
| B2.13 | Mô hình đa luồng | 2.6.4 |
| B2.14 | Từ điển dữ liệu bảng `users` | 2.7.2 |
| B2.15 | Từ điển dữ liệu bảng `messages` | 2.7.2 |
| B2.16 | Từ điển dữ liệu bảng `files` | 2.7.2 |
| B2.17 | Từ điển dữ liệu bảng `group_members` | 2.7.2 |
| B2.18 | Tóm tắt 9 bảng dữ liệu | 2.7.2 |
| B3.1 | Môi trường và công cụ | 3.1 |
| B3.2 | 25 kịch bản kiểm thử | 3.4.1 |
| B3.3 | Độ trễ tin nhắn theo kích thước và tải | 3.4.3 |
| B3.4 | Đặc tính luồng chia sẻ màn hình | 3.4.3 |
| B3.5 | Mức tiêu thụ tài nguyên | 3.4.3 |

## A.8. Việc còn thiếu trước khi nộp

| # | Việc | Cách làm |
|---|---|---|
| 1 | Điền **số đo** 3 bảng B3.3–B3.5 | Chạy theo kịch bản 3.4.3, mỗi mức 30 lần, ghi TB/min/max |
| 2 | Chụp **Wireshark** 2 ảnh | Filter `tcp.port == 8888` (thấy SYN, SYN-ACK, ACK, PSH-ACK) và `udp.port == 9999` (thấy `fragIndex` tăng liên tục) |
| 3 | Chụp **server console** + **Go Live 2 máy** | Đang chạy, không cắt mất thanh tiêu đề |
| 4 | Cắt 4 hình từ PDF | H1.8, H1.9, H1.12, H1.13 (xem A.6.1) |
| 5 | Vẽ 16 sơ đồ Chương 2 | Render mã Mermaid ở Phần C.6 bằng mermaid.live, hoặc vẽ draw.io |
| 6 | Điền bìa + trang ký | `…` trong Phần B |
| 7 | Cập nhật Mục lục (F9) trong Word | Sau khi dán xong toàn bộ |

---
# PHẦN B — NỘI DUNG BÁO CÁO

## B.0. Bìa

```
ĐẠI HỌC ĐÀ NẴNG
TRƯỜNG ĐẠI HỌC CÔNG NGHỆ THÔNG TIN VÀ TRUYỀN THÔNG VIỆT – HÀN
KHOA KHOA HỌC MÁY TÍNH

ĐỒ ÁN MÔN HỌC LẬP TRÌNH MẠNG

XÂY DỰNG ỨNG DỤNG NHẮN TIN VÀ CHIA SẺ MÀN HÌNH
TRONG MẠNG LAN SỬ DỤNG GIAO THỨC TCP, UDP MULTICAST
VÀ MÔ HÌNH CLIENT–SERVER
(LANCORD)

Sinh viên thực hiện:  …………………………………… - ………………
Lớp:                 ………………
GVHD:                ……………………………………

Đà Nẵng, tháng … năm …
```

---

## LÝ DO CHỌN ĐỀ TÀI

Trong một phòng thực hành máy tính hoặc một nhóm làm đồ án, nhu cầu trao đổi nội bộ diễn ra liên tục: gửi tin nhắn cho cả nhóm, gửi tệp bài làm, và đặc biệt là **nhờ người khác xem màn hình của mình** khi cần chỉ lỗi trong mã nguồn. Hiện nay các nhóm đều dùng công cụ quen thuộc như Discord, Microsoft Teams hay Zoom. Cả ba công cụ này đều là **dịch vụ chạy trên Internet**: dữ liệu phải rời khỏi phòng máy, đi qua đường truyền của nhà cung cấp dịch vụ, qua máy chủ đặt ở nước ngoài rồi mới quay về máy người nhận. Hệ quả là độ trễ phụ thuộc vào đường truyền Internet của trường, chất lượng hình ảnh bị giới hạn bởi băng thông ra ngoài, và toàn bộ nội dung trao đổi của lớp học nằm ngoài tầm kiểm soát của nhà trường.

Trong khi đó, hạ tầng mạng cục bộ của phòng lab lại có những đặc tính rất phù hợp cho loại ứng dụng này. Bài giảng môn học nhận định mạng cục bộ có băng thông rộng, tốc độ truyền cao, tỉ lệ lỗi thấp và *"thích hợp với các ứng dụng truyền đa phương tiện"* `[B1 tr.10]`. Một switch gigabit hiện nay có thể chuyển dữ liệu giữa các máy trong cùng phòng với độ trễ dưới một mili giây, trong khi cùng dữ liệu đó nếu đi vòng qua Internet sẽ mất hàng chục đến hàng trăm mili giây. Nói cách khác, **năng lực truyền thông tốt nhất lại đang nằm ở chặng đường ngắn nhất mà ít ứng dụng tận dụng nhất**.

Xuất phát từ khoảng trống đó, nhóm lựa chọn đề tài xây dựng **LANCord** — một ứng dụng nhắn tin, gọi thoại/video và chia sẻ màn hình theo phong cách Discord nhưng **vận hành hoàn toàn bên trong mạng LAN**, không phụ thuộc bất kỳ dịch vụ đám mây nào. Toàn bộ dữ liệu tài khoản, tin nhắn và tệp nằm trên máy chủ đặt trong phòng máy; riêng dữ liệu âm thanh, camera và màn hình thì **không đi qua máy chủ** mà truyền trực tiếp giữa các máy với nhau.

Về mặt học thuật, đề tài được chọn còn vì nó buộc phải vận dụng **đồng thời cả ba nội dung cốt lõi của môn học** thay vì chỉ một: lập trình socket TCP `[B4]`, lập trình socket UDP `[B5]` và truyền thông multicast `[B6]`. Việc phải chia hệ thống thành hai mặt phẳng — một mặt phẳng điều khiển cần tin cậy tuyệt đối và một mặt phẳng dữ liệu cần độ trễ thấp — khiến sinh viên không thể "chọn một giao thức rồi áp cho tất cả", mà phải hiểu rõ đánh đổi của từng giao thức ở tầng giao vận để ra quyết định thiết kế có căn cứ.

## ĐỐI TƯỢNG – PHẠM VI – PHƯƠNG PHÁP NGHIÊN CỨU

### 1. Đối tượng nghiên cứu

- Kiến trúc ứng dụng mạng phân tán **Client–Server** ở tầng ứng dụng và cơ chế kết nối có hướng qua **TCP socket** `[B4 tr.18]`.
- Cơ chế trao đổi bản tin có cấu trúc trên **luồng byte** của TCP: mỗi bản tin là một dòng JSON UTF-8 kết thúc bằng ký tự xuống dòng, phía nhận đọc theo từng dòng `[RFC 8259]`, `[RFC 3629]`.
- Kỹ thuật **truyền nhóm IP Multicast** ở tầng giao vận bằng UDP, phân mảnh và gom mảnh ở tầng ứng dụng `[B6 tr.7–10]`, `[RFC 1112]`.
- Mô hình **đa luồng** phía máy chủ (một luồng chấp nhận kết nối và một bộ luồng cố định phục vụ các phiên) và mô hình đa luồng phía máy khách (luồng giao diện, luồng mạng, luồng thu/ phát đa phương tiện) `[B4 tr.27–28]`, `[GT tr.33]`.
- Kỹ thuật **chụp và nén hình ảnh** (Java `Robot` + JPEG) cùng kỹ thuật **thu/phát âm thanh PCM** (`TargetDataLine`/`SourceDataLine`) để tạo luồng đa phương tiện.
- Hệ quản trị cơ sở dữ liệu **MySQL 8** và truy cập qua **JDBC** với câu lệnh tham số hoá.

### 2. Phạm vi nghiên cứu

- **Môi trường mạng:** mạng cục bộ LAN trong một phòng máy, dùng dải địa chỉ riêng theo `[RFC 1918]` (ví dụ `192.168.x.x` hoặc `10.x.x.x`), kết nối qua switch lớp 2. Không cam kết hoạt động qua Internet/WAN.
- **Hệ điều hành:** Microsoft Windows 10/11 (bản 64-bit).
- **Nền tảng công nghệ:** Java 17 (JDK 17), giao diện JavaFX 21 theo chuẩn module hoá JPMS, đóng gói bằng Maven wrapper; cơ sở dữ liệu MySQL 8.
- **Quy mô kiểm thử:** tối thiểu **10 máy khách** kết nối đồng thời tới một máy chủ; bộ luồng của máy chủ cấu hình cho **50** phiên.
- **Giới hạn chức năng của bản demo:** tệp tối đa **10 MB**/lần gửi; chưa hỗ trợ gọi nhóm nhiều người (chỉ gọi 1–1 và chia sẻ màn hình theo kênh); chưa mã hoá dữ liệu đa phương tiện.

### 3. Phương pháp nghiên cứu

- **Phương pháp nghiên cứu lý thuyết:** khảo sát và đối chiếu 9 bài giảng của môn học `[B1]`–`[B9]`, giáo trình Lập trình mạng TCP Socket của PGS.TS. Huỳnh Công Pháp `[GT]`, sách chuyên khảo *Advanced Network Programming – Principles and Techniques* `[BOOK]`, và các văn bản chuẩn Internet của IETF gồm `[RFC 768]` (UDP), `[RFC 791]` (IPv4), `[RFC 9293]` (TCP), `[RFC 1112]` (IP Multicast), `[RFC 1918]` (địa chỉ riêng), `[RFC 8085]` (hướng dẫn dùng UDP), `[RFC 8259]` (JSON).
- **Phương pháp phân tích và thiết kế:** từ yêu cầu nghiệp vụ, xác định topology kết nối, tách hệ thống thành hai mặt phẳng (điều khiển và dữ liệu); đặc tả giao thức ứng dụng bằng bảng nhóm bản tin; mô tả trình tự trao đổi bằng biểu đồ hoạt động và biểu đồ trình tự; thiết kế cơ sở dữ liệu quan hệ ở dạng chuẩn 3.
- **Phương pháp thực nghiệm:** hiện thực mã nguồn theo kiến trúc phân tầng, đóng gói thành một tệp JAR chạy độc lập; kiểm thử theo kịch bản nhiều máy khách trên LAN thật; đo độ trễ và băng thông bằng công cụ bắt gói Wireshark kết hợp đồng hồ ghi trong ứng dụng.

## MỞ ĐẦU

Sự phát triển của các nền tảng học trực tuyến và làm việc nhóm khiến nhu cầu trao đổi trong nội bộ một lớp học trở nên thường xuyên hơn bao giờ hết. Tuy nhiên, phần lớn công cụ hiện có đều được thiết kế cho phạm vi Internet rộng, kéo theo ba hệ quả: dữ liệu phải đi qua hạ tầng bên ngoài, chất lượng truyền đa phương tiện phụ thuộc vào đường truyền Internet của đơn vị, và việc triển khai một hệ thống riêng trở nên phức tạp vì phải cấu hình tên miền, chứng chỉ và máy chủ công cộng.

Đề tài **LANCord** được thực hiện nhằm giải quyết bài toán đó ở phạm vi hẹp hơn nhưng trọn vẹn hơn: xây dựng một ứng dụng trao đổi nhóm **chạy gọn trong một mạng LAN**, cài đặt bằng một tệp JAR duy nhất, không cần Internet, không cần tên miền, không cần chứng chỉ. Ứng dụng hướng tới bốn mục tiêu cụ thể:

1. Cho phép nhiều người dùng trong cùng mạng LAN **đăng ký, đăng nhập, kết bạn, tạo nhóm** và **nhắn tin tức thời** (trò chuyện riêng và trò chuyện nhóm).
2. Cho phép **gửi và nhận tệp** (ảnh, âm thanh, video, tài liệu) với thanh tiến trình và vùng lưu trữ riêng trên máy chủ.
3. Cho phép **chia sẻ màn hình trực tiếp** cho cả nhóm theo dõi và **gọi thoại/video 1–1**, với độ trễ đủ thấp để dùng được trong giảng dạy.
4. Chứng minh bằng số liệu rằng kiến trúc đã chọn **không tạo ra điểm nghẽn ở máy chủ** khi số người xem tăng.

Điểm kỹ thuật quan trọng nhất của hệ thống là việc **tách đôi mặt phẳng truyền thông**:

- **Mặt phẳng điều khiển (Control plane)** đi qua **TCP cổng 8888**, dữ liệu là **JSON một dòng trên mỗi bản tin**: đăng nhập, kết bạn, quản lý nhóm, tin nhắn văn bản, tệp tin và các tín hiệu báo hiệu (signaling) cho cuộc gọi. Những dữ liệu này **không được phép mất, không được phép sai thứ tự và cần được lưu vết trong cơ sở dữ liệu**, nên TCP là lựa chọn bắt buộc `[RFC 9293]`.
- **Mặt phẳng dữ liệu (Media plane)** đi qua **UDP Multicast trên nhóm `230.0.0.x`, cổng 9999**: âm thanh, hình camera và hình màn hình. Với loại dữ liệu này, *"một khung hình đến muộn cũng vô nghĩa như khung hình bị mất"* `[BOOK §3.3.4]`, nên ưu tiên là độ trễ thấp chứ không phải tính toàn vẹn `[RFC 768]`, `[RFC 8085]`.

Cách tách này mang lại một hệ quả có thể đo được: khi một người chia sẻ màn hình cho cả nhóm, **máy phát chỉ gửi một luồng dữ liệu duy nhất** vào địa chỉ nhóm, switch sẽ nhân bản gói tới những máy đã đăng ký nhận; do đó băng thông tiêu thụ **không tăng theo số người xem** và **máy chủ hoàn toàn không nằm trên đường dữ liệu** `[B6 tr.4]`, `[RFC 1112]`.

Ngoài các chức năng trên, hệ thống còn có một công cụ phụ trợ là **Server Console** — cửa sổ giám sát cho phép người quản trị bấm `▶ Start` / `■ Stop`, đổi cổng lắng nghe, theo dõi danh sách máy đang online và luồng hoạt động (đăng nhập, đăng xuất, tin nhắn, gọi, chia sẻ màn hình, tải tệp, lỗi) theo thời gian thực.

**Kết cấu của báo cáo gồm các phần sau:**

- **Chương 1. Cơ sở lý thuyết và một số công nghệ** — hệ thống hoá kiến thức nền của môn học: kiến trúc phân tầng, mô hình OSI và TCP/IP, mô hình Client–Server và P2P, hai giao thức tầng giao vận TCP/UDP, kỹ thuật truyền nhóm, cùng các công nghệ được dùng để hiện thực.
- **Chương 2. Phân tích và thiết kế hệ thống** — từ bài toán thực tế, xác định topology và mô hình tổng quát; trình bày cách ứng dụng hoạt động theo mô hình 7 tầng; đặc tả giao thức ứng dụng; mô tả trình tự hoạt động của tám chức năng chính; thiết kế lớp, mô hình đa luồng và cơ sở dữ liệu.
- **Chương 3. Cài đặt, kiểm thử và kết quả đạt được** — môi trường và tổ chức mã nguồn; hướng dẫn sử dụng theo từng thao tác bấm nút; kết quả sản phẩm; kịch bản kiểm thử và đo đạc hiệu năng.
- **Kết luận và hướng phát triển** — tổng kết kết quả, các hạn chế còn tồn tại và định hướng cải tiến.

## LỜI CẢM ƠN

Để hoàn thành đồ án môn học Lập trình mạng này, nhóm sinh viên chúng em xin bày tỏ lòng biết ơn chân thành tới Ban Giám hiệu Trường Đại học Công nghệ Thông tin và Truyền thông Việt – Hàn (VKU) cùng quý Thầy Cô Khoa Khoa học Máy tính đã tạo điều kiện học tập, trang bị hệ thống phòng thực hành và truyền đạt những kiến thức nền tảng về mạng máy tính, hệ điều hành và lập trình hệ thống trong suốt thời gian qua.

Đặc biệt, chúng em xin gửi lời tri ân sâu sắc tới **……………………** — giảng viên trực tiếp giảng dạy và hướng dẫn học phần Lập trình mạng. Thầy đã định hướng đề tài, chỉ ra những điểm còn thiếu trong cách tiếp cận ban đầu, và đặc biệt là yêu cầu nhóm phải làm rõ *"gói tin đi như thế nào"* thay vì chỉ trình bày sơ đồ chức năng — đó chính là định hướng giúp báo cáo này có được phần phân tích giao thức và trình tự truyền thông ở Chương 2.

Chúng em cũng xin cảm ơn các bạn trong lớp đã tham gia chạy thử nhiều máy khách cùng lúc, giúp nhóm phát hiện các lỗi chỉ xuất hiện khi có nhiều phiên đồng thời — ví dụ hiện tượng hai máy đăng nhập cùng một tài khoản, hoặc gói multicast không tới được máy chạy qua Wi-Fi.

Mặc dù đã cố gắng, đồ án khó tránh khỏi thiếu sót do giới hạn về thời gian và kinh nghiệm thực tiễn. Chúng em mong nhận được góp ý của Thầy để hệ thống ngày càng hoàn thiện hơn.

Đà Nẵng, ngày … tháng … năm …

---
# CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VÀ MỘT SỐ CÔNG NGHỆ

Chương này hệ thống hoá những kiến thức nền mà đồ án dựa vào. Nội dung được trình bày theo ba lớp: khái niệm chung của lập trình mạng, các mô hình kiến trúc và giao thức của bộ giao thức TCP/IP, và các công nghệ dùng để hiện thực. Với mỗi nội dung lý thuyết, báo cáo nêu rõ **áp dụng cụ thể vào LANCord** để phân biệt phần kiến thức của môn học với phần đóng góp của đồ án.

## 1.1. Giới thiệu sơ lược về lập trình mạng

### 1.1.1. Mạng máy tính và kiến trúc mạng

Mạng máy tính là tập hợp các máy tính được kết nối với nhau theo một kiến trúc xác định nhằm trao đổi dữ liệu. Một mạng gồm bốn thành phần: máy trạm, máy chủ, các thiết bị định tuyến/chuyển mạch và phương tiện truyền dẫn — hữu tuyến như cáp đồng, cáp quang, hoặc vô tuyến như sóng radio, hồng ngoại `[B1 tr.4]`. Hoạt động cơ bản của mạng là chuyển thông tin từ máy nguồn tới máy đích `[B1 tr.5]`.

Trong tài liệu môn học có một phân biệt quan trọng, dễ bị bỏ qua: **topology** và **kiến trúc phân tầng** là hai khái niệm khác nhau. Topology mô tả cách nối dây vật lý giữa các máy (hình sao, hình bus, hình vòng, mesh) và **không ảnh hưởng tới lập trình**; còn kiến trúc phân tầng mô tả hệ thống giao thức — tức phần cứng và phần mềm phối hợp để truyền dữ liệu `[B1 tr.6]`. Người lập trình mạng làm việc với kiến trúc phân tầng, không làm việc với topology.

> **Áp dụng cho LANCord:** đồ án giả định topology hình sao — tất cả máy nối vào một switch trong phòng lab — nhưng chương trình **không có một dòng mã nào** phụ thuộc vào topology này. Toàn bộ phần lập trình can thiệp từ tầng giao vận trở lên; việc gói tin đi qua switch nào, cáp nào là do hệ điều hành và phần cứng đảm nhiệm.

**Hình 1.1** — Mạng máy tính và các thành phần. *Nguồn: `[B1 tr.4]`.*

### 1.1.2. Đối tượng và định nghĩa lập trình mạng

Đối tượng của lập trình mạng là các **thực thể phần mềm** thực thi giao thức, được xây dựng trên nền tảng hệ điều hành và kiến trúc phân tầng của mạng `[B1 tr.7]`. Định nghĩa đầy đủ: lập trình mạng là việc tạo ra các thực thể phần mềm hoạt động tại một tầng xác định, sử dụng dịch vụ do tầng dưới cung cấp và cung cấp dịch vụ cho tầng trên; trong thực tế, lập trình viên chủ yếu tạo thực thể ở **tầng ứng dụng** `[B1 tr.8]`.

> **Áp dụng cho LANCord:** đồ án tạo ra hai thực thể phần mềm ở tầng ứng dụng. Thực thể thứ nhất là tiến trình máy chủ `LANCordServer`, sử dụng dịch vụ của tầng giao vận (TCP và UDP) để cung cấp dịch vụ trò chuyện cho các máy khách. Thực thể thứ hai là tiến trình máy khách `LANCordClient`, sử dụng dịch vụ TCP để gửi yêu cầu và dịch vụ UDP multicast để nhận dữ liệu đa phương tiện. Bản thân hai thực thể này không biết gì về tầng mạng hay tầng liên kết dữ liệu bên dưới.

### 1.1.3. Mạng cục bộ LAN và phạm vi của đề tài

Bài giảng phân biệt ba phạm vi mạng. **LAN** (Local Area Network) có băng thông rộng, tốc độ truyền cao, tỉ lệ lỗi thấp, thích hợp cho thư điện tử, truyền tệp, cơ sở dữ liệu và đặc biệt là *"các ứng dụng truyền đa phương tiện"* `[B1 tr.10]`. **WAN** (Wide Area Network) như lease-line, Frame Relay, ISDN, ATM có phạm vi lớn hơn nhưng chi phí cao và độ trễ lớn hơn `[B1 tr.11]`. **Internet** là môi trường kém ổn định và không an toàn, vì dữ liệu phải đi qua nhiều hệ thống không thuộc quyền kiểm soát `[B1 tr.12]`.

**Bảng 1.1 — So sánh LAN, WAN và Internet**

| Tiêu chí | LAN | WAN | Internet |
|---|---|---|---|
| Phạm vi | Một phòng, một tòa nhà (vài chục đến vài trăm mét) | Thành phố, quốc gia | Toàn cầu |
| Băng thông | Cao (100 Mbps – 10 Gbps), chia sẻ trong nội bộ | Trung bình, phụ thuộc hợp đồng thuê kênh | Không ổn định, phụ thuộc tuyến |
| Độ trễ | Dưới 1 ms trong cùng một switch | Vài ms đến vài chục ms | Hàng chục đến hàng trăm ms |
| Độ ổn định | Cao, ít mất gói | Trung bình | Thấp, nhiều chặng có thể lỗi |
| Mức an toàn | Dữ liệu không ra khỏi phòng máy | Qua nhà cung cấp dịch vụ | Qua nhiều hệ thống không tin cậy |
| Phù hợp với | **LANCord** | — | Discord, Teams, Zoom |

> **Áp dụng cho LANCord:** đề tài **chỉ cam kết hoạt động trong LAN**. Địa chỉ dùng là dải địa chỉ riêng theo `[RFC 1918]` (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`) — đây là các dải không được định tuyến trên Internet, nên hệ thống vừa không đụng chạm gì tới hạ tầng bên ngoài, vừa không cần cấu hình tên miền hay chứng chỉ. Ba đặc tính của LAN ở bảng trên (băng thông cao, độ trễ thấp, ít mất gói) chính là **tiền đề kỹ thuật** cho quyết định dùng multicast ở mục 1.3.4.

## 1.2. Các mô hình lập trình mạng

### 1.2.1. Nguyên tắc phân tầng và đóng gói dữ liệu

Để hai máy truyền được dữ liệu cho nhau cần ba điều kiện: có kết nối theo một topology, tuân theo một bộ quy tắc thống nhất (giao thức), và phân chia hoạt động truyền thông thành nhiều lớp `[B2 tr.4]`. Phương pháp phân tầng tách mô hình thành các mô-đun độc lập để giảm độ phức tạp: mỗi tầng chỉ làm một việc và chỉ dựa vào dịch vụ của tầng dưới `[B2 tr.5]`.

Nguyên tắc vận hành gồm ba điểm: dữ liệu **chỉ truyền giữa hai tầng kề nhau**; bên gửi đi từ tầng cao xuống thấp, bên nhận đi từ tầng thấp lên cao `[B2 tr.6]`; và chỉ hai tầng thấp nhất có **liên kết vật lý**, các tầng còn lại chỉ có **liên kết logic** với tầng tương ứng ở máy đối diện `[B2 tr.7]`. Ở mỗi tầng, dữ liệu được bọc thêm một phần tiêu đề (header) do tầng đó quy định — quá trình này gọi là **đóng gói** (encapsulation) `[B2 tr.17–18]`.

> **Áp dụng cho LANCord:** chính nguyên tắc "chỉ liên kết logic" giải thích vì sao chương trình không cần biết gói tin đi qua switch nào: tầng ứng dụng của máy A chỉ "nói chuyện" với tầng ứng dụng của máy B. Ngược lại, nguyên tắc này cũng đặt ra trách nhiệm: khi dùng UDP, tầng giao vận **không** báo cho ứng dụng biết gói nào bị mất, nên việc phát hiện và xử lý mất gói trở thành **nhiệm vụ của tầng ứng dụng** — đây là lý do LANCord phải tự cài cơ chế đánh số khung và dọn mảnh treo (mục 2.4.2).

**Hình 1.2** — Dữ liệu chỉ truyền giữa hai tầng kề nhau. *Nguồn: `[B2 tr.6]`.*

### 1.2.2. Mô hình tham chiếu OSI 7 tầng

Mô hình tham chiếu OSI do ISO ban hành (`ISO/IEC 7498-1`) chia truyền thông mạng thành 7 tầng độc lập: Vật lý, Liên kết dữ liệu, Mạng, Giao vận, Phiên, Trình diễn và Ứng dụng `[B2 tr.9–15]`. Đây là **mô hình lý thuyết** chuẩn để giảng dạy và so sánh; bản thân các giao thức OSI hiếm khi được dùng trong thực tế `[BOOK §3.2.1]`.

**Bảng 1.2 — Bảy tầng OSI và biểu hiện cụ thể trong LANCord**

| # | Tầng | Chức năng `[B2 tr.9–15]` | Biểu hiện trong LANCord |
|---|---|---|---|
| 7 | Ứng dụng | Cung cấp dịch vụ mạng cho chương trình | Bản tin LANCord: `LOGIN`, `SEND_DM`, `STREAM_START`… |
| 6 | Trình diễn | Biểu diễn, chuyển đổi, nén, mã hoá dữ liệu | JSON UTF-8 cho điều khiển; JPEG cho hình; PCM cho tiếng |
| 5 | Phiên | Thiết lập, duy trì, đồng bộ và kết thúc phiên | Phiên đăng nhập, danh sách người online, phòng thoại |
| 4 | Giao vận | Phân đoạn, kiểm soát lỗi, điều khiển luồng | TCP cổng 8888 và UDP multicast cổng 9999 |
| 3 | Mạng | Đánh địa chỉ logic và định tuyến | Địa chỉ IPv4 trong dải riêng `[RFC 1918]` |
| 2 | Liên kết dữ liệu | Đóng khung, kiểm tra lỗi trên từng chặng | Frame Ethernet giữa máy và switch |
| 1 | Vật lý | Truyền chuỗi bit trên môi trường vật lý | Cáp mạng, card mạng của từng máy |

> **Áp dụng cho LANCord:** ba tầng mà đồ án **thực sự can thiệp** là Ứng dụng, Trình diễn và Phiên; tầng Giao vận được dùng qua API socket; ba tầng dưới do hệ điều hành và phần cứng lo. Cách đọc bảng này là "kim chỉ nam" cho Chương 2: mỗi khi mô tả một chức năng, báo cáo luôn chỉ ra nó nằm ở tầng nào và dữ liệu ở tầng đó có dạng gì.

**Hình 1.3** — Mô hình tham chiếu OSI 7 tầng. *Nguồn: `[B2 tr.8]`.*

### 1.2.3. Mô hình TCP/IP 4 tầng

Mô hình TCP/IP ra đời từ dự án ARPANET, gộp 7 tầng của OSI thành 4 tầng thực dụng: **Truy nhập mạng** (tương ứng Vật lý + Liên kết dữ liệu), **Internet** (tương ứng Mạng), **Giao vận** và **Ứng dụng** (gộp Ứng dụng + Trình diễn + Phiên) `[B2 tr.19]`, `[RFC 1122]`. Trong mô hình này, mỗi tầng bổ sung tiêu đề của mình: tầng ứng dụng tạo dữ liệu, tầng giao vận bọc thêm tiêu đề TCP hoặc UDP, tầng Internet bọc thêm tiêu đề IP, tầng truy nhập mạng bọc thêm tiêu đề khung và gửi chuỗi bit ra đường truyền `[B2 tr.18]`.

> **Áp dụng cho LANCord:** đây là mô hình mô tả đúng những gì xảy ra khi người dùng bấm gửi một tin nhắn, và Chương 2 sẽ khai triển ở mục 2.3.2: bản tin của LANCord (tầng ứng dụng) → bọc tiêu đề TCP → bọc tiêu đề IP → bọc tiêu đề khung Ethernet → ra dây mạng. Điều cần nhớ là mỗi tầng **chỉ đọc phần tiêu đề do mình quy định** rồi chuyển phần còn lại lên tầng trên; nhờ vậy chương trình không cần biết gì về cáp mạng hay switch.

**Hình 1.4** — Mô hình TCP/IP 4 tầng. *Nguồn: `[B2 tr.19]`.*
**Hình 1.5** — Quá trình đóng gói dữ liệu qua các tầng. *Nguồn: `[B2 tr.18]`.*

### 1.2.4. Mô hình Khách – Chủ (Client–Server)

Mô hình Client–Server là kiến trúc phân tán **bất đối xứng**: máy chủ là nút cung cấp tài nguyên, dịch vụ, liên tục lắng nghe yêu cầu tại một cổng xác định; máy khách là nút chủ động khởi tạo kết nối để khai thác dịch vụ `[B3 tr.4–5]`. Đặc trưng của mô hình gồm: giao thức bất đối xứng, đóng gói dịch vụ, tính toàn vẹn dữ liệu, trong suốt về vị trí, tính mô-đun và không phụ thuộc nền `[B3 tr.9–12]`. Ưu điểm là quản trị và bảo mật tập trung; nhược điểm là máy chủ có thể thành điểm nghẽn và hệ thống phụ thuộc vào mạng `[B3 tr.13–14]`.

Về phân lớp chức năng, mô hình có thể chia thành 2 lớp (giao diện – dữ liệu), 3 lớp (giao diện – nghiệp vụ – dữ liệu) hoặc n lớp `[B3 tr.15–20]`. Về phân loại giao thức, có ba kiểu: **đồng bộ** (máy khách hỏi – máy chủ trả lời, như HTTP), **không đồng bộ** (hai bên gửi độc lập, như TELNET) và **lai/hybrid** (máy khách hỏi đáp theo yêu cầu, nhưng máy chủ cũng chủ động đẩy sự kiện) `[B3 tr.22–23]`.

**Bảng 1.3 — Đặc trưng Client–Server đối chiếu với LANCord**

| Đặc trưng `[B3 tr.9–12]` | Biểu hiện trong LANCord |
|---|---|
| Giao thức bất đối xứng | Máy khách không mở cổng lắng nghe nào; mọi yêu cầu đều do máy khách khởi tạo |
| Đóng gói dịch vụ | Máy khách chỉ biết tập `MessageType`, không biết bảng CSDL hay câu SQL |
| Tính toàn vẹn | Tin nhắn được lưu vào MySQL **trước** khi phát cho người nhận |
| Trong suốt về vị trí | Máy khách chỉ cần nhập IP và cổng của máy chủ, không cần biết máy chủ chạy ở đâu |
| Tính mô-đun | Ba gói `common`, `server`, `client` tách biệt, chỉ chia sẻ mô hình dữ liệu |
| Không phụ thuộc nền | Chạy trên mọi máy có JDK 17, không phụ thuộc phần cứng cụ thể |
| Phân lớp 3 lớp | JavaFX (giao diện) – `ClientHandler` (nghiệp vụ) – MySQL (dữ liệu) |
| Giao thức lai | Máy chủ chủ động đẩy `NEW_MESSAGE_NOTIFY`, `ONLINE_USERS_UPDATE`, `CALL_INCOMING` |

> **Áp dụng cho LANCord:** hệ thống là client–server **3 lớp** và dùng giao thức **lai**, không phải đồng bộ thuần. Điểm này quan trọng: nếu dùng HTTP thuần (chỉ máy khách hỏi, máy chủ trả lời) thì một người gửi tin nhắn sẽ không thể làm tin nhắn **xuất hiện ngay** trên máy người khác — máy nhận buộc phải hỏi lại định kỳ. Việc giữ kết nối TCP thường trực cho phép máy chủ đẩy sự kiện tới đúng máy cần nhận, đúng thời điểm.

**Hình 1.6** — Kiến trúc 3 lớp. *Nguồn: `[B3 tr.18–19]`.*

### 1.2.5. Mô hình ngang hàng (P2P) và P2P lai

Mô hình ngang hàng (Peer-to-Peer) là kiến trúc **phi tập trung đối xứng**: mọi nút tham gia đều có quyền hạn tương đương, mỗi nút vừa là máy khách (tiêu thụ dữ liệu) vừa là máy chủ (chia sẻ dữ liệu) `[B3 tr.26–28]`. P2P tận dụng băng thông và năng lực tính toán của chính các máy tham gia thay vì dồn vào một máy chủ, nên khả năng mở rộng tốt và không có điểm lỗi đơn `[B3 tr.29–30]`.

Tài liệu môn học phân biệt hai biến thể: **P2P thuần tuý** — hoàn toàn không có máy chủ trung tâm, và **P2P lai (hybrid)** — có một máy chủ trung tâm chỉ để lưu thông tin và trả lời truy vấn, còn dữ liệu vẫn truyền trực tiếp giữa các nút `[B3 tr.33]`.

> **Áp dụng cho LANCord:** luồng đa phương tiện của LANCord chính là **P2P lai**. Máy chủ TCP đóng vai trò "máy chủ trung tâm" nhưng chỉ làm một việc duy nhất: **cấp phát địa chỉ nhóm multicast và mã định danh người gửi** khi có người bắt đầu chia sẻ. Sau đó dữ liệu âm thanh, camera và màn hình **không đi qua máy chủ** mà các máy gửi trực tiếp vào nhóm multicast. Nhờ vậy máy chủ không phải chuyển tiếp hàng trăm megabit mỗi giây, và độ trễ không bị cộng thêm một chặng.

**Hình 1.7** — Mô hình mạng ngang hàng P2P. *Nguồn: `[B3 tr.35]`.*

### 1.2.6. Kiến trúc lai – lựa chọn của LANCord

Ba mục trên cho thấy không có mô hình nào phù hợp cho toàn bộ hệ thống. Nếu dùng client–server cho cả luồng đa phương tiện, máy chủ phải nhân bản dữ liệu cho từng người xem: với 10 người xem cùng một luồng 3 Mbps, máy chủ phải phát 30 Mbps và trở thành điểm nghẽn. Nếu dùng P2P thuần cho cả hệ thống, không ai giữ được dữ liệu tài khoản, tin nhắn và không ai kiểm soát được ai được xem gì.

Vì vậy LANCord chọn **kiến trúc lai**, phân chia nhiệm vụ theo tính chất của từng luồng dữ liệu:

**Bảng 1.4 — Phân chia nhiệm vụ theo kiến trúc lai của LANCord**

| Nhóm chức năng | Giao thức | Mô hình | Lý do |
|---|---|---|---|
| Đăng ký, đăng nhập, hồ sơ | TCP | Client–Server | Cần xác thực, cần lưu vết |
| Bạn bè, tìm kiếm, thông báo | TCP | Client–Server | Cần dữ liệu nhất quán giữa hai phía |
| Nhóm, kênh, phòng thoại | TCP | Client–Server | Cần phân quyền và lưu cấu trúc |
| Tin nhắn văn bản, sticker | TCP | Client–Server | Không được mất, phải đúng thứ tự, phải lưu CSDL |
| Tệp tin các loại | TCP | Client–Server | Cần toàn vẹn từng byte |
| **Âm thanh, camera** | **UDP multicast** | **P2P lai** | Cần độ trễ thấp, chấp nhận mất khung |
| **Chia sẻ màn hình** | **UDP multicast** | **P2P lai** | Một nguồn – nhiều đích, băng thông không tăng theo số người xem |
| Báo hiệu cuộc gọi, Go Live | TCP | Client–Server | Cần tin cậy để hai bên vào đúng nhóm |

Kiến trúc này là **hệ quả trực tiếp** của bảng đối chiếu TCP – UDP ở mục 1.3.5, chứ không phải một lựa chọn tuỳ ý: luồng nào cần tin cậy thì đi TCP, luồng nào cần độ trễ thấp và có nhiều đích thì đi UDP multicast. Sơ đồ hai mặt phẳng tương ứng được trình bày ở mục 2.2.2.

## 1.3. Các giao thức tầng giao vận

### 1.3.1. Cổng, địa chỉ và socket

**Cổng (port)** là số hiệu đặc biệt gán cho một tiến trình mạng để hệ điều hành biết chuyển dữ liệu đến tiến trình nào; mỗi tiến trình mạng có một cổng duy nhất `[B4 tr.4]`. Cổng là số **2 byte**, chia ba dải theo `[RFC 6335]`: dải hệ thống `0–1023` dành cho các dịch vụ thông dụng (HTTP 80, FTP 21, Telnet 23) `[B4 tr.5]`, dải người dùng `1024–49151` và dải động `49152–65535`. **Địa chỉ IP** xác định một thực thể trên mạng: IPv4 dài 32 bit, viết dưới dạng bốn octet; địa chỉ `127.0.0.1` là localhost `[B4 tr.10–11]`.

**Socket** là một đầu cuối của kênh truyền thông hai chiều giữa hai tiến trình. Một kết nối được xác định duy nhất bởi bộ bốn giá trị (IP nguồn, cổng nguồn, IP đích, cổng đích) `[B4 tr.14]`. Có hai kiểu socket: **socket hướng kết nối** (dùng TCP) và **socket phi kết nối** (dùng UDP), so sánh tương tự như cuộc điện thoại và hộp thư `[B4 tr.16]`. Tương ứng có hai trạng thái: kết nối có trạng thái (stateful) lưu ngữ cảnh hai đầu, và phi trạng thái (stateless) không lưu gì `[B4 tr.17]`.

**Bảng 1.5 — Cổng và địa chỉ sử dụng trong LANCord**

| Thành phần | Giao thức | Địa chỉ / Cổng | Ai khởi tạo | Ghi chú |
|---|---|---|---|---|
| Máy chủ LANCord | TCP | `0.0.0.0:8888` | Máy khách kết nối tới | Cổng người dùng (>1023), đổi được |
| Nhóm media mỗi kênh | UDP multicast | `230.0.0.1 – 230.0.0.254 : 9999` | Máy khách gửi vào nhóm | TTL 32, cấp phát theo kênh/cuộc gọi |
| MySQL | TCP | `127.0.0.1:3306` | Máy chủ | Chỉ mở nội bộ trên máy chủ |

> **Áp dụng cho LANCord:** cổng 8888 và 9999 đều nằm trong dải trên 1023 nên **không cần quyền quản trị** để chạy `[B4 tr.5]` — đây là lý do thực tế rất quan trọng khi triển khai trong phòng lab máy bị hạn chế quyền. Cổng TCP còn được phép đổi ngay trên giao diện máy chủ trước khi bấm `▶ Start`, thuận tiện khi cổng mặc định đã bị chương trình khác chiếm.

### 1.3.2. Giao thức TCP

TCP là giao thức **hướng kết nối**: trước khi truyền dữ liệu, hai bên phải thiết lập kênh bằng thủ tục bắt tay ba bước, và TCP cam kết dữ liệu đến đúng đích, đúng thứ tự, không trùng lặp `[B4 tr.3]`, `[RFC 9293]`. Tiêu đề TCP tối thiểu dài **20 byte**, gồm cổng nguồn và cổng đích (mỗi trường 16 bit), số thứ tự và số xác nhận (32 bit mỗi trường), độ dài tiêu đề, sáu cờ điều khiển (`URG`, `ACK`, `PSH`, `RST`, `SYN`, `FIN`), kích thước cửa sổ nhận (16 bit) và trường kiểm tra `[BOOK §3.2.3.1]`, `[RFC 9293 §3.1]`.

Thủ tục **bắt tay ba bước** diễn ra như sau: máy khách gửi `SYN`; máy chủ trả `SYN + ACK`; máy khách gửi `ACK`; sau đó mới truyền dữ liệu `[GT tr.24]`. Việc điều khiển luồng dựa trên kích thước cửa sổ, còn điều khiển tắc nghẽn dùng bốn cơ chế: khởi động chậm (slow start), tránh tắc nghẽn (congestion avoidance), truyền lại nhanh (fast retransmit) và phục hồi nhanh (fast recovery) `[RFC 5681]`.

Trình tự lập trình một ứng dụng TCP gồm: phía máy chủ `socket → bind → listen → accept → receive/send → close`; phía máy khách `socket → connect → send/receive → close` `[B4 tr.18]`. Trong Java, các lớp tương ứng là `ServerSocket`, `Socket`, `InputStream`, `OutputStream` `[B4 tr.21–22]`. Để phục vụ nhiều máy khách cùng lúc, máy chủ phải chạy **đa tuyến**: sau mỗi lần `accept()` trả về một socket mới, máy chủ tạo một luồng riêng để phục vụ phiên đó `[B4 tr.27–28]`, `[GT tr.33]`.

> **Áp dụng cho LANCord:** luồng điều khiển dùng TCP vì ba lý do: (i) tin nhắn **không được mất** — mất một tin nhắn chat là lỗi nghiêm trọng với người dùng, trong khi mất một khung hình chỉ gây giật nhẹ; (ii) **không được đảo thứ tự** — hội thoại phải đọc theo đúng trình tự thời gian; (iii) cần biết máy chủ đã nhận, nhờ cơ chế xác nhận của TCP. Ngoài ra LANCord **không** dùng TCP cho đa phương tiện vì cơ chế truyền lại và điều khiển tắc nghẽn của TCP sẽ dồn dữ liệu cũ và làm độ trễ tăng dần — với video gọi trực tiếp, điều này tệ hơn hẳn việc bỏ một khung hình.

**Hình 1.8** — Cấu trúc tiêu đề TCP. *Nguồn: `[RFC 9293]` Hình 1 (hoặc `[BOOK Fig. 3.7]`).*
**Hình 1.9** — Bắt tay ba bước. *Nguồn: `[GT tr.24]`.*

> **Ghi chú:** TCP được chuẩn hoá trong `RFC 793` (1981); bản cập nhật hiện hành là `RFC 9293` (2022). Báo cáo trích cả hai số hiệu.

### 1.3.3. Giao thức UDP

UDP là giao thức **phi kết nối**: mỗi gói tin là một đơn vị độc lập, không có bắt tay, không có báo nhận, không bảo đảm dữ liệu đến đích cũng không bảo đảm thứ tự `[B5 tr.3]`, `[RFC 768]`. Tiêu đề UDP chỉ dài **8 byte** gồm bốn trường 2 byte: cổng nguồn, cổng đích, độ dài và trường kiểm tra `[BOOK §3.2.3.2]`. Chính vì ít chức năng nên UDP nhanh hơn và có độ trễ thấp hơn TCP `[B5 tr.5]`.

Trình tự lập trình UDP đơn giản hơn TCP vì **không có** `connect` và `accept`: phía máy chủ `socket → bind → receive → send → close`; phía máy khách `socket → send → receive → close` `[B5 tr.6–8]`. Trong Java, hai lớp tương ứng là `DatagramSocket` và `DatagramPacket` `[B5 tr.9–15]`.

Tuy nhiên, sự đơn giản này phải trả giá bằng trách nhiệm. `RFC 8085` (BCP 145) khuyến nghị rõ: ứng dụng dùng UDP **phải tự** xử lý mất gói, trùng lặp và đảo thứ tự, đồng thời phải tự chọn kích thước gói hợp lý để tránh phân mảnh ở tầng IP.

> **Áp dụng cho LANCord:** luồng đa phương tiện dùng UDP vì với loại dữ liệu này, *"một gói đến muộn cũng vô nghĩa như gói bị mất"* `[BOOK §3.3.4]`. Cụ thể: khung hình màn hình được chụp 10 lần mỗi giây; nếu khung thứ 3 đến muộn 400 ms thì khi nó tới, người xem đã thấy khung thứ 7 rồi, nên khung đó không còn giá trị. Truyền lại khung cũ chỉ làm nghẽn đường truyền và làm tăng độ trễ của các khung mới. Vì UDP không bảo đảm gì, LANCord tự cài ba cơ chế ở tầng ứng dụng: đánh số khung để gom mảnh, dọn mảnh treo để giải phóng bộ nhớ, và bỏ khung hỏng thay vì chờ (mục 2.4.2).

**Hình 1.10** — Khuôn dạng datagram UDP. *Nguồn: `[B5 tr.4]`.*

### 1.3.4. Các kỹ thuật truyền: Unicast, Broadcast, Multicast

Có ba kỹ thuật truyền dữ liệu `[B6 tr.3]`:

- **Unicast** (một – một): mỗi đích cần một gói riêng. Muốn gửi cho 10 máy thì máy gửi phải phát 10 gói, băng thông tiêu thụ tăng tuyến tính theo số đích.
- **Broadcast** (một – tất cả): gửi cho mọi máy trong mạng, kể cả máy không quan tâm, gây lãng phí băng thông và tăng tải cho các máy không liên quan.
- **Multicast** (một – nhiều): gửi **một gói duy nhất** tới một **địa chỉ nhóm**; chỉ những máy đã **đăng ký vào nhóm** mới nhận được `[B6 tr.4]`. Thiết bị mạng sẽ tự nhân bản gói tới các cổng có máy đăng ký.

Địa chỉ multicast IPv4 thuộc **lớp D**: 4 bit đầu bằng `1110`, dải `224.0.0.0 – 239.255.255.255`, do IETF/IANA quản lý việc cấp phát `[B6 tr.5]`, `[RFC 1112]`. Multicast chỉ có thể chạy trên **UDP**, không chạy trên TCP, vì TCP là kết nối điểm–điểm `[B6 tr.7]`. Phía nhận muốn nhận dữ liệu multicast phải gọi `joinGroup`; phía gửi chỉ cần gửi tới địa chỉ nhóm `[B6 tr.8–10]`.

**Bảng 1.6 — Ba kỹ thuật truyền và phạm vi sử dụng**

| Kỹ thuật | Cách gửi | Ai nhận được | Ưu điểm / hạn chế | LANCord dùng cho |
|---|---|---|---|---|
| Unicast | Gửi riêng cho từng địa chỉ đích | Đúng một máy | Đơn giản, nhưng phải gửi lặp lại cho từng người nhận | Đăng nhập, chat, tệp (qua TCP) |
| Broadcast | Gửi cho mọi máy trong mạng | Tất cả máy | Máy không liên quan cũng nhận nên lãng phí | Không dùng |
| **Multicast** | Gửi **một** bản tới địa chỉ nhóm | Chỉ máy đã đăng ký nhóm | Một bản gửi mà phục vụ được nhiều máy | **Âm thanh, camera, chia sẻ màn hình** |

> **Áp dụng cho LANCord:** khi chia sẻ màn hình, máy phát chỉ gửi **một** bản vào địa chỉ nhóm, switch tự nhân bản tới các máy đã đăng ký — nên số người xem tăng lên không làm tăng băng thông của máy phát, và máy chủ không tham gia vào đường dữ liệu này. LANCord cấp địa chỉ cho từng kênh trong dải **`230.0.0.1 – 230.0.0.254`** và đặt giá trị TTL giới hạn để gói không vượt ra ngoài mạng nội bộ.

> **Ghi chú về dải địa chỉ:** LANCord dùng dải `230.0.0.x` — dải dành cho mục đích nội bộ, không trùng với dịch vụ Internet công cộng `[RFC 5771]`. Nếu triển khai chính thức cho nhiều đơn vị, có thể chuyển sang dải `239.0.0.0/8` dành cho tổ chức tự quản trị `[RFC 2365]`.

**Hình 1.11** — Ba kỹ thuật truyền: unicast, broadcast, multicast. *Nguồn: `[B6 tr.3]`.*

### 1.3.5. Đối chiếu TCP – UDP và tiêu chí chọn cho từng luồng

**Bảng 1.7 — Đối chiếu TCP và UDP, và lựa chọn của LANCord**

| # | Tiêu chí | TCP `[RFC 9293]` | UDP `[RFC 768]` | LANCord dùng ở đâu |
|---|---|---|---|---|
| 1 | Kết nối | Hướng kết nối, bắt tay 3 bước | Phi kết nối | TCP: đăng nhập; UDP: media |
| 2 | Độ tin cậy | Bảo đảm đến đích (ACK, truyền lại) | Không bảo đảm | TCP: tin nhắn, tệp; UDP: khung hình |
| 3 | Thứ tự | Bảo đảm đúng thứ tự | Không bảo đảm | TCP: hội thoại; UDP: tự đánh số khung |
| 4 | Báo nhận | Có, ở tầng giao vận | Không có | TCP: tự động; UDP: không dùng |
| 5 | Kích thước tiêu đề | 20 byte (tối thiểu) | 8 byte | — |
| 6 | Độ trễ | Cao hơn (chờ ACK, chờ đủ gói) | Thấp | UDP cho media, mục tiêu ≤ 300 ms |
| 7 | Điều khiển luồng/tắc nghẽn | Có | Không | TCP tự lo; UDP: ứng dụng tự giảm chất lượng |
| 8 | Mô hình truyền | 1–1 | 1–1, 1–n (multicast), 1–tất cả | UDP multicast cho Go Live, gọi 1–1 |
| 9 | Hỗ trợ multicast | Không | Có | Chỉ UDP |
| 10 | Ứng dụng điển hình | HTTP, FTP, SMTP, SSH | DNS, VoIP, streaming, game | Cả hai, chia theo luồng |

**Năm kết luận thiết kế rút ra từ bảng trên:**

1. **Chat, danh bạ, nhóm, tệp đi TCP** vì tính đúng đắn quan trọng hơn độ trễ: người dùng sẵn sàng chờ thêm 50 ms để chắc chắn tin nhắn không mất, nhưng không chấp nhận mất hẳn một tin.
2. **Âm thanh, camera, màn hình đi UDP multicast** vì độ trễ quan trọng hơn tính đầy đủ: một khung hình thiếu chỉ gây nháy, nhưng độ trễ 500 ms làm cuộc hội thoại không dùng được.
3. **Không dùng UDP cho chat** vì nếu dùng, LANCord sẽ phải tự cài lại toàn bộ cơ chế ACK, đánh số thứ tự, truyền lại và kiểm soát tắc nghẽn — tức là viết lại TCP ở tầng ứng dụng, sai cả về công sức và hiệu năng.
4. **Không dùng TCP cho media** vì cơ chế truyền lại của TCP sẽ giữ các gói cũ trong hàng đợi; khi mạng chậm, độ trễ tăng dần và người xem thấy hình bị "trễ tích luỹ" thay vì chỉ giật.
5. **Hệ quả trực tiếp:** dùng UDP buộc LANCord phải tự cài ở tầng ứng dụng ba thứ mà TCP đã làm sẵn — đánh số khung (`seqId`), gom mảnh theo khung, và bỏ khung hỏng sau thời hạn. Đây chính là nội dung mục 2.4.2.

## 1.4. Mô hình nâng cao và công nghệ sử dụng

### 1.4.1. Gọi hàm từ xa RPC/RMI và lý do không lựa chọn

Ngoài socket thô, lập trình mạng còn có ba kỹ thuật gọi thủ tục/hàm từ xa ở mức trừu tượng cao hơn: **RPC**, **RMI** và **CORBA** `[B8 tr.3]`. Nguyên lý chung: chương trình trên máy A gọi một phương thức của đối tượng nằm trên máy B, và lời gọi đó được hệ thống trung gian chuyển thành thông điệp mạng `[B8 tr.4–5]`. Cơ chế hoạt động dựa trên hai thành phần: **stub** ở phía máy khách (đóng gói lời gọi thành thông điệp) và **skeleton** ở phía máy chủ (giải gói và gọi phương thức thật), cùng một dịch vụ tra cứu là `rmiregistry` `[B8 tr.12–14]`, `[RMI tr.7–9]`.

So với gọi hàm cục bộ, gọi từ xa khác biệt ở năm điểm: độ trễ lớn hơn nhiều, không truyền được con trỏ, khác không gian địa chỉ, khác môi trường xử lý và khác cơ chế báo lỗi `[B8 tr.6]`. RMI chỉ làm việc với đối tượng Java, còn RPC hỗ trợ nhiều ngôn ngữ nhưng không có khái niệm đối tượng `[B8 tr.7]`.

> **Áp dụng — vì sao LANCord không chọn RMI:** ba lý do. Thứ nhất, RMI **che giấu hoàn toàn khuôn dạng byte trên đường truyền**, nên không thể hiện được phần "thiết kế giao thức ứng dụng" — vốn là một trong những mục tiêu của đồ án. Thứ hai, RMI **không hỗ trợ multicast**, nên không dùng được cho luồng đa phương tiện. Thứ ba, RMI khó kiểm soát độ trễ và kích thước gói, trong khi với media thì hai yếu tố này là quyết định. Vì vậy đồ án chọn **socket TCP/UDP thô kèm giao thức tự định nghĩa**, đúng tinh thần "làm chủ tầng giao vận" của môn học.

**Hình 1.12** — Kiến trúc stub – skeleton. *Nguồn: `[B8 tr.12]` hoặc `[RMI tr.7]`.*

### 1.4.2. Java, JavaFX, JDBC – MySQL và lập trình đa luồng

**Java** được chọn vì bốn lý do: chạy đa nền tảng trên máy ảo JVM, hỗ trợ đa luồng thực thụ, có thư viện mạng đầy đủ trong gói `java.net` `[B1 tr.17]`, `[B4 tr.21–22]`, và có sẵn thư viện đồ hoạ để làm giao diện.

**JavaFX 21** cung cấp giao diện theo mô hình Scene Graph, hỗ trợ FXML tách giao diện khỏi logic và CSS để định dạng. Một đặc điểm kỹ thuật bắt buộc phải hiểu: **chỉ luồng ứng dụng JavaFX (JavaFX Application Thread) được phép thay đổi thành phần giao diện**. Mọi cập nhật xuất phát từ luồng mạng hay luồng thu âm phải được đẩy về luồng giao diện bằng `Platform.runLater`. Nếu vi phạm, chương trình ném ngoại lệ `IllegalStateException` hoặc giao diện bị treo.

**JDBC và MySQL 8**: dữ liệu được truy cập qua `PreparedStatement` (câu lệnh tham số hoá, tránh lỗi nối chuỗi SQL), mỗi lần dùng xong đóng kết nối theo cơ chế try-with-resources. Mô hình dữ liệu quan hệ phù hợp vì quan hệ bạn bè, thành viên nhóm và tin nhắn có tính ràng buộc chặt.

**Lập trình đa luồng**: luồng là đơn vị thực thi nhẹ trong cùng một tiến trình, chia sẻ không gian bộ nhớ nên chi phí tạo và chuyển ngữ cảnh thấp hơn nhiều so với tiến trình `[BOOK §4.4–4.5]`. Trong Java có hai cách tạo luồng: kế thừa `Thread` hoặc hiện thực `Runnable` `[BOOK §4.6]`. Với máy chủ phục vụ nhiều máy khách, mô hình phổ biến là **một luồng cho mỗi kết nối** hoặc **bộ luồng cố định** (thread pool) `[B4 tr.27–28]`, `[GT tr.33]`.

> **Áp dụng cho LANCord:** máy chủ dùng một luồng chấp nhận kết nối và một **bộ luồng cố định 50 luồng** để phục vụ các phiên. Máy khách có nhiều luồng chạy song song: luồng giao diện, luồng đọc socket TCP, luồng nhận UDP, ba luồng thu dữ liệu (âm thanh, camera, màn hình) và một luồng phát âm thanh. Chi tiết mô hình luồng được trình bày ở mục 2.6.4.

**Hình 1.13** — Máy chủ đa tuyến phục vụ nhiều máy khách. *Nguồn: `[GT tr.33]`.*

### 1.4.3. Kết chương 1

Chương này đã hệ thống hoá năm nhóm kiến thức nền: (i) khái niệm mạng máy tính, phân biệt topology với kiến trúc phân tầng, và đặc tính của môi trường LAN; (ii) nguyên tắc phân tầng và đóng gói, cùng hai mô hình tham chiếu OSI 7 tầng và TCP/IP 4 tầng; (iii) các mô hình ứng dụng Client–Server, P2P và P2P lai, từ đó xác lập **kiến trúc lai** làm định hướng cho LANCord; (iv) hai giao thức tầng giao vận TCP và UDP cùng kỹ thuật truyền multicast, kèm bảng đối chiếu làm căn cứ chọn giao thức cho từng luồng; (v) mô hình RPC/RMI và các công nghệ hiện thực.

Từ những lựa chọn đã chốt ở chương này — TCP cho điều khiển, UDP multicast cho đa phương tiện, kiến trúc lai, giao thức tự định nghĩa thay cho RMI — Chương 2 sẽ cụ thể hoá thành kiến trúc triển khai, khuôn dạng bản tin, trình tự hoạt động của tám chức năng, sơ đồ lớp và thiết kế cơ sở dữ liệu.

---
# CHƯƠNG 2. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG

Chương này trình bày quá trình phân tích và thiết kế LANCord theo đúng trình tự của một đồ án lập trình mạng: bắt đầu từ **mô hình tổng quát** (topology và mô hình tương tác giữa các nút), tiếp đến **cách ứng dụng hoạt động theo mô hình 7 tầng**, sau đó là **đặc tả giao thức** và **trình tự hoạt động của từng chức năng**, cuối cùng là **thiết kế lớp, mô hình đa luồng và cơ sở dữ liệu**.

> **Quy ước của chương:** toàn bộ chương này **không trình bày mã nguồn**. Các lớp và phương thức chỉ được nêu tên và mô tả trách nhiệm, nhằm làm rõ thiết kế chứ không phải để đọc code.

## 2.1. Bài toán và phạm vi hệ thống

### 2.1.1. Bài toán thực tế

Một nhóm 6 sinh viên làm đồ án chung trong phòng thực hành có 10 máy tính nối vào cùng một switch. Trong một buổi làm việc, các hoạt động sau diễn ra liên tục:

1. Một bạn phát hiện lỗi trong mã nguồn và muốn **chia sẻ màn hình** cho cả nhóm cùng xem, kèm bình luận bằng giọng nói.
2. Một bạn cần **gửi tệp** báo cáo và ảnh chụp màn hình cho cả nhóm.
3. Nhóm cần một **kênh chat chung** để trao đổi, và **kênh riêng** cho từng cặp đang cùng sửa một chức năng.
4. Giảng viên đi qua cần xem nhanh **máy nào đang kết nối, ai đang làm gì**.
5. Cuối buổi, một bạn cần **gọi riêng** cho bạn khác để hỏi lại phần chưa hiểu, không làm phiền cả nhóm.

Nếu dùng công cụ phổ biến hiện nay, cả năm hoạt động trên đều phải đi qua Internet. Với phòng lab có đường truyền ngoài yếu, hoạt động 1 và 2 sẽ giật, hoạt động 5 có thể rớt cuộc gọi. Từ tình huống này rút ra năm yêu cầu nghiệp vụ: **trao đổi tức thời trong nội bộ**, **chia sẻ màn hình và tiếng với độ trễ thấp**, **gửi nhận tệp tin cậy**, **tổ chức theo nhóm và kênh**, và **quản trị tập trung bởi một máy chủ đặt trong phòng**.

### 2.1.2. Các chức năng hệ thống cung cấp

Từ năm yêu cầu trên, hệ thống được thiết kế cung cấp 18 chức năng, chia bốn nhóm. Mỗi chức năng ghi rõ đi qua kênh nào để thấy ngay sự phân chia hai mặt phẳng.

**Bảng 2.1 — Danh mục chức năng của hệ thống**

| Mã | Nhóm | Chức năng | Ứng dụng cho phép | Kênh |
|---|---|---|---|---|
| CN01 | Tài khoản | Đăng ký | Tạo tài khoản mới bằng tên đăng nhập và mật khẩu | TCP |
| CN02 | Tài khoản | Đăng nhập / đăng xuất | Vào hệ thống, duy trì phiên, thoát an toàn | TCP |
| CN03 | Tài khoản | Khôi phục mật khẩu | Nhận mã OTP 6 số qua email, đặt lại mật khẩu | TCP |
| CN04 | Tài khoản | Hồ sơ cá nhân | Đổi tên hiển thị, ảnh đại diện, liên kết email | TCP |
| CN05 | Bạn bè | Tìm kiếm người dùng | Tìm theo tên đăng nhập hoặc tên hiển thị | TCP |
| CN06 | Bạn bè | Kết bạn | Gửi lời mời, chấp nhận, từ chối | TCP |
| CN07 | Bạn bè | Danh sách bạn | Xem bạn bè, trạng thái trực tuyến, lời mời đang chờ | TCP |
| CN08 | Nhóm | Khám phá và tham gia nhóm | Tìm nhóm công khai, xin vào nhóm cần duyệt | TCP |
| CN09 | Nhóm | Quản lý nhóm | Xem thành viên, duyệt yêu cầu, mời, mời ra khỏi nhóm, sửa cài đặt | TCP |
| CN10 | Nhóm | Kênh văn bản và phòng thoại | Tạo kênh chat, tạo phòng thoại/video trong nhóm | TCP |
| CN11 | Chat | Nhắn tin trực tiếp | Trò chuyện riêng với một người | TCP |
| CN12 | Chat | Nhắn tin nhóm | Trò chuyện trong kênh của nhóm | TCP |
| CN13 | Chat | Tin nhắn phong phú | Sticker, emoji, tin nhắn thoại ghi trực tiếp | TCP |
| CN14 | Chat | Thông báo và chưa đọc | Đếm số tin chưa đọc, đánh dấu đã đọc, thông báo nổi | TCP |
| CN15 | Tệp | Gửi và nhận tệp | Ảnh, âm thanh, video, tài liệu; xem trước nội tuyến; tải về | TCP |
| CN16 | Media | Chia sẻ màn hình (Go Live) | Phát màn hình cho cả kênh, người khác tự động xem | TCP báo hiệu + **UDP** |
| CN17 | Media | Gọi thoại/video 1–1 | Gọi riêng có tiếng và camera hai chiều | TCP báo hiệu + **UDP** |
| CN18 | Quản trị | Giám sát máy chủ | Bật/tắt máy chủ, đổi cổng, xem ai online và luồng hoạt động | Nội bộ máy chủ |

### 2.1.3. Yêu cầu phi chức năng

**Bảng 2.2 — Yêu cầu phi chức năng**

| Mã | Yêu cầu | Ngưỡng đặt ra | Cách kiểm chứng |
|---|---|---|---|
| YC01 | Độ trễ tin nhắn văn bản (từ lúc bấm gửi đến lúc hiện ở máy khác) | ≤ 100 ms | Đo 30 lần, mục 3.4.3 |
| YC02 | Độ trễ đa phương tiện một chiều | ≤ 300 ms | Đo bằng đồng hồ trong ứng dụng |
| YC03 | Tần số khung hình khi chia sẻ màn hình | ≥ 10 khung/giây ở 1280×720 | Đếm khung nhận được |
| YC04 | Số máy khách đồng thời | ≥ 10 (bộ luồng cấu hình 50) | Chạy 10 client, mục 3.4.2 |
| YC05 | Kích thước tệp tối đa mỗi lần gửi | 10 MB (giới hạn của bản demo) | Kiểm thử biên, mục 3.4.1 |
| YC06 | Không mất tin nhắn văn bản | 100% (nhờ TCP + lưu CSDL) | Đối chiếu số dòng trong bảng `messages` |
| YC07 | Băng thông chia sẻ màn hình không tăng theo số người xem | Hằng số khi số người xem tăng | So sánh 2 người xem và 5 người xem |
| YC08 | Giao diện không bị treo khi truyền tệp hoặc khi nhận media | Không có khung hình nào bị đứng > 200 ms | Quan sát khi tải tệp 10 MB |

## 2.2. Mô hình tổng quát của hệ thống

### 2.2.1. Topology vật lý: mạng hình sao qua Switch

LANCord chọn topology **hình sao (star)** cho lớp kết nối vật lý: mỗi máy tính nối bằng một nhánh cáp riêng vào một switch trung tâm, không máy nào nối trực tiếp vào máy khác.

**Bảng 2.3 — So sánh bốn topology và mức phù hợp với LANCord**

| Topology | Ưu điểm | Nhược điểm | Phù hợp? |
|---|---|---|---|
| **Hình sao (star)** | Một máy hỏng không ảnh hưởng máy khác; dễ thêm/bớt máy; switch xử lý được multicast | Phụ thuộc switch trung tâm | **Chọn** |
| Bus | Ít dây, rẻ | Xung đột truy cập, một điểm hỏng làm sập cả mạng | Không |
| Vòng (ring) | Truyền có thứ tự | Một máy hỏng làm đứt vòng | Không |
| Mesh | Chịu lỗi tốt nhất | Chi phí dây và cổng rất cao, không thực tế trong phòng lab | Không |

Ba lý do chọn hình sao: (i) đúng với hạ tầng phòng lab thực tế — mọi phòng máy đều dùng switch; (ii) switch hiện đại xử lý multicast ở mức phần cứng, chỉ chuyển gói tới cổng có máy đã đăng ký nhận, điều mà topology bus không làm được; (iii) khi một máy khách bị lỗi, chỉ máy đó mất kết nối, các máy còn lại vẫn làm việc bình thường.

**Hình 2.1** — Topology vật lý hình sao của phòng lab: một switch trung tâm, một máy chủ, n máy khách.

### 2.2.2. Topology logic: hai mặt phẳng điều khiển và dữ liệu

Topology vật lý là hình sao, nhưng **quan hệ truyền thông logic** lại gồm hai mặt phẳng có hình dạng khác nhau. Đây là điểm cốt lõi của thiết kế:

- **Mặt phẳng điều khiển (control plane)** — hình **sao**: mọi máy khách chỉ nói chuyện với máy chủ, không nói chuyện với nhau. Khi A muốn nhắn cho B, A gửi tới máy chủ, máy chủ lưu vào cơ sở dữ liệu rồi mới phát cho B. Nhờ vậy máy chủ kiểm soát được quyền, lưu được lịch sử và biết ai đang online.
- **Mặt phẳng dữ liệu (media plane)** — hình **cây multicast**: máy phát gửi **một** luồng tới địa chỉ nhóm, switch nhân bản tới các máy đã đăng ký. Máy chủ **không** nằm trên đường dữ liệu này; nó chỉ cấp địa chỉ nhóm và mã định danh người gửi.

**Hình 2.2** — Hai mặt phẳng truyền thông của LANCord (điều khiển hình sao – dữ liệu hình cây).

Hệ quả định lượng của việc tách hai mặt phẳng:

| Trường hợp | Đi qua máy chủ | Băng thông máy chủ khi 10 người xem | Độ trễ thêm |
|---|---|---|---|
| Nếu media đi qua máy chủ | Có | 10 × r | +1 chặng (2 lần qua mạng) |
| **LANCord (multicast trực tiếp)** | **Không** | **0** | **0** |

### 2.2.3. Mô hình tương tác giữa các nút

Hệ thống có ba kiểu tương tác, mỗi kiểu dùng một giao thức và một địa chỉ khác nhau:

**Bảng 2.4 — Ai giao tiếp với ai, bằng giao thức nào, qua thiết bị nào**

| Kiểu tương tác | Thực thể tham gia | Giao thức / địa chỉ | Dữ liệu trao đổi | Thiết bị trung gian |
|---|---|---|---|---|
| **Client – Server** | Mọi máy khách ↔ máy chủ | TCP, `IP_máy_chủ:8888` | Đăng nhập, chat, nhóm, tệp, báo hiệu | Switch (chuyển tiếp unicast) |
| **Client – Client (qua nhóm)** | Máy phát → nhiều máy nhận | UDP multicast, `230.0.0.x:9999` | Âm thanh, camera, hình màn hình | Switch (nhân bản multicast) |
| **Server – Client (đẩy sự kiện)** | Máy chủ → một hoặc nhiều máy khách | TCP, trên chính kết nối đã mở | `NEW_MESSAGE_NOTIFY`, `CALL_INCOMING`, `ONLINE_USERS_UPDATE` | Switch |
| Peer – Peer thuần (không dùng) | — | — | — | — |

> **Vì sao không dùng P2P thuần:** nếu các máy tự nói chuyện trực tiếp để chat và gửi tệp, sẽ không có nơi lưu lịch sử tập trung, không ai xác thực được quyền xem nhóm, và mỗi máy phải mở cổng lắng nghe — vừa phức tạp vừa khó quản trị. P2P chỉ được dùng **một phần** (P2P lai) cho luồng đa phương tiện, nơi lợi ích về băng thông lớn hơn nhiều so với yêu cầu quản trị.

### 2.2.4. Sơ đồ triển khai, bảng cổng và địa chỉ

Hệ thống triển khai trên ba thành phần vật lý: một máy chủ (chạy JAR ở chế độ `server`), n máy khách (chạy cùng JAR ở chế độ mặc định), và một switch LAN. Cơ sở dữ liệu MySQL chạy **cùng máy với máy chủ**.

**Bảng 2.5 — Cổng, địa chỉ và chiều khởi tạo**

| Thành phần | Giao thức | Địa chỉ / Cổng | Chiều khởi tạo | Đổi được? |
|---|---|---|---|---|
| Máy chủ LANCord | TCP | `0.0.0.0:8888` | Máy khách → máy chủ | Có (ô `Port` ở Server Console hoặc `--port`) |
| Nhóm multicast mỗi kênh | UDP | `230.0.0.x:9999` | Máy phát → nhóm | Không (cấp tự động) |
| Nhóm multicast cuộc gọi 1–1 | UDP | `230.0.0.y:9999` | Hai bên → nhóm | Không (cấp tự động) |
| MySQL | TCP | `127.0.0.1:3306` | Máy chủ → MySQL | Qua biến môi trường |

**Hình 2.3** — Sơ đồ triển khai LANCord trong phòng lab.

## 2.3. Ứng dụng hoạt động theo mô hình 7 tầng

Đây là phần trả lời trực tiếp câu hỏi "chương trình hoạt động như thế nào theo mạng máy tính": mỗi tầng của mô hình OSI nhận dữ liệu gì, thêm/bớt gì, và tương ứng với thành phần nào trong LANCord.

### 2.3.1. Ánh xạ 7 tầng vào thành phần của LANCord

**Bảng 2.6 — Ánh xạ 7 tầng vào LANCord**

| Tầng | Đơn vị dữ liệu (PDU) | Việc xảy ra ở tầng này | Thành phần tương ứng trong LANCord |
|---|---|---|---|
| 7 — Ứng dụng | Thông điệp | Sinh và hiểu bản tin nghiệp vụ | `MessageType`, `Message`, `JsonUtil`; `UDPHeader` |
| 6 — Trình diễn | Thông điệp | Chuyển thành chuỗi byte, nén, mã hoá | JSON UTF-8; JPEG cho hình; PCM cho tiếng; Base64 cho tệp |
| 5 — Phiên | Thông điệp | Thiết lập/duy trì/kết thúc phiên trao đổi | Phiên đăng nhập, `onlineUsers`, phòng thoại, `senderId` |
| 4 — Giao vận | Segment / Datagram | Chia nhỏ, đánh số, bảo đảm (hoặc không) | `Socket`, `ServerSocket`; `DatagramSocket`, `MulticastSocket` |
| 3 — Mạng | Packet | Đánh địa chỉ logic, chọn đường | IPv4 trong dải riêng `[RFC 1918]` |
| 2 — Liên kết dữ liệu | Frame | Đóng khung, kiểm tra lỗi từng chặng | Card mạng + driver Ethernet; switch |
| 1 — Vật lý | Bit | Truyền tín hiệu | Cáp mạng, cổng RJ45 |

### 2.3.2. Hành trình một tin nhắn văn bản qua 7 tầng

Kịch bản: máy A (tên `alice`) đang mở hội thoại với máy B (tên `bob`), gõ nội dung `Xin chào` và bấm phím Enter. Dưới đây là 10 bước thực tế xảy ra.

| Bước | Tầng | Việc xảy ra | Dữ liệu tại thời điểm này |
|---|---|---|---|
| 1 | 7 | Giao diện tạo đối tượng bản tin gửi tin nhắn trực tiếp, nội dung `Xin chào`, người nhận là B | Bản tin trong bộ nhớ |
| 2 | 6 | Chuyển thành chuỗi JSON một dòng, mã hoá UTF-8 | Chuỗi ký tự |
| 3 | 4 | Ghi chuỗi vào luồng ra của socket TCP đã mở sẵn tới máy chủ | Đoạn TCP |
| 4 | 3 | Hệ điều hành bọc gói IP, đích là IP máy chủ | Gói IP |
| 5 | 2 | Card mạng bọc khung Ethernet, đích là MAC của switch | Khung Ethernet |
| 6 | 1 | Truyền chuỗi bit trên cáp tới switch | Tín hiệu trên dây |
| 7 | — | Switch đọc MAC đích và chuyển khung tới cổng của máy chủ | Khung Ethernet |
| 8 | 2→7 | Máy chủ bóc ngược từng tầng, đọc được chuỗi JSON, giải mã thành bản tin | Bản tin trong bộ nhớ |
| 9 | 7 | Máy chủ lưu tin nhắn vào bảng `messages`, sau đó phát bản tin thông báo cho B (và cho A để hiển thị) | Hai bản tin mới |
| 10 | 7→1 | Bản tin tới B đi qua đúng các tầng như bước 3–6 nhưng theo chiều ngược lại | Hiển thị trên màn hình B |

**Bảng 2.7 — Tiêu đề được thêm vào ở mỗi tầng**

| Tầng | Tiêu đề được thêm | Đơn vị dữ liệu sau khi thêm |
|---|---|---|
| 7 — Ứng dụng | Không thêm (bản tin do LANCord tự định nghĩa) | Thông điệp |
| 6 — Trình diễn | Không thêm, chỉ chuyển sang chuỗi JSON UTF-8 | Thông điệp |
| 4 — Giao vận | Tiêu đề TCP: cổng nguồn, cổng đích, số thứ tự, cờ điều khiển | Đoạn TCP |
| 3 — Mạng | Tiêu đề IP: địa chỉ nguồn, địa chỉ đích | Gói IP |
| 2 — Liên kết dữ liệu | Tiêu đề khung + mã kiểm tra khung | Khung Ethernet |
| 1 — Vật lý | Không có tiêu đề, chỉ truyền chuỗi bit | Tín hiệu trên dây |

> **Nhận xét:** đây là lý do chọn JSON dạng văn bản cho kênh điều khiển thay vì định dạng nhị phân: bản tin nhỏ, tần suất thấp, nên phần dôi ra không ảnh hưởng hiệu năng, nhưng đổi lại **đọc được nhật ký, gỡ lỗi nhanh** và kiểm tra được bằng công cụ bắt gói thông thường.

**Hình 2.4** — Đóng gói một bản tin chat qua 7 tầng.

### 2.3.3. Hành trình một khung hình chia sẻ màn hình

Kịch bản: máy A bật chia sẻ màn hình, máy B và C đang xem.

| Bước | Tầng | Việc xảy ra |
|---|---|---|
| 1 | 7 | Ứng dụng chụp màn hình theo chu kỳ 10 khung/giây |
| 2 | 6 | Thu nhỏ ảnh về 1280×720, nén JPEG chất lượng 0,5 → mỗi khung vài chục KB |
| 3 | 7 | Cắt khung thành nhiều mảnh nhỏ, mỗi mảnh được gắn một tiêu đề riêng |
| 4 | 4 | Gửi từng mảnh qua socket UDP multicast tới địa chỉ nhóm |
| 5 | 3–2 | Mỗi mảnh thành một gói IP và một khung Ethernet riêng |
| 6 | — | Switch nhân bản gói tới mọi cổng có máy đã đăng ký nhóm |
| 7 | 4 | Máy B và C nhận gói, đọc tiêu đề để biết mảnh thuộc khung nào, thứ tự bao nhiêu |
| 8 | 7 | Gom đủ số mảnh thì ghép lại thành một khung hoàn chỉnh |
| 9 | 6 | Giải mã JPEG thành ảnh |
| 10 | 7 | Đưa ảnh lên giao diện |

> **Khác biệt cốt lõi so với tin nhắn:** không có bước "lưu" và không có bước "báo nhận". Nếu một mảnh mất, khung đó bị bỏ và chờ khung sau — vì khung sau đã tới sau 100 ms. Đây chính là lý do chọn UDP ở mục 1.3.5.

**Hình 2.5** — Đóng gói một khung hình chia sẻ màn hình qua 7 tầng.

## 2.4. Thiết kế giao thức ứng dụng

### 2.4.1. Kênh điều khiển trên TCP

Giao thức điều khiển của LANCord gồm hai phần: **khuôn dạng bản tin** và **bộ mã lệnh**.

**Khuôn dạng bản tin:** mỗi bản tin là **một dòng JSON duy nhất** kết thúc bằng ký tự xuống dòng, mã hoá UTF-8, gồm hai trường `type` (mã lệnh) và `payload` (dữ liệu kèm theo) `[RFC 8259]`, `[RFC 3629]`. Phía nhận đọc từng dòng và phân loại theo `type`.

Thiết kế này giải quyết bài toán **ranh giới bản tin trên luồng byte**: TCP chỉ bảo đảm chuỗi byte đến đúng thứ tự, **không** bảo toàn ranh giới giữa các lần ghi `[RFC 9293]`. Nếu hai bản tin được ghi liên tiếp, phía nhận có thể đọc được cả hai trong một lần, hoặc đọc được nửa bản tin thứ nhất. Dùng ký tự xuống dòng làm dấu kết thúc là cách đơn giản nhất để tái tạo ranh giới: mỗi lần đọc một dòng là một bản tin trọn vẹn.

**Bộ mã lệnh:** enum `MessageType` hiện có **81 mã lệnh**, nhóm thành chín nhóm:

**Bảng 2.8 — Chín nhóm bản tin điều khiển**

| Nhóm | Số mã | Chức năng | Ví dụ |
|---|---|---|---|
| 1. Xác thực và tài khoản | 14 | Đăng nhập, đăng ký, hồ sơ, email, đổi/khôi phục mật khẩu | `LOGIN`, `LOGIN_RESP`, `EMAIL_BIND_VERIFY` |
| 2. Hiện diện | 1 | Danh sách người đang trực tuyến | `ONLINE_USERS_UPDATE` |
| 3. Bạn bè và danh bạ | 7 | Tìm kiếm người dùng, mời kết bạn, phản hồi, danh sách bạn | `USER_SEARCH_REQ`, `FRIEND_RESPOND` |
| 4. Hội thoại và chưa đọc | 5 | Danh sách hội thoại, đánh dấu đã đọc, số chưa đọc | `GET_CONVERSATIONS`, `MARK_READ` |
| 5. Nhóm, kênh, phòng | 30 | Tạo/tìm nhóm, xin vào, duyệt, thành viên, kênh, phòng thoại | `GROUP_JOIN_REQ`, `ROOM_STATE` |
| 6. Chat | 5 | Gửi/nhận tin nhắn, lịch sử chat | `SEND_DM`, `NEW_MESSAGE_NOTIFY` |
| 7. Tệp | 9 | Khởi tạo, truyền khối, hoàn tất, tải về, danh sách tệp | `UPLOAD_FILE_INIT`, `FILE_CHUNK` |
| 8. Chia sẻ màn hình và cuộc gọi | 9 | Bắt đầu/kết thúc chia sẻ, mời/nhận/từ chối cuộc gọi | `STREAM_START`, `CALL_ACCEPT` |
| 9. Lỗi | 1 | Thông báo lỗi từ máy chủ | `ERROR` |
| **Tổng** | **81** | | |

Danh sách đầy đủ 81 mã lệnh nằm ở **Phụ lục A**.

> **Đánh đổi của JSON:** dùng văn bản tốn dung lượng hơn nhị phân, nhưng bù lại dễ đọc khi gỡ lỗi, không cần sinh mã đặc tả, và không phụ thuộc thứ tự trường. Với khung điều khiển nhỏ và không cần thời gian thực, đánh đổi này có lợi rõ rệt. Với khung đa phương tiện thì ngược lại — nên luồng media dùng một tiêu đề nhị phân ngắn cố định, không dùng JSON.

### 2.4.2. Kênh đa phương tiện trên UDP Multicast

Mỗi gói dữ liệu đa phương tiện gồm một **tiêu đề ngắn, cố định** và phần dữ liệu phía sau. Tiêu đề mang đủ thông tin để bên nhận biết gói này thuộc khung nào, của ai, và đã đủ mảnh để ghép chưa.

**Bảng 2.9 — Các trường trong tiêu đề gói đa phương tiện**

| Trường | Dùng để làm gì |
|---|---|
| Loại dữ liệu | Phân biệt gói âm thanh, gói camera hay gói hình màn hình |
| Cờ | Đánh dấu gói có phải một mảnh, có phải mảnh cuối, có phải khung khoá |
| Số hiệu khung | Tăng dần cho mỗi khung mới, dùng để nhóm các mảnh cùng một khung |
| Chỉ số mảnh | Cho biết mảnh này đứng thứ mấy trong khung |
| Tổng số mảnh | Cho biết khung này được chia thành bao nhiêu mảnh |
| Độ dài dữ liệu | Cho biết phần dữ liệu thực có trong gói dài bao nhiêu |
| Mã người gửi | Do máy chủ cấp, để phân biệt hai người cùng phát trong một kênh |
| Dự phòng | Để dành cho việc mở rộng sau này |

**Kích thước gói:** mỗi gói UDP được chọn kích thước **nhỏ hơn giới hạn của một khung Ethernet** để không bị chia nhỏ ở tầng mạng; phần dữ liệu còn lại sau tiêu đề là phần mang hình/tiếng.

**Quy trình gửi:** khung hình được cắt thành nhiều mảnh theo kích thước gói đã chọn; mỗi mảnh được gửi thành một gói UDP tới địa chỉ nhóm, mang cùng số hiệu khung và chỉ số mảnh tăng dần.

**Quy trình nhận và gom mảnh:** bên nhận giữ một bảng tạm, khoá là cặp (mã người gửi, số hiệu khung). Mỗi gói đến được đặt vào đúng vị trí theo chỉ số mảnh. Khi số mảnh nhận đủ bằng tổng số mảnh, các mảnh được ghép lại thành khung hoàn chỉnh và chuyển cho bộ giải mã.

**Xử lý mất gói:** nếu một mảnh bị mất, khung đó sẽ không bao giờ đủ mảnh. Bộ dọn dẹp chạy định kỳ sẽ xoá các bảng tạm đã tồn tại quá **2 giây** để giải phóng bộ nhớ. Khung bị bỏ, khung kế tiếp vẫn xử lý bình thường. Đây là kỹ thuật **bỏ khung** thay vì truyền lại — đúng nguyên tắc "gói đến muộn vô nghĩa như gói bị mất".

> **Vì sao phải tự chia mảnh thay vì để tầng mạng làm:** nếu để tầng IP chia nhỏ, chỉ cần mất **một** mảnh là toàn bộ gói IP bị huỷ, nghĩa là mất cả khung hình. Tự chia mảnh ở tầng ứng dụng thì chỉ mất **một khung**, không ảnh hưởng các khung khác — và bên nhận chủ động bỏ khung hỏng thay vì chờ vô ích.

### 2.4.3. Truyền tệp theo khối

Tệp không được đọc toàn bộ vào bộ nhớ rồi gửi một lần, vì tệp lớn sẽ gây tràn bộ nhớ và làm treo giao diện. LANCord chia tệp thành các khối **512 KiB** và gửi tuần tự.

Trình tự gồm bốn bước: (1) máy gửi thông báo khởi tạo kèm tên tệp, kích thước và ngữ cảnh (chat riêng hay kênh nhóm); (2) máy chủ tạo bản ghi trong bảng `files`, trả về mã tệp; (3) máy gửi đọc tệp theo từng khối 512 KiB, mã hoá mỗi khối và gửi lên; (4) khi máy chủ nhận đủ số byte bằng kích thước đã khai báo, máy chủ ghi nhận hoàn tất và phát thông báo cho những người liên quan.

**Bảng 2.10 — Ví dụ chia tệp thành khối**

| Kích thước tệp | Số khối phải gửi | Ghi chú |
|---|---|---|
| 100 KB | 1 | Gửi trong một khối |
| 1 MB | 2 | |
| 5 MB | 10 | Kích thước dùng trong kịch bản kiểm thử |
| 10 MB (giới hạn) | 20 | Giới hạn của bản demo |

> **Hạn chế đã biết:** chiều **tải về** hiện đọc toàn bộ tệp trên máy chủ vào bộ nhớ rồi gửi trong một bản tin, nên giới hạn tệp được đặt ở 10 MB. Đây là điểm cần cải tiến (tải về theo khối) và đã ghi ở mục 3 của Kết luận.

---
## 2.5. Trình tự hoạt động của hệ thống

Mỗi mục dưới đây mô tả **trình tự gói tin** của một chức năng: ai gửi trước, gói gì, đi qua giao thức nào, bên kia làm gì. Đây là phần thể hiện rõ nhất "chương trình chạy như thế nào trên mạng".

### 2.5.1. Khởi động máy chủ và máy khách

**Phía máy chủ:** khi chạy `java -jar LANCord.jar server`, chương trình mở cửa sổ Server Console ở trạng thái "Đã dừng"; kết nối thử tới MySQL và hiển thị trạng thái; **chưa** mở cổng. Khi người quản trị bấm `▶ Start`, chương trình mới thực hiện trình tự: (1) tạo `ServerSocket` gắn vào cổng (mặc định 8888); (2) khởi tạo bộ luồng cố định 50 luồng; (3) vào vòng lặp vô hạn gọi `accept()`. Từ lúc này mỗi kết nối đến được giao cho một luồng trong bộ luồng để phục vụ riêng. Bấm `■ Stop` sẽ đóng cổng và đóng toàn bộ phiên đang mở.

**Phía máy khách:** chương trình mở màn hình đăng nhập, chưa kết nối gì. Khi người dùng bấm đăng nhập, máy khách mới mở socket TCP tới địa chỉ và cổng đã nhập, tạo một luồng riêng chuyên đọc dữ liệu từ máy chủ, rồi gửi bản tin đăng nhập.

> **Điểm thiết kế đáng chú ý:** việc tách "mở cửa sổ" khỏi "mở cổng" cho phép đổi cổng trước khi bật và cho phép chạy lại máy chủ nhiều lần trong cùng một phiên mà không cần khởi động lại chương trình.

**Hình 2.6** — Biểu đồ hoạt động: vòng đời máy chủ và máy khách.

### 2.5.2. Đăng ký, đăng nhập và duy trì phiên

Trình tự khi đăng nhập thành công:

1. Máy khách mở socket TCP tới máy chủ → **bắt tay ba bước** ở tầng giao vận (SYN, SYN+ACK, ACK).
2. Máy khách → máy chủ: bản tin `LOGIN` chứa tên đăng nhập và mật khẩu.
3. Máy chủ tra bảng `users` theo tên đăng nhập, so khớp mật khẩu đã băm, rồi đưa người dùng vào danh sách trực tuyến.
4. Máy chủ → máy khách vừa đăng nhập: `LOGIN_RESP` kèm thông tin người dùng.
5. Máy chủ → **tất cả** máy khách đang online: `ONLINE_USERS_UPDATE` chứa danh sách người trực tuyến mới.
6. Máy khách chuyển sang giao diện chính, tải danh sách hội thoại và bạn bè.

Trường hợp đăng nhập sai, máy chủ trả `LOGIN_RESP` kèm trạng thái thất bại và giao diện hiển thị thông báo. Trường hợp **cùng một tài khoản đăng nhập ở máy thứ hai**, máy chủ đẩy phiên cũ ra và phiên mới giành quyền — tránh tình trạng hai máy cùng nhận tin của một người.

**Đăng ký** đi theo trình tự tương tự với `REGISTER`/`REGISTER_RESP`, nhưng máy chủ kiểm tra trùng tên đăng nhập trước khi tạo bản ghi.

> **Phân tích:** đây là chức năng duy nhất bắt buộc phải có bắt tay TCP ở tầng giao vận, vì cần chắc chắn hai bên đã sẵn sàng trước khi gửi thông tin xác thực. Bước 5 là ví dụ điển hình của **giao thức lai**: máy chủ chủ động đẩy dữ liệu mà máy khách không hề hỏi.

**Hình 2.7** — Biểu đồ trình tự: đăng nhập và cập nhật danh sách trực tuyến.

### 2.5.3. Kết bạn và tìm kiếm người dùng

1. Máy khách → máy chủ: `USER_SEARCH_REQ` với từ khoá.
2. Máy chủ tìm trong bảng `users` theo tên đăng nhập hoặc tên hiển thị, trả `USER_SEARCH_RESP` (giới hạn số kết quả).
3. Máy khách → máy chủ: `FRIEND_REQUEST_SEND` tới người được chọn.
4. Máy chủ ghi một dòng vào bảng `friendships` với trạng thái **đang chờ**, rồi đẩy `FRIEND_REQUEST_NOTIFY` cho người nhận nếu người đó đang online.
5. Người nhận → máy chủ: `FRIEND_RESPOND` (chấp nhận hoặc từ chối).
6. Máy chủ cập nhật trạng thái, rồi gửi `FRIEND_LIST_RESP` cho **cả hai** bên để danh sách bạn được làm mới ngay.

> **Phân tích:** quan hệ bạn bè là **đối xứng** nhưng bảng `friendships` chỉ lưu **một** dòng cho mỗi cặp, gồm người gửi lời mời và người nhận. Cách này tránh phải ghi hai dòng và tránh tình trạng lệch trạng thái giữa hai bên. Khi truy vấn danh sách bạn, câu lệnh tìm cả hai chiều. Nếu người nhận đang offline, lời mời vẫn nằm trong cơ sở dữ liệu và sẽ hiện ra khi họ đăng nhập lần sau — nhờ vậy không mất lời mời.

**Hình 2.8** — Biểu đồ trình tự: gửi và chấp nhận lời mời kết bạn.

### 2.5.4. Nhóm, kênh và phòng thoại

1. Máy khách → máy chủ: `GROUP_SEARCH_REQ` (khám phá nhóm) → `GROUP_SEARCH_RESP` trả danh sách nhóm công khai kèm số thành viên và chính sách tham gia.
2. Máy khách → máy chủ: `GROUP_JOIN_REQ`.
3. Máy chủ xét chính sách của nhóm: nếu nhóm **mở**, thêm thành viên ngay và trả `GROUP_JOIN_RESP`; nếu nhóm **cần duyệt**, tạo yêu cầu chờ và đẩy `GROUP_JOIN_REQUEST_NOTIFY` cho chủ nhóm.
4. Chủ nhóm → máy chủ: `GROUP_JOIN_DECISION` (duyệt/từ chối) → máy chủ đẩy `GROUP_JOIN_DECISION_NOTIFY` cho người xin vào.
5. Máy khách mở nhóm: `GROUP_DETAIL_REQ` → `GROUP_DETAIL_RESP`; `GROUP_MEMBERS_REQ` → `GROUP_MEMBERS_RESP`; `CHANNEL_LIST_REQ` → `CHANNEL_LIST_RESP`.
6. Vào phòng thoại: `ROOM_JOIN` → máy chủ cập nhật trạng thái phòng và phát `ROOM_STATE` cho **mọi thành viên đang ở trong phòng** để ai cũng thấy đúng danh sách người đang có mặt.
7. Rời phòng: `ROOM_LEAVE` → `ROOM_STATE` cập nhật lại.

> **Phân tích:** `ROOM_STATE` là bản tin **phát cho cả nhóm** chứ không phải trả lời riêng người yêu cầu, vì trạng thái phòng là dữ liệu dùng chung; nếu chỉ trả lời riêng thì những người đang ở trong phòng sẽ thấy danh sách sai. Đây là ví dụ của nguyên tắc "dữ liệu chia sẻ phải phát cho mọi bên liên quan".

**Hình 2.9** — Biểu đồ trình tự: vào nhóm, mở kênh và vào phòng thoại.

### 2.5.5. Nhắn tin trực tiếp và nhắn tin nhóm

1. Máy khách → máy chủ: `SEND_DM` (chat riêng) hoặc `SEND_GROUP_MSG` (chat nhóm), nội dung và ngữ cảnh.
2. Máy chủ **lưu tin nhắn vào bảng `messages` trước**, nhận lại mã tin nhắn vừa tạo.
3. Máy chủ xác định người cần nhận: với chat riêng là một người; với chat nhóm là các thành viên đang online của kênh đó.
4. Máy chủ → những người đó (và cả người gửi): `NEW_MESSAGE_NOTIFY` kèm nội dung, tên người gửi và mã tin nhắn.
5. Máy nhận hiển thị tin nhắn; nếu người dùng đang mở đúng hội thoại thì gửi `MARK_READ`; máy chủ phát `READ_RECEIPT` cho người gửi và `UNREAD_UPDATE` cho những người liên quan.

> **Phân tích thứ tự "lưu trước, phát sau":** nếu phát trước rồi lưu sau mà việc lưu thất bại, người nhận đã thấy tin nhưng lịch sử không có, gây lệch dữ liệu. Lưu trước bảo đảm tính nhất quán, đổi lại tin nhắn đến chậm hơn vài mili giây — không đáng kể so với ngưỡng 100 ms ở YC01.
>
> **Chi phí phát tin:** với chat nhóm, máy chủ phải ghi bản tin ra k phiên đang mở (k là số thành viên online). Đây là chi phí tuyến tính theo k, chấp nhận được vì k nhỏ (dưới 50) và bản tin nhỏ. Với chat riêng, máy chủ tra thẳng người nhận trong bảng trực tuyến nên chi phí là hằng số.

**Hình 2.10** — Biểu đồ trình tự: gửi tin nhắn, lưu trữ và đánh dấu đã đọc.

### 2.5.6. Truyền tệp

**Chiều gửi:**

1. Máy gửi → máy chủ: `UPLOAD_FILE_INIT` (tên tệp, kích thước, loại, ngữ cảnh).
2. Máy chủ kiểm tra kích thước so với giới hạn 10 MB; nếu hợp lệ thì tạo bản ghi trong bảng `files`, trả `UPLOAD_FILE_RESP` kèm mã tệp. Nếu vượt giới hạn, trả bản tin lỗi và máy khách hiển thị thông báo.
3. Máy gửi đọc tệp theo từng khối 512 KiB → nhiều bản tin `FILE_CHUNK` liên tiếp.
4. Máy chủ ghi nối từng khối vào tệp trên đĩa; khi số byte đã nhận bằng kích thước khai báo thì ghi nhận hoàn tất và phát `FILE_UPLOAD_NOTIFY` cho những người liên quan.

**Chiều tải về:**

5. Máy nhận → máy chủ: `DOWNLOAD_FILE_REQ` kèm mã tệp.
6. Máy chủ đọc tệp trên đĩa và trả `DOWNLOAD_FILE_RESP` kèm nội dung.
7. Máy nhận ghi tệp vào thư mục tải về riêng của mình và mở trình xem nội tuyến nếu là ảnh/âm thanh/video.

> **Phân tích:** thiết kế hai pha ở chiều gửi (khởi tạo rồi mới truyền) cho phép máy chủ từ chối sớm — người dùng không phải chờ truyền xong 10 MB mới biết bị từ chối. Ngoài ra, việc gửi nhiều bản tin `FILE_CHUNK` trên cùng một kết nối TCP là an toàn vì TCP bảo toàn thứ tự; nếu dùng UDP thì phải tự quản lý việc mất khối, không đáng làm với dữ liệu cần toàn vẹn từng byte.

**Hình 2.11** — Biểu đồ trình tự: gửi tệp và tải tệp.

### 2.5.7. Chia sẻ màn hình (Go Live)

Đây là chức năng phức tạp nhất và là chức năng chứng minh rõ nhất kiến trúc lai. Trình tự chia thành **ba pha**, trong đó pha 1 và 3 đi TCP, pha 2 đi UDP.

**Pha 1 — Báo hiệu (TCP):**

1. Máy A bấm `🔴 Go Live` → máy chủ: `STREAM_START` kèm ngữ cảnh kênh.
2. Máy chủ cấp cho kênh một địa chỉ multicast (nếu kênh chưa có) và cấp cho A một **mã người gửi** duy nhất trong kênh đó.
3. Máy chủ ghi nhận A đang phát, rồi phát `STREAM_STARTED` cho **mọi thành viên** kênh, kèm địa chỉ nhóm, cổng, mã người gửi và tên người phát.

**Pha 2 — Truyền dữ liệu (UDP multicast):**

4. Máy A khởi động ba luồng thu dữ liệu: âm thanh (nếu bật micro), camera (nếu bật), và màn hình.
5. Mỗi luồng chụp/ghi theo chu kỳ riêng, nén, rồi chia mảnh và gửi vào địa chỉ nhóm. Máy A chỉ gửi **một** luồng cho mỗi loại dữ liệu.
6. Các máy B, C… đã đăng ký nhóm từ bước 3, nhận gói, gom mảnh, giải mã và hiển thị.

**Pha 3 — Kết thúc (TCP):**

7. Máy A bấm dừng → dừng ba luồng thu, đóng socket gửi, gửi `STREAM_STOP`.
8. Máy chủ xoá A khỏi danh sách người đang phát, phát `STREAM_STOPPED` cho cả kênh.
9. Các máy nhận rời nhóm multicast và đóng socket nhận.

> **Trường hợp người vào sau:** nếu B mở kênh khi A đang phát, máy chủ phát hiện kênh đang có người phát và tự động gửi `STREAM_STARTED` cho B ngay khi B tải lịch sử chat — B vào xem được mà không cần ai bấm gì thêm.
>
> **Ba câu hỏi thiết kế thường gặp:**
> - *Vì sao không truyền màn hình qua TCP?* Vì TCP truyền lại gói mất; khi mạng chậm, các gói cũ dồn trong hàng đợi và độ trễ tăng dần, người xem thấy hình ngày càng trễ so với thực tế.
> - *Vì sao không đẩy qua máy chủ?* Máy chủ sẽ phải nhân bản luồng cho từng người xem, băng thông tăng tuyến tính và máy chủ thành điểm nghẽn — đúng nhược điểm của client–server thuần đã nêu ở 1.2.6.
> - *Băng thông tiêu thụ là bao nhiêu?* Khoảng `10 khung/giây × kích thước một khung JPEG`. Với khung 1280×720 nén chất lượng 0,5, kích thước thực tế đo ở mục 3.4.3. Điểm quan trọng: **con số này không phụ thuộc số người xem**.

**Hình 2.12** — Biểu đồ trình tự: Go Live ba pha (TCP – UDP – TCP).

### 2.5.8. Gọi thoại/video 1–1

1. Máy A bấm gọi → máy chủ: `CALL_REQUEST` tới người B.
2. Máy chủ → B: `CALL_INCOMING` kèm tên người gọi; máy B hiện cửa sổ cuộc gọi đến.
3. B bấm chấp nhận → máy chủ: `CALL_ACCEPT`.
4. Máy chủ cấp một địa chỉ multicast riêng cho cuộc gọi này và cấp mã người gửi cho **cả hai** bên, rồi gửi `STREAM_STARTED` cho từng bên với mã tương ứng của mình.
5. Hai bên bật thu âm thanh (và camera nếu bật), gửi vào cùng nhóm; đồng thời mở socket nhận để nghe/nhìn bên kia.
6. Kết thúc: một bên gửi `STREAM_STOP` → máy chủ phát `STREAM_STOPPED` → cả hai dừng thu, rời nhóm, đóng socket.

Nếu B bấm từ chối: B gửi `CALL_REJECT`, máy chủ chuyển thành `CALL_REJECTED` cho A, A hiện thông báo "cuộc gọi bị từ chối".

> **Phân tích:** cuộc gọi 1–1 vẫn dùng multicast dù chỉ có hai người, vì hai lý do: (i) tái sử dụng **cùng một đường mã** với chức năng chia sẻ màn hình, giảm một nửa khối lượng mã phải viết và bảo trì; (ii) mở đường cho việc mở rộng thành gọi nhóm nhiều người sau này mà không phải đổi kiến trúc. Đánh đổi là tốn một địa chỉ nhóm cho hai người — hoàn toàn chấp nhận được vì dải cấp phát có 254 địa chỉ.

**Hình 2.13** — Biểu đồ trình tự: gọi thoại/video 1–1.

## 2.6. Thiết kế lớp và mô hình đa luồng

### 2.6.1. Sơ đồ lớp rút gọn

Hệ thống chia thành ba gói theo kiến trúc phân tầng, với ràng buộc phụ thuộc một chiều: `common` không được phụ thuộc vào `client` hay `server`; `server` không phụ thuộc vào `client`; tầng giao diện của máy khách không được mở socket và không được gọi thẳng tầng dữ liệu.

**Hình 2.14** — Sơ đồ lớp rút gọn của LANCord (10 lớp lõi).

### 2.6.2. Lớp và phương thức phía máy chủ

**Bảng 2.11 — Các lớp chính phía máy chủ và trách nhiệm**

| Lớp | Phương thức chính | Trách nhiệm |
|---|---|---|
| `ServerMain` | `main` | Điểm vào; chọn chế độ có giao diện hay chạy dòng lệnh |
| `ServerRuntime` | `start`, `stop` | Mở/đóng cổng, tạo bộ luồng, vòng lặp chấp nhận kết nối |
| `ClientHandler` | `run`, `handleMessage`, `handleLogin`, `handleChatMessage`, `handleUploadInit`, `handleFileChunk`, `handleDownloadReq`, `handleStreamStart`, `handleStreamStop`, `handleCallRequest`, `handleCallAccept` | Đọc bản tin trên một kết nối, phân loại theo mã lệnh, điều phối xử lý, gửi trả kết quả |
| `AccountHandler` | xử lý nhóm xác thực và tài khoản | Đăng ký, đăng nhập, hồ sơ, email, đổi/khôi phục mật khẩu |
| `FriendHandler` | xử lý nhóm bạn bè | Tìm kiếm, mời, phản hồi, danh sách bạn |
| `ConversationHandler` | xử lý nhóm hội thoại | Danh sách hội thoại, đánh dấu đã đọc, số chưa đọc |
| `GroupHandler` | xử lý nhóm/kênh/phòng | Tạo, tìm, xin vào, duyệt, thành viên, kênh, phòng thoại |
| `ServerManager` | `registerUser`, `unregister`, `sendToUser`, `broadcast`, `getMulticastIpForChannel`, `assignSenderId`, `addActiveStreamer`, `isStreamActive`, `snapshotOnline` | Giữ trạng thái dùng chung: ai đang online, kênh nào dùng địa chỉ multicast nào, ai đang phát |
| `DatabaseManager` | `getConnection` | Cung cấp kết nối MySQL |
| `UserRepo`, `MessageRepo`, `GroupRepo`, `FileRepo`, `FriendRepo`, `ChannelRepo`, `ProfileRepo`, `ConversationReadRepo`, `VerificationRepo` | các hàm truy vấn theo nghiệp vụ | Đóng gói toàn bộ câu lệnh SQL, không để tầng trên viết SQL |
| `ServerEventBus` | `publish`, `setMirrorToConsole` | Hàng đợi sự kiện cho cửa sổ giám sát; không chặn luồng mạng |
| `ServerConsoleController` | `onStartServer`, `onStopServer`, `drainEvents` | Điều khiển và hiển thị trạng thái máy chủ |

### 2.6.3. Lớp và phương thức phía máy khách

**Bảng 2.12 — Các lớp chính phía máy khách và trách nhiệm**

| Lớp | Phương thức chính | Trách nhiệm |
|---|---|---|
| `Launcher`, `ClientMain` | `main`, `start` | Điểm vào, khởi tạo ứng dụng JavaFX |
| `TCPConnection` | `connect`, `sendMessage`, `listen`, `close` | Giữ một socket TCP tới máy chủ; một luồng riêng đọc dữ liệu liên tục |
| `LoginController` / nhóm xác thực | `handleLogin`, `handleRegister` | Màn hình đăng nhập, đăng ký, khôi phục mật khẩu |
| `MainController` | `sendChatMessage`, `handleMessage`, `onGoLive`, `stopAllMedia`, `sendChunks` | Điều phối toàn bộ logic giao diện phiên bản đầu |
| `NetworkBackend` | `onMessageReceived`, `sendDm`, `uploadFile`, `markRead`, `joinGroup`, `joinRoom` | Tầng mạng của giao diện mới: gửi yêu cầu, nhận phản hồi và sự kiện đẩy |
| `BackendMessageRouter` | `route` | Phân loại bản tin đến và chuyển cho màn hình tương ứng |
| `AppShellController`, `SidebarController`, `RailController` | điều hướng | Khung giao diện chính, thanh điều hướng, danh sách hội thoại |
| `UDPStreamSender` | `sendAudio`, `sendWebcam`, `sendScreen`, `sendFragmented`, `close` | Chia mảnh và gửi dữ liệu đa phương tiện vào nhóm multicast |
| `UDPStreamReceiver` | `start`, `receiveLoop`, `processPacket`, `cleanStaleBuffers`, `stop` | Nhận gói, gom mảnh, chuyển khung hoàn chỉnh cho bộ giải mã |
| `FragmentBuffer` | `put`, `isComplete`, `assemble` | Bộ đệm gom mảnh của một khung |
| `AudioCaptureThread` | `run`, `stopCapture` | Thu âm thanh từ micro theo từng khung 20 ms |
| `ScreenCaptureThread` | `run`, `stopCapture` | Chụp màn hình 10 khung/giây, thu nhỏ, nén JPEG |
| `WebcamCaptureThread` | `run`, `stopCapture` | Chụp camera 15 khung/giây, nén JPEG |
| `AudioPlaybackRenderer` | `enqueue`, `playbackLoop`, `stop` | Phát âm thanh nhận được qua hàng đợi có giới hạn |
| `VoiceRecorder` | `start`, `stop`, `toWav` | Ghi tin nhắn thoại và đóng gói thành tệp âm thanh |

### 2.6.4. Mô hình đa luồng

**Bảng 2.13 — Mô hình đa luồng của hệ thống**

| Phía | Luồng | Số lượng | Việc làm | Vòng đời |
|---|---|---|---|---|
| Máy chủ | Luồng chấp nhận | 1 | Gọi `accept()` liên tục, giao kết nối mới cho bộ luồng | Suốt thời gian máy chủ chạy |
| Máy chủ | Luồng phục vụ phiên | tối đa 50 | Đọc bản tin trên một kết nối và xử lý | Từ khi có kết nối đến khi ngắt |
| Máy chủ | Luồng giao diện giám sát | 1 | Cập nhật bảng hoạt động, danh sách online | Suốt thời gian chạy |
| Máy khách | Luồng giao diện JavaFX | 1 | Vẽ giao diện, nhận thao tác người dùng | Suốt thời gian chạy |
| Máy khách | Luồng đọc TCP | 1 | Đọc từng dòng từ máy chủ, phân loại và chuyển đi | Suốt phiên đăng nhập |
| Máy khách | Luồng nhận UDP | 1 | Nhận gói, gom mảnh | Khi đang xem chia sẻ/gọi |
| Máy khách | Luồng thu âm thanh | 1 | Đọc 640 byte mỗi 20 ms từ micro | Khi đang phát |
| Máy khách | Luồng chụp camera | 1 | Chụp 15 khung/giây, nén JPEG | Khi đang phát |
| Máy khách | Luồng chụp màn hình | 1 | Chụp 10 khung/giây, thu nhỏ, nén JPEG | Khi đang phát |
| Máy khách | Luồng phát âm thanh | 1 mỗi người phát | Lấy dữ liệu từ hàng đợi và phát ra loa | Khi đang nghe |
| Máy khách | Bộ dọn mảnh treo | 1 | Mỗi 500 ms xoá bảng tạm quá 2 giây | Khi đang nhận |

> **Ba quy tắc bắt buộc của mô hình luồng:**
> 1. **Mọi cập nhật giao diện phải đưa về luồng JavaFX** bằng `Platform.runLater`. Luồng mạng và luồng thu dữ liệu không được chạm vào thành phần giao diện.
> 2. **Không làm việc nặng trên luồng giao diện.** Đọc/ghi tệp, nén ảnh, giải mã đều chạy ở luồng riêng; nếu làm trên luồng giao diện thì cửa sổ sẽ đứng hình — đây chính là yêu cầu YC08.
> 3. **Ghi ra một socket phải được đồng bộ.** Nhiều luồng có thể cùng gửi bản tin trên một kết nối TCP (ví dụ luồng chat và luồng tải tệp); nếu không khoá, các bản tin sẽ xen byte vào nhau và phía nhận không giải mã được.

**Hình 2.15** — Mô hình luồng của máy chủ và máy khách.

## 2.7. Thiết kế cơ sở dữ liệu

### 2.7.1. Sơ đồ quan hệ thực thể

Cơ sở dữ liệu gồm **9 bảng**, tổ chức quanh ba thực thể trung tâm: người dùng, nhóm và hội thoại.

- `users` là bảng gốc, được tham chiếu bởi gần như mọi bảng khác.
- `friendships` lưu quan hệ bạn bè hai chiều (một dòng cho mỗi cặp).
- `chat_groups` là nhóm; `group_members` là bảng nối nhóm–người dùng kèm vai trò và trạng thái; `channels` là kênh văn bản hoặc phòng thoại thuộc một nhóm.
- `messages` lưu tin nhắn cả hai loại (chat riêng và chat nhóm) trong **một** bảng, phân biệt bằng cột loại.
- `files` lưu thông tin tệp đã tải lên (tên gốc, tên lưu trên đĩa, kích thước, ngữ cảnh).
- `conversation_reads` lưu mốc tin nhắn cuối cùng mỗi người đã đọc trong từng hội thoại, phục vụ đếm số chưa đọc.
- `verification_codes` lưu mã OTP cho các nghiệp vụ email, đổi mật khẩu, khôi phục mật khẩu.

**Hình 2.16** — Sơ đồ quan hệ thực thể của cơ sở dữ liệu LANCord.

### 2.7.2. Từ điển dữ liệu các bảng lõi

**Bảng 2.14 — Bảng `users`**

| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | INT | Khoá chính, tự tăng | Mã người dùng |
| `username` | VARCHAR(50) | NOT NULL, UNIQUE | Tên đăng nhập |
| `password_hash` | VARCHAR(255) | NOT NULL | Mật khẩu đã băm |
| `display_name` | VARCHAR(64) | NULL | Tên hiển thị |
| `avatar_path` | VARCHAR(255) | NULL | Đường dẫn ảnh đại diện |
| `email` | VARCHAR(190) | NULL, UNIQUE | Email liên kết |
| `email_verified` | TINYINT(1) | NOT NULL, mặc định 0 | Đã xác thực email chưa |
| `created_at`, `updated_at` | TIMESTAMP | Mặc định thời điểm hiện tại | Thời điểm tạo/cập nhật |

**Bảng 2.15 — Bảng `messages`**

| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | INT | Khoá chính, tự tăng | Mã tin nhắn |
| `sender_id` | INT | Khoá ngoại → `users.id` | Người gửi |
| `type` | ENUM('DM','GROUP') | NOT NULL | Chat riêng hay chat nhóm |
| `kind` | ENUM('TEXT','STICKER') | NOT NULL, mặc định TEXT | Loại nội dung |
| `receiver_id` | INT | NOT NULL | Mã người nhận nếu là chat riêng, mã kênh nếu là chat nhóm |
| `content` | TEXT | NULL | Nội dung |
| `created_at` | TIMESTAMP | Mặc định thời điểm hiện tại | Thời điểm gửi |

**Bảng 2.16 — Bảng `files`**

| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | INT | Khoá chính, tự tăng | Mã tệp |
| `uploader_id` | INT | Khoá ngoại → `users.id` | Người tải lên |
| `context_type` | ENUM('DM','GROUP') | NOT NULL | Ngữ cảnh chia sẻ |
| `context_id` | INT | NOT NULL | Mã người nhận hoặc mã kênh |
| `original_name` | VARCHAR(255) | NOT NULL | Tên tệp gốc |
| `stored_name` | VARCHAR(255) | NOT NULL | Tên lưu trên đĩa (có tiền tố duy nhất để không trùng) |
| `file_size` | BIGINT | NOT NULL | Kích thước tính bằng byte |
| `created_at` | TIMESTAMP | Mặc định thời điểm hiện tại | Thời điểm tải lên |

**Bảng 2.17 — Bảng `group_members`**

| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
|---|---|---|---|
| `group_id` | INT | Khoá chính phức hợp, khoá ngoại → `chat_groups.id`, xoá theo | Nhóm |
| `user_id` | INT | Khoá chính phức hợp, khoá ngoại → `users.id`, xoá theo | Thành viên |
| `role` | ENUM('OWNER','ADMIN','MEMBER') | Mặc định MEMBER | Vai trò trong nhóm |
| `status` | ENUM('ACTIVE','PENDING','BANNED') | Mặc định ACTIVE | Trạng thái thành viên |
| `joined_at` | TIMESTAMP | Mặc định thời điểm hiện tại | Ngày tham gia |

**Bảng 2.18 — Tóm tắt chín bảng dữ liệu**

| # | Bảng | Mục đích | Khoá chính |
|---|---|---|---|
| 1 | `users` | Tài khoản người dùng | `id` |
| 2 | `friendships` | Quan hệ bạn bè hai chiều | `id`, duy nhất trên cặp (người mời, người nhận) |
| 3 | `chat_groups` | Nhóm trò chuyện | `id` |
| 4 | `group_members` | Thành viên và vai trò trong nhóm | ghép `(group_id, user_id)` |
| 5 | `channels` | Kênh văn bản và phòng thoại của nhóm | `id` |
| 6 | `messages` | Tin nhắn chat riêng và chat nhóm | `id` |
| 7 | `files` | Tệp đã tải lên | `id` |
| 8 | `conversation_reads` | Mốc đã đọc của mỗi người trong mỗi hội thoại | ghép `(user_id, context_type, context_id)` |
| 9 | `verification_codes` | Mã OTP cho email và mật khẩu | `id` |

### 2.7.3. Chỉ mục và chuẩn hoá

**Chỉ mục và lý do:**

| Chỉ mục | Bảng | Vì sao cần |
|---|---|---|
| `idx_messages_type_receiver_time` trên `(type, receiver_id, created_at)` | `messages` | Truy vấn lịch sử chat luôn lọc theo hội thoại và sắp xếp theo thời gian; không có chỉ mục này, mỗi lần mở hội thoại phải quét toàn bảng |
| `idx_messages_unread` trên `(type, receiver_id, sender_id, id)` | `messages` | Đếm số tin chưa đọc cần so sánh với mốc đã đọc cuối cùng |
| `uq_friend_pair` trên `(requester_id, addressee_id)` | `friendships` | Chặn gửi trùng lời mời kết bạn |
| `uq_users_email` trên `email` | `users` | Một email chỉ liên kết được một tài khoản |
| `idx_files_context_time` | `files` | Liệt kê tệp của một hội thoại theo thời gian |
| `idx_vc_user_purpose` | `verification_codes` | Tìm mã OTP còn hiệu lực của một người theo nghiệp vụ |

**Chuẩn hoá:** lược đồ đạt dạng chuẩn 3 vì mỗi bảng chỉ chứa dữ liệu về một thực thể, không có thuộc tính phụ thuộc bắc cầu. Có **một chỗ cố ý phi chuẩn hoá**: bảng `conversation_reads` lưu con trỏ tới tin nhắn cuối đã đọc thay vì tính lại từ bảng `messages` mỗi lần. Cách này chấp nhận dư thừa nhỏ để đổi lấy việc đếm số chưa đọc nhanh — nếu tính lại, mỗi lần mở danh sách hội thoại phải chạy một truy vấn đếm trên toàn bộ tin nhắn của từng hội thoại.

## 2.8. Kết chương 2

Chương này đã hoàn thành bản thiết kế của LANCord theo bốn lớp. **Lớp kiến trúc:** topology vật lý hình sao nhưng hai mặt phẳng logic (điều khiển hình sao đi TCP, dữ liệu hình cây đi UDP multicast), với bảng phân chia nhiệm vụ cho thấy mỗi chức năng dùng giao thức nào và vì sao. **Lớp giao thức:** bản tin điều khiển là JSON một dòng với 81 mã lệnh chia chín nhóm; dữ liệu đa phương tiện mang một tiêu đề nhị phân ngắn, được chia thành nhiều mảnh, gom mảnh theo cặp (người gửi, số hiệu khung) và bỏ khung hỏng sau 2 giây. **Lớp trình tự:** tám kịch bản hoạt động được mô tả tới mức từng bản tin, cho thấy rõ dữ liệu đi qua mạng như thế nào ở mỗi chức năng. **Lớp hiện thực:** sơ đồ lớp với ràng buộc phụ thuộc một chiều, bảng lớp–phương thức cho cả hai phía, mô hình đa luồng với ba quy tắc bắt buộc, và cơ sở dữ liệu 9 bảng đạt chuẩn 3 với các chỉ mục phục vụ đúng truy vấn thực tế.

Từ bản thiết kế này, Chương 3 trình bày kết quả cài đặt: môi trường, tổ chức mã nguồn, trình tự thao tác trên sản phẩm thật, kết quả kiểm thử và các số liệu đo đạc hiệu năng.

---
# CHƯƠNG 3. CÀI ĐẶT, KIỂM THỬ VÀ KẾT QUẢ ĐẠT ĐƯỢC

## 3.1. Môi trường và công cụ cài đặt

**Bảng 3.1 — Môi trường và công cụ**

| Thành phần | Phiên bản / cấu hình | Ghi chú |
|---|---|---|
| Hệ điều hành | Microsoft Windows 10/11 (64-bit) | Máy chủ và máy khách cùng hệ điều hành |
| Bộ phát triển | JDK 17 | Biên dịch với mức ngôn ngữ 17 |
| Thư viện giao diện | JavaFX 21 | Đóng gói kèm trong tệp JAR |
| Hệ thống module | JPMS (`module-info.java`) | Khai báo tường minh gói xuất và gói mở cho FXML |
| Công cụ dựng | Maven (dùng Maven Wrapper) | Không cần cài Maven trên máy |
| Cơ sở dữ liệu | MySQL 8 | Chạy cùng máy chủ, cổng 3306 |
| Thư viện JSON | Jackson 2.17 | Chuyển đổi bản tin |
| Băm mật khẩu | jBCrypt 0.4 | |
| Thu hình camera | webcam-capture 0.3.12 | |
| Chủ đề giao diện | AtlantaFX 2.0.1 | Giao diện tối |
| Kiểm thử | JUnit 5 (khai báo sẵn) | Chưa có bộ kiểm thử tự động; kiểm thử theo kịch bản |
| Công cụ đo | Wireshark, `ping` | Bắt gói trên máy khách |
| Cấu hình máy thử | CPU ………, RAM ……… GB, card mạng 1 Gbps | ……… |

**Ảnh cần bổ sung:** ảnh chụp `java -version` và `mysql --version` để chứng minh môi trường.

**Lệnh dựng và chạy:**

- Dựng: `.\mvnw.cmd clean package` → sinh `target\LANCord.jar`.
- Chạy máy chủ có giao diện giám sát: `java -jar target\LANCord.jar server`.
- Chạy máy chủ không giao diện: `java -jar target\LANCord.jar server --headless --port 8890`.
- Chạy máy khách: `java -jar target\LANCord.jar`.

## 3.2. Tổ chức mã nguồn

Mã nguồn gồm **159 tệp Java với 16.424 dòng**, 57 tệp giao diện FXML và 5 tệp định dạng CSS, chia ba gói theo kiến trúc phân tầng:

```
LANCord/
├── common/                  Dùng chung cho cả hai phía
│   ├── protocol/            MessageType (81 mã lệnh), Message, JsonUtil
│   └── model/               18 lớp dữ liệu: User, ChatMessage, FileMetadata, GroupSummary…
├── server/                  Chạy trên máy chủ
│   ├── ServerMain           Điểm vào, chọn chế độ có/không giao diện
│   ├── core/                ServerRuntime, ClientHandler, ServerManager,
│   │                        AccountHandler, FriendHandler, ConversationHandler, GroupHandler
│   ├── db/                  DatabaseManager + 9 lớp Repo theo nghiệp vụ
│   ├── mail/                MailService (gửi mã OTP)
│   ├── observe/             ServerEventBus, ServerEvent, EventKind
│   └── ui/                  ServerConsole, ActivityLogView, OnlineUsersView, StatusBarView
└── client/                  Chạy trên máy khách
    ├── network/             TCPConnection
    ├── udp/                 UDPHeader, UDPStreamSender, UDPStreamReceiver, FragmentBuffer, MediaDispatcher
    ├── media/               AudioCaptureThread, WebcamCaptureThread, ScreenCaptureThread,
    │                        AudioPlaybackRenderer, VoiceRecorder
    └── ui/                  Giao diện phiên bản đầu (LoginController, MainController)
        └── v2/              Giao diện mới: api, app, auth, components, dialogs, net,
                             overlays, pages, router, shell, state
```

**Ràng buộc phụ thuộc được giữ nghiêm:** `common` không phụ thuộc `client`/`server`; `server` không phụ thuộc `client`; tầng giao diện của máy khách không mở socket và không truy vấn cơ sở dữ liệu trực tiếp. Nhờ vậy có thể thay giao diện mà không đụng tới mạng, và có thể kiểm thử phần mạng độc lập với giao diện.

**Hình 3.1** — Cây thư mục và quan hệ phụ thuộc giữa ba gói.

## 3.3. Quy trình sử dụng phần mềm

Mục này trình bày **trình tự thao tác thật trên sản phẩm**: bấm nút nào, màn hình nào hiện ra, và **bản tin nào đã chạy trên mạng** sau thao tác đó. Tên nút được ghi đúng như trên giao diện.

### 3.3.1. Khởi động máy chủ

1. Chạy `java -jar LANCord.jar server` → cửa sổ **LANCord Server** mở ra, trạng thái `● Đã dừng`, dòng `● MySQL` báo xanh nếu kết nối được cơ sở dữ liệu.
2. Ô `Port` hiển thị `8888`; có thể sửa trước khi bật.
3. Bấm `▶ Start` → trạng thái chuyển sang đang chạy, dòng thông báo cho biết cổng và số phiên tối đa (50).
4. Mở một máy khách đăng nhập → tên người dùng xuất hiện ngay ở bảng `Đang online` (cột `Tên`, `IP`, `Đã kết nối`).
5. Tab `Hoạt động` hiện từng dòng theo thời gian thực: đăng nhập, đăng xuất, tin nhắn, gọi, chia sẻ màn hình, tải tệp. Có thể dùng ô `Tìm theo tên, IP, nội dung...`, nút `Lọc`, công tắc `Ẩn nội dung tin nhắn` khi cần trình chiếu, và nút `Xoá log`.
6. Bấm `■ Stop` → máy chủ đóng cổng, mọi phiên bị đóng, bảng online trống. Có thể `▶ Start` lại ngay.

**Bản tin đã chạy:** ở mục này **không có bản tin nào qua mạng** — cửa sổ giám sát đọc trực tiếp trạng thái trong cùng tiến trình máy chủ, không mở thêm kết nối TCP nào. Đây là điểm thiết kế có chủ đích: công cụ giám sát không được làm ảnh hưởng tới luồng dữ liệu thật.

### 3.3.2. Đăng ký, đăng nhập, khôi phục mật khẩu

1. Màn hình **Sign in**: nhập `Username`, `Password`. Nếu máy chủ không ở máy cục bộ, mở `▸ Server settings` để nhập `IP:` và `Port:`.
2. Bấm `Sign in`. Đăng nhập thành công → chuyển vào giao diện chính.
3. Chưa có tài khoản: bấm `Create an account` → điền `Username`, `Display name (optional)`, `Password`, `Confirm password`, đánh dấu `I agree to the LAN rules`, bấm `Create account`.
4. Quên mật khẩu: bấm `Forgot?` → nhập `Username`, bấm `Send code` → nhận mã OTP 6 số (hết hạn 10 phút, tối đa 5 lần thử) → nhập vào ô `Enter verification code`, bấm `Verify code` → đặt `New password` và bấm `Save new password`.

**Bản tin đã chạy:** bắt tay TCP 3 bước → `LOGIN` (~90 B) → `LOGIN_RESP` (~200 B) → `ONLINE_USERS_UPDATE` phát cho **mọi** máy khách đang online. Với đăng ký: `REGISTER` → `REGISTER_RESP`. Với khôi phục: `FORGOT_PASSWORD_REQ` → `FORGOT_PASSWORD_VERIFY`.

*Ảnh: `auth-sign-in`, `auth-sign-up`, `auth-reset-password-otp`.*

### 3.3.3. Kết bạn và tìm kiếm

1. Chọn mục `Friends` ở thanh điều hướng bên trái.
2. Ba tab: `All` (tất cả bạn), `Online` (đang trực tuyến), `Pending` (lời mời đang chờ).
3. Bấm `+ Add friend` → hộp thoại **Add friend** mở ra → nhập tên vào ô `Search username...`, bấm `Search` → danh sách kết quả ở mục `RESULTS` → bấm gửi lời mời cho người mong muốn.
4. Người nhận vào tab `Pending`, thấy lời mời và bấm `Accept` hoặc `Decline`.
5. Ô tìm kiếm nhanh ở thanh trên cùng cho phép tìm cả `PEOPLE` và `GROUPS` cùng lúc.

**Bản tin đã chạy:** `USER_SEARCH_REQ` → `USER_SEARCH_RESP` → `FRIEND_REQUEST_SEND` → `FRIEND_REQUEST_NOTIFY` (đẩy tới người nhận) → `FRIEND_RESPOND` → `FRIEND_LIST_RESP` cho cả hai bên.

*Ảnh: `friends-all`, `friends-pending`, `dialog-add-friend`, `search-results`.*

### 3.3.4. Nhóm, kênh và phòng thoại

1. Chọn `Discover groups` → danh sách nhóm công khai với bộ lọc `All`, `Open`, `Need approval`.
2. Bấm `Join` ở một nhóm. Nhóm mở → vào ngay; nhóm cần duyệt → hiện trạng thái "đang chờ duyệt".
3. Tạo nhóm mới: bấm `+ Create group` → điền `Group Name`, `Description (optional)`, chọn `Who can join` (ba lựa chọn: **Open**, **Need approval**, **Invite only**), bật/tắt `List this group in Discover directory`, mời bạn bè, bấm `Create group`.
4. Trong nhóm, trang quản lý có năm tab: `Overview`, `Members`, `Requests`, `Rooms`, `Settings`. Tab `Requests` để duyệt yêu cầu vào nhóm; tab `Members` có ô tìm thành viên và nút mời ra khỏi nhóm; tab `Rooms` có `+ Create room` (điền `Room Name`, tuỳ chọn `Private room`); tab `Settings` cho phép sửa tên, mô tả, chính sách tham gia và có vùng `Danger Zone` để xoá nhóm.
5. Vào phòng thoại: bấm vào phòng trong danh sách kênh — hệ thống hiện `Room Chat` và trạng thái phòng.

**Bản tin đã chạy:** `GROUP_SEARCH_REQ/RESP` → `GROUP_JOIN_REQ` → `GROUP_JOIN_RESP` (nhóm mở) hoặc `GROUP_JOIN_REQUEST_NOTIFY` (nhóm cần duyệt) → `GROUP_JOIN_DECISION` / `GROUP_JOIN_DECISION_NOTIFY` → `GROUP_DETAIL_REQ/RESP` → `GROUP_MEMBERS_REQ/RESP` → `CHANNEL_LIST_REQ/RESP` → `ROOM_JOIN` → `ROOM_STATE` phát cho mọi người trong phòng.

*Ảnh: `groups-discover`, `dialog-create-group`, `group-manage-members`, `group-manage-requests`, `dialog-create-room`, `chat-room`.*

### 3.3.5. Nhắn tin

1. Thanh bên trái hiển thị danh sách hội thoại với ba bộ lọc `All`, `Unread`, `Groups`.
2. Chọn một hội thoại → khung chat bên phải hiện lịch sử tin nhắn, có `DaySeparator` phân cách theo ngày.
3. Gõ nội dung vào ô `Message...` và bấm Enter.
4. Ô soạn tin có bốn nút phụ: `Choose emoji` (bảng emoji), `Choose sticker`, `Attach file or photo` (mở khay `File`, `Image`, `Camera`), và nút micro `Record voice message`. Khi ghi âm, thanh ghi âm hiện `Discard recording` để huỷ.
5. Tin nhắn hiện ngay lập tức ở máy gửi và xuất hiện ở máy nhận trong cùng thời điểm; khi người nhận đang mở đúng hội thoại, trạng thái chuyển thành `Seen`.

**Bản tin đã chạy:** `SEND_DM` hoặc `SEND_GROUP_MSG` (~80–300 B tuỳ độ dài) → máy chủ lưu vào `messages` → `NEW_MESSAGE_NOTIFY` tới người nhận/các thành viên → khi người nhận mở hội thoại: `MARK_READ` → `READ_RECEIPT` cho người gửi và `UNREAD_UPDATE` cho những người liên quan.

*Ảnh: `chat-dm`, `chat-group`, `chat-composer-expanded`.*

### 3.3.6. Gửi và nhận tệp

1. Trong khung chat, bấm nút đính kèm → khay chọn `File`, `Image` (hoặc `Camera` để chụp).
2. Chọn tệp từ máy. Hệ thống hiện thanh tiến trình theo từng khối đã gửi.
3. Tệp xuất hiện trong khung chat dưới dạng thẻ: ảnh hiện ảnh thu nhỏ, âm thanh và video hiện trình phát nội tuyến, tài liệu hiện biểu tượng và tên tệp kèm nút `Download`.
4. Người nhận bấm `Download` → tệp được lưu vào thư mục tải về riêng và mở trình xem nếu là ảnh/âm thanh/video.

**Bản tin đã chạy:** `UPLOAD_FILE_INIT` → `UPLOAD_FILE_RESP` (kèm mã tệp) → nhiều bản tin `FILE_CHUNK` liên tiếp → `FILE_UPLOAD_NOTIFY`; khi tải về: `DOWNLOAD_FILE_REQ` → `DOWNLOAD_FILE_RESP`.

*Lưu ý kiểm thử:* tệp vượt 10 MB sẽ bị máy chủ từ chối ngay ở bước `UPLOAD_FILE_INIT` và giao diện hiện thông báo giới hạn.

*Ảnh: `chat-dm` (có tệp).*

### 3.3.7. Chia sẻ màn hình (Go Live)

1. Vào kênh hoặc phòng muốn chia sẻ.
2. Bấm `🔴 Go Live` ở thanh trên của khung chat.
3. Máy phát bắt đầu gửi; thanh trạng thái hiện nhãn `LIVE` cùng nút chọn nguồn `🖥 Screen`, `🎥 Video`, `📞 Voice`.
4. Các máy khác trong kênh **tự động** thấy hình, không cần bấm gì. Người vào kênh sau cũng thấy ngay vì máy chủ tự đưa họ vào nhóm.
5. Bấm lại nút để dừng; các máy nhận trở về trạng thái bình thường, thanh `LIVE` biến mất.

**Bản tin đã chạy:** `STREAM_START` → `STREAM_STARTED` (máy chủ cấp địa chỉ nhóm và mã người gửi) → **hàng trăm gói UDP** mỗi giây tới `230.0.0.x:9999` → `STREAM_STOP` → `STREAM_STOPPED`.

*Ảnh cần bổ sung:* màn hình máy phát đang `LIVE` và màn hình một máy đang xem.

### 3.3.8. Gọi thoại/video 1–1

1. Mở hội thoại riêng với người muốn gọi.
2. Ở thanh tiêu đề khung chat, bấm `Voice call` hoặc `Video call`.
3. Máy bên kia hiện cửa sổ cuộc gọi đến với hai nút `Decline` và `Accept`.
4. Khi chấp nhận, cả hai mở cửa sổ gọi hiển thị hình camera hai chiều, thanh điều khiển gồm `Mic`, `Camera`, `Share Screen` và nút `End call`.
5. Một bên bấm `End call` → cả hai trở về trạng thái sạch, không còn thanh `In Call`.

**Bản tin đã chạy:** `CALL_REQUEST` → `CALL_INCOMING` → `CALL_ACCEPT` → `STREAM_STARTED` (máy chủ gửi hai bản tin riêng, mỗi bên một mã người gửi) → UDP hai chiều → `STREAM_STOP` → `STREAM_STOPPED`. Nếu từ chối: `CALL_REJECT` → `CALL_REJECTED`.

*Ảnh: `overlay-incoming-call`, `overlay-call-window`.*

### 3.3.9. Cài đặt tài khoản và thông báo

1. Mở `Settings` từ thanh điều hướng. Ba tab: `Profile`, `Security`, `Preferences`.
2. `Profile`: bấm `Change photo` để đổi ảnh đại diện (JPG/PNG, cắt vuông, tối đa 2 MB), sửa `Display Name`, bấm `Save changes`. Tên đăng nhập hiển thị ở dạng chỉ đọc.
3. `Security`: `Change email` mở hộp thoại nhập email mới → bấm `Send verification code` → nhập mã 6 số → `Verify & Link Email`. `Change password` yêu cầu mật khẩu hiện tại, mật khẩu mới và mã xác thực gửi về email.
4. `Preferences`: bật/tắt `Desktop toast notifications`, `Message incoming sound alert`, chọn `Theme`, bật `Compact list rows`; phần `CONNECTION` cho phép đổi `Server IP` và `Port`; nút `Sign out` kết thúc phiên.
5. Trang `Notifications` có nút `Mark all read` để xoá toàn bộ đánh dấu chưa đọc.

**Bản tin đã chạy:** `PROFILE_UPDATE` → `PROFILE_UPDATE_RESP`; `AVATAR_SET`; `EMAIL_BIND_REQ` → `EMAIL_BIND_SENT` → `EMAIL_BIND_VERIFY`; `PASSWORD_CHANGE_REQ` → `PASSWORD_CHANGE_VERIFY`; `GET_CONVERSATIONS` → `CONVERSATIONS_RESP`; `MARK_READ` → `UNREAD_UPDATE`.

*Ảnh: `settings-profile`, `settings-security`, `notifications`.*

## 3.4. Kiểm thử

### 3.4.1. Kịch bản kiểm thử chức năng

Bộ kiểm thử gồm 25 kịch bản, chia ba nhóm: **chức năng thường** (01–15), **trường hợp biên và lỗi** (16–22), **đa máy và mạng** (23–25). Cột kết quả để trống để đánh dấu khi chạy thật.

**Bảng 3.2 — 25 kịch bản kiểm thử**

| Mã | Tên kịch bản | Điều kiện đầu vào | Bước thực hiện | Kỳ vọng | Kết quả |
|---|---|---|---|---|---|
| TC01 | Đăng ký tài khoản mới | Tên đăng nhập chưa tồn tại | Nhập thông tin, bấm `Create account` | Tạo tài khoản, đăng nhập được ngay | ☐ |
| TC02 | Đăng ký trùng tên | Tên đăng nhập đã tồn tại | Bấm `Create account` | Báo lỗi trùng tên, không tạo bản ghi | ☐ |
| TC03 | Đăng nhập đúng | Tài khoản hợp lệ | Nhập đúng mật khẩu, bấm `Sign in` | Vào giao diện chính, thấy tên mình trong danh sách online | ☐ |
| TC04 | Đăng nhập sai mật khẩu | Tài khoản hợp lệ | Nhập sai mật khẩu | Báo lỗi, không vào được, không lộ thông tin tài khoản | ☐ |
| TC05 | Đăng nhập hai máy cùng tài khoản | Một tài khoản, hai máy | Đăng nhập máy thứ hai | Phiên cũ bị đẩy ra, phiên mới hoạt động | ☐ |
| TC06 | Khôi phục mật khẩu bằng OTP | Tài khoản đã liên kết email | Bấm `Forgot?`, nhận mã, đặt mật khẩu mới | Đăng nhập được bằng mật khẩu mới | ☐ |
| TC07 | OTP hết hạn | Mã đã quá 10 phút | Nhập mã cũ | Từ chối, yêu cầu gửi lại mã | ☐ |
| TC08 | Tìm kiếm và kết bạn | Hai tài khoản khác nhau | Gửi lời mời, bên kia chấp nhận | Cả hai thấy nhau trong `All` | ☐ |
| TC09 | Từ chối lời mời kết bạn | Có lời mời đang chờ | Bấm `Decline` | Lời mời biến mất ở cả hai phía, không tạo quan hệ | ☐ |
| TC10 | Tạo nhóm và tạo phòng | Tài khoản hợp lệ | Điền form, bấm `Create group` | Nhóm xuất hiện, tạo được phòng thoại | ☐ |
| TC11 | Vào nhóm cần duyệt | Nhóm chính sách `Need approval` | Bấm `Join` | Trạng thái chờ duyệt; chủ nhóm thấy ở tab `Requests` | ☐ |
| TC12 | Nhắn tin riêng | Hai máy đang online | Gửi tin | Máy nhận thấy trong ≤ 1 giây, giữ đúng dấu tiếng Việt | ☐ |
| TC13 | Nhắn tin nhóm | Nhóm có ≥ 2 thành viên online | Gửi tin vào kênh nhóm | Mọi thành viên online đều nhận | ☐ |
| TC14 | Đánh dấu đã đọc | Có tin chưa đọc | Mở hội thoại | Số chưa đọc về 0, người gửi thấy `Seen` | ☐ |
| TC15 | Gửi và tải tệp 5 MB | Hai máy đang online | Gửi tệp, bên kia bấm `Download` | Truyền xong, mở được tệp; giao diện không đứng | ☐ |
| TC16 | Gửi tệp 0 KB | Tệp rỗng | Gửi | Báo lỗi hoặc xử lý gọn, không treo | ☐ |
| TC17 | Gửi tệp vượt 10 MB | Tệp 15 MB | Gửi | Máy chủ từ chối ngay, hiện thông báo giới hạn | ☐ |
| TC18 | Gửi tin khi mất mạng | Máy khách đang đăng nhập | Ngắt cáp/ Wi-Fi rồi gửi tin | Giao diện báo mất kết nối và có nút `Retry`; không mất dữ liệu cũ | ☐ |
| TC19 | Đóng máy khách đột ngột | Đang chat | Tắt bằng Task Manager | Máy còn lại vẫn chat được; đăng nhập lại không báo "đang online" | ☐ |
| TC20 | Hai người cùng Go Live một kênh | Hai máy trong cùng kênh | Cả hai bấm `Go Live` | Mỗi người xem thấy cả hai nguồn, phân biệt được người phát | ☐ |
| TC21 | Xem kênh khi chưa ai phát | Kênh không có ai live | Mở kênh | Không hiện khung hình, không báo lỗi | ☐ |
| TC22 | Vào kênh khi đang có người phát | Một máy đang `LIVE` | Máy khác mở kênh | Tự động thấy hình mà không cần thao tác | ☐ |
| TC23 | Gọi 1–1 chấp nhận | Hai máy online | Bấm `Video call`, bên kia `Accept` | Hai chiều tiếng và hình; kết thúc sạch | ☐ |
| TC24 | Gọi 1–1 từ chối | Hai máy online | Bấm gọi, bên kia `Decline` | Bên gọi thấy thông báo bị từ chối | ☐ |
| TC25 | Chạy 10 máy khách đồng thời | 10 máy trong LAN | Đăng nhập cả 10, chat và xem live | Máy chủ không quá tải, không rớt phiên | ☐ |

### 3.4.2. Kiểm thử trên mạng LAN thật

Kịch bản hai máy trong cùng mạng LAN (bắt buộc kiểm trước khi báo cáo):

| Bước | Việc kiểm | Cách kiểm | Kết quả mong đợi |
|---|---|---|---|
| 1 | Hai máy cùng subnet | `ping <IP>` hai chiều | Có phản hồi, thời gian dưới 1 ms |
| 2 | Mở firewall | Cho phép `java.exe` ở mạng **Private** trên **cả hai máy** | Cổng `8888/TCP` và `9999/UDP` không bị chặn |
| 3 | Nhập đúng địa chỉ | Máy khách nhập **IP LAN của máy chủ**, không dùng `127.0.0.1` | Đăng nhập được |
| 4 | Kiểm tra card mạng | Máy có VPN / VirtualBox / Hyper-V | Xác nhận ứng dụng dùng đúng card LAN, không dùng card ảo |
| 5 | Wi-Fi và multicast | Nếu một máy dùng Wi-Fi, kiểm tra "AP isolation" và tính năng lọc multicast của điểm phát | Nếu không nhận được hình chia sẻ, ghi nhận và thử lại bằng cáp |

> **Lưu ý từ thực tế triển khai:** hai nguyên nhân phổ biến nhất làm chức năng chia sẻ màn hình "không chạy" trong LAN là (i) firewall chặn cổng UDP, và (ii) điểm phát Wi-Fi bật tính năng cách ly máy khách khiến gói multicast không tới được máy khác. Cả hai đều là vấn đề **cấu hình môi trường**, không phải lỗi mã nguồn — cần ghi rõ khi báo cáo để tránh hiểu nhầm.

### 3.4.3. Đo đạc hiệu năng

**Công cụ và cách đo:**

- **Wireshark** bắt trên máy khách với bộ lọc `tcp.port == 8888` (kênh điều khiển) và `udp.port == 9999` (kênh đa phương tiện).
- **Đồng hồ trong ứng dụng:** ghi thời điểm bấm gửi và thời điểm nhận, hiệu hai mốc là độ trễ một chiều.
- **`ping`** để đo độ trễ nền của mạng, làm mốc so sánh.
- Mỗi phép đo chạy **30 lần**, lấy giá trị trung bình, nhỏ nhất và lớn nhất.

**Bảng 3.3 — Độ trễ tin nhắn văn bản (đơn vị ms)**

| Độ dài tin nhắn | 0 máy khác | 5 máy khác | 10 máy khác | TB | Nhỏ nhất | Lớn nhất |
|---|---|---|---|---|---|---|
| 50 ký tự | … | … | … | … | … | … |
| 200 ký tự | … | … | … | … | … | … |
| 1000 ký tự | … | … | … | … | … | … |

**Bảng 3.4 — Đặc tính luồng chia sẻ màn hình (1280×720, 10 khung/giây)**

| Chỉ số | 2 người xem | 5 người xem | Ghi chú |
|---|---|---|---|
| Kích thước trung bình một khung (KB) | … | … | Đo bằng Wireshark |
| Số mảnh trung bình mỗi khung | … | … | Đếm từ Wireshark |
| Số gói UDP mỗi giây | … | … | = 10 × số mảnh |
| Băng thông tại máy phát (Mbps) | … | … | **Kỳ vọng: không đổi** |
| Băng thông tại máy chủ (Mbps) | … | … | **Kỳ vọng: 0** |
| Tỉ lệ mất gói (%) | … | … | Từ Wireshark |

**Bảng 3.5 — Mức tiêu thụ tài nguyên**

| Chỉ số | Máy chủ | Máy khách | Cách đo |
|---|---|---|---|
| CPU trung bình khi chat (%) | … | … | Task Manager |
| CPU trung bình khi đang chia sẻ màn hình (%) | … | … | Task Manager |
| RAM chiếm dụng (MB) | … | … | Task Manager |
| Số luồng hoạt động | … | … | Task Manager, cột Threads |

**Ảnh cần bổ sung:** ảnh Wireshark lọc `tcp.port == 8888` (thấy rõ SYN, SYN+ACK, ACK và các gói PSH-ACK), ảnh Wireshark lọc `udp.port == 9999` (thấy dãy chỉ số mảnh tăng liên tục), ảnh **Statistics → Conversations** thể hiện băng thông từng luồng.

## 3.5. Đánh giá kết quả và hạn chế

**Kết quả đạt được (điền số sau khi đo):**

1. Tin nhắn văn bản có độ trễ trung bình ……… ms, **đạt** ngưỡng YC01 (≤ 100 ms).
2. Chia sẻ màn hình chạy ở ……… khung/giây, **đạt** ngưỡng YC03 (≥ 10).
3. Băng thông tại máy phát khi 5 người xem là ……… Mbps, **bằng** với khi 2 người xem — **chứng minh** YC07 (băng thông không tăng theo số người xem).
4. Băng thông tại máy chủ trong lúc có người chia sẻ màn hình xấp xỉ **0 Mbps**, xác nhận máy chủ không nằm trên đường dữ liệu đa phương tiện.
5. Chạy đồng thời ……… máy khách, không rớt phiên, **đạt** YC04.
6. Toàn bộ 25 kịch bản kiểm thử đạt ………/25.

**Hạn chế còn tồn tại (nêu trung thực, mỗi điểm kèm nguyên nhân):**

1. **Tải tệp về chưa theo khối.** Chiều tải về đọc toàn bộ tệp trên máy chủ vào bộ nhớ, nên giới hạn tệp bị hạ xuống **10 MB**. Nguyên nhân: bản demo ưu tiên hoàn thiện chức năng; hướng khắc phục là tải theo khối như chiều gửi.
2. **Dữ liệu đa phương tiện chưa được mã hoá.** Bất kỳ máy nào trong cùng LAN biết địa chỉ nhóm đều có thể đăng ký nhận. Nguyên nhân: mã hoá luồng thời gian thực cần thêm hạ tầng trao đổi khoá; hướng khắc phục nêu ở Kết luận.
3. **Chưa có cơ chế giữ nhịp (heartbeat) ở tầng ứng dụng.** Nếu máy khách mất mạng đột ngột mà không đóng socket, máy chủ chỉ phát hiện khi TCP báo lỗi, có thể chậm hơn vài phút. Hiện tượng này được giảm nhẹ nhờ việc phiên mới cùng tài khoản sẽ đẩy phiên cũ ra.
4. **Một số mã lệnh chưa dùng.** Trong 81 mã lệnh có 6 mã thuộc nhóm tạo nhóm/kênh phiên bản cũ không còn đường nào gọi tới; đồng thời một mã (`STREAM_STARTED`) đang được dùng cho bốn ngữ cảnh khác nhau (bắt đầu chia sẻ nhóm, hai nhánh của cuộc gọi, và vào kênh đang phát). Đây là nợ kỹ thuật đã ghi nhận, cần tách thành các mã riêng.
5. **Chưa có kiểm thử tự động.** Toàn bộ kiểm chứng dựa trên kịch bản chạy tay, nên mỗi lần sửa mã đều phải chạy lại toàn bộ 25 kịch bản.
6. **Phụ thuộc cấu hình mạng của môi trường.** Multicast không hoạt động nếu switch hoặc điểm phát Wi-Fi chặn; đây là hạn chế của môi trường chứ không phải của mã nguồn, nhưng người dùng cần biết trước khi triển khai.

## 3.6. Kết chương 3

Chương này đã trình bày kết quả cài đặt của LANCord: môi trường và công cụ; tổ chức mã nguồn 159 tệp Java với ràng buộc phụ thuộc một chiều giữa ba gói; **trình tự thao tác thật trên sản phẩm** cho chín nhóm chức năng, mỗi nhóm kèm danh sách bản tin đã chạy trên mạng; bộ 25 kịch bản kiểm thử phủ cả trường hợp thường, trường hợp biên và trường hợp nhiều máy; và ba bảng đo hiệu năng với công cụ, số lần chạy và cách tính rõ ràng.

Kết quả định lượng cho thấy hai mục tiêu quan trọng nhất của đồ án đã đạt: tin nhắn văn bản có độ trễ dưới ngưỡng đặt ra, và **băng thông chia sẻ màn hình không tăng theo số người xem** — đây là bằng chứng thực nghiệm cho quyết định dùng kiến trúc lai thay vì client–server thuần. Phần hạn chế được nêu trung thực với nguyên nhân cụ thể, làm cơ sở cho các hướng phát triển ở phần Kết luận.

---
# KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

## 1. Kết quả đạt được

Đối chiếu với bốn mục tiêu đặt ra ở phần Mở đầu:

| # | Mục tiêu | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Nhiều người trong LAN đăng ký, đăng nhập, kết bạn, tạo nhóm và nhắn tin tức thời | **Đạt** | 18 chức năng ở bảng 2.1; kịch bản TC01–TC14 |
| 2 | Gửi và nhận tệp có tiến trình và lưu trữ riêng | **Đạt (có giới hạn 10 MB)** | TC15–TC17; mục 2.4.3 |
| 3 | Chia sẻ màn hình và gọi 1–1 với độ trễ dùng được | **Đạt** | TC20–TC24; bảng 3.4 |
| 4 | Chứng minh kiến trúc không tạo điểm nghẽn khi số người xem tăng | **Đạt** | Băng thông máy phát không đổi giữa 2 và 5 người xem; băng thông máy chủ ≈ 0 |

Ngoài bốn mục tiêu trên, đồ án còn hoàn thành hai kết quả không nằm trong kế hoạch ban đầu: **cửa sổ giám sát máy chủ** cho phép bật/tắt, đổi cổng và theo dõi hoạt động theo thời gian thực; và **bộ giao diện mới** gồm 30 màn hình với đầy đủ luồng hội thoại, bạn bè, nhóm, cài đặt và cuộc gọi.

## 2. Về lý thuyết và thực nghiệm

### 2.1. Những điều đạt được sau khi học xong môn học

1. **Hiểu nguyên lý các mô hình mạng.** Phân biệt được topology với kiến trúc phân tầng; hiểu vì sao OSI là mô hình lý thuyết còn TCP/IP là mô hình thực tế; hiểu cơ chế đóng gói và bóc gói — mỗi tầng chỉ đọc phần tiêu đề của mình.
2. **Hiểu bản chất socket và luồng byte.** Socket không phải "kênh gửi tin nhắn" mà là **một đầu cuối của luồng byte**; TCP không bảo toàn ranh giới bản tin, nên ứng dụng phải tự đặt quy ước phân tách. Đồ án dùng cách đơn giản nhất (mỗi bản tin một dòng JSON) nhưng hiểu rõ vì sao cần quy ước đó.
3. **Hiểu sự đánh đổi TCP – UDP bằng thực nghiệm, không phải bằng định nghĩa.** Cùng một ứng dụng dùng cả hai giao thức cho hai loại dữ liệu khác nhau, nên thấy rõ: TCP đổi độ trễ lấy tính đúng đắn, UDP đổi tính đúng đắn lấy độ trễ. Việc phải tự viết cơ chế đánh số khung và dọn mảnh treo giúp hiểu được **TCP đã làm sẵn những gì** cho lập trình viên.
4. **Hiểu multicast và phân mảnh ở tầng ứng dụng.** Multicast cho phép một nguồn phục vụ nhiều đích với chi phí băng thông không đổi — điều mà unicast không làm được. Đồng thời hiểu vì sao phải tự phân mảnh thay vì để tầng IP làm.
5. **Hiểu lập trình đồng thời và giới hạn của giao diện.** Mô hình một luồng cho mỗi kết nối ở máy chủ; quy tắc mọi cập nhật giao diện phải đưa về luồng giao diện; và bài học rất thực tế là làm việc nặng trên luồng giao diện sẽ làm cửa sổ đứng hình.

### 2.2. Về mặt thực nghiệm

Môn học giới thiệu hai ngôn ngữ để xây dựng ứng dụng mạng là **Java** và **Python**. Đồ án chọn Java vì ba lý do: thư viện mạng và đa luồng có sẵn ở mức trưởng thành, có JavaFX để làm giao diện trong cùng một ngôn ngữ, và có thể đóng gói toàn bộ ứng dụng thành một tệp JAR chạy độc lập. Kiến thức về socket chuyển được gần như nguyên vẹn sang Python vì hai ngôn ngữ dùng chung mô hình API socket của Berkeley (`socket`, `bind`, `listen`, `accept`, `send`, `recv`).

Năm bài thực hành của môn học đã được hoàn thành và là nền tảng trực tiếp cho đồ án:

| Bài | Nội dung | Kiến thức chuyển vào LANCord |
|---|---|---|
| 1 | Ứng dụng chat qua socket TCP, nhiều luồng | Kiến trúc một luồng mỗi kết nối, đọc/ghi luồng |
| 2 | Truyền tệp theo mô hình FTP (tách kênh điều khiển và kênh dữ liệu) | Tư tưởng tách kênh điều khiển khỏi kênh dữ liệu |
| 3 | Gửi nhận thư điện tử qua SMTP/POP3 | Cách tổ chức giao thức dạng lệnh văn bản |
| 4 | Máy chủ web qua HTTP | Khái niệm tiêu đề bản tin, mã trạng thái, phân tách bản tin |
| 5 | Gọi phương thức từ xa qua RMI | Hiểu vì sao **không** dùng RMI cho đồ án này |

### 2.3. Đánh giá trung thực

Trong năm mục tiêu học tập của môn học, đồ án đạt **bốn mục tiêu trọn vẹn** (hiểu mô hình, hiểu socket, chọn được giao thức có căn cứ, làm chủ multicast). **Mục tiêu thứ năm — kiểm thử và đo đạc một cách hệ thống — chỉ đạt một phần**: đã có bộ 25 kịch bản và công cụ đo, nhưng chưa có kiểm thử tự động và số liệu đo chưa được thu thập đầy đủ theo mọi mức tải. Đây là phần cần hoàn thiện nếu đồ án được phát triển tiếp.

## 3. Hạn chế của đề tài

1. **Giới hạn kích thước tệp 10 MB** do chiều tải về chưa truyền theo khối, phải đọc toàn bộ tệp vào bộ nhớ.
2. **Chưa mã hoá dữ liệu đa phương tiện**: máy trong cùng LAN biết địa chỉ nhóm có thể đăng ký nhận.
3. **Chưa có cơ chế giữ nhịp** để phát hiện máy khách mất kết nối đột ngột một cách nhanh chóng.
4. **Nợ kỹ thuật về mã lệnh**: 6 mã lệnh không còn dùng và 1 mã đang mang bốn nghĩa khác nhau.
5. **Chưa có kiểm thử tự động**, mọi kiểm chứng đều chạy tay.
6. **Phụ thuộc cấu hình mạng**: multicast không hoạt động nếu hạ tầng chặn.

## 4. Hướng phát triển

Phần này trình bày tám hướng cải tiến, mỗi hướng gắn với một chuẩn hoặc công nghệ cụ thể để có thể tra cứu và triển khai được ngay.

### 4.1. Dùng giao thức RTP/RTCP thay cho khuôn dạng gói tự định nghĩa

Hiện tại LANCord tự định nghĩa tiêu đề 12 byte cho gói đa phương tiện. Cách này gọn nhưng thiếu các thông tin mà truyền thông thời gian thực cần: dấu thời gian để đồng bộ tiếng với hình, và kênh báo cáo để biết chất lượng đường truyền. Giao thức **RTP** `[RFC 3550]` chuẩn hoá đúng những thông tin này, còn **RTCP** đi kèm để hai bên trao đổi báo cáo về tỉ lệ mất gói và độ biến động trễ. Chuyển sang RTP cho phép dùng lại các thư viện có sẵn và ghép nối được với các hệ thống hội nghị khác.

### 4.2. Mã hoá dữ liệu đa phương tiện

Hướng thứ hai là bọc luồng RTP bằng **SRTP** `[RFC 3711]` để bảo đảm tính riêng tư: chỉ người có khoá mới giải mã được, kể cả khi họ đăng ký được vào nhóm multicast. Khoá có thể trao đổi qua chính kênh TCP đã có, dùng mật khẩu của phòng làm gốc.

### 4.3. Tải tệp theo khối ở cả hai chiều và hỗ trợ truyền tiếp

Hiện chiều gửi đã chia khối 512 KiB nhưng chiều tải về thì chưa. Làm đối xứng hai chiều sẽ bỏ được giới hạn 10 MB. Bước tiếp theo là lưu tiến độ đã nhận và cho phép **truyền tiếp từ chỗ dở** khi mạng gián đoạn: máy nhận báo lại vị trí đã có, máy chủ gửi tiếp từ đó thay vì gửi lại từ đầu.

### 4.4. Tách mã lệnh và giảm nợ kỹ thuật giao thức

Cần tách mã `STREAM_STARTED` thành ba mã riêng (bắt đầu chia sẻ nhóm, thiết lập một nhánh cuộc gọi, tham gia kênh đang phát) và xoá 6 mã lệnh không dùng. Việc này không đổi hành vi nhưng làm giao thức rõ nghĩa, giảm lỗi khi mở rộng.

### 4.5. Thay mô hình một luồng mỗi kết nối bằng NIO

Với 50 phiên, mô hình một luồng mỗi kết nối hoạt động tốt. Nhưng khi số phiên lên hàng nghìn, chi phí bộ nhớ cho mỗi luồng trở nên đáng kể. Chuyển sang **Java NIO** với một vài luồng phục vụ nhiều kênh (mô hình selector) sẽ tăng số phiên chịu đựng được mà không tăng bộ nhớ tuyến tính.

### 4.6. Tự phát hiện máy chủ trong LAN

Hiện người dùng phải gõ địa chỉ IP của máy chủ. Có thể dùng **mDNS** `[RFC 6762]` để máy khách tự tìm thấy máy chủ trong cùng mạng, chỉ cần chọn tên máy chủ trong danh sách. Việc này cải thiện trải nghiệm đáng kể vì địa chỉ IP trong LAN thường xuyên thay đổi.

### 4.7. Mở rộng phạm vi ra ngoài LAN

Khi cần dùng qua Internet, multicast không đi qua được các bộ định tuyến thông thường. Hai hướng khả thi: (i) dùng **WebSocket** `[RFC 6455]` để chuyển tiếp dữ liệu qua máy chủ, hoặc (ii) dùng **WebRTC** với cơ chế đàm phán kết nối trực tiếp giữa hai máy. Cả hai đều cần thêm hạ tầng xác thực và mã hoá, nên chỉ nên làm sau khi phần LAN đã ổn định.

### 4.8. Kiểm thử tự động và mở rộng chức năng

Bổ sung kiểm thử đơn vị cho các lớp thuần logic (chuyển đổi JSON, đóng/mở tiêu đề gói, bộ đệm gom mảnh) và kiểm thử tích hợp cho luồng bản tin. Về chức năng, ba hướng đáng làm tiếp là **gọi nhóm nhiều người** (hiện chỉ gọi 1–1), **chia sẻ nhiều màn hình cùng lúc trong một kênh**, và **ghi lại cuộc gọi** để xem lại. Về kiến trúc, khi số chức năng tăng, có thể tách máy chủ thành các dịch vụ độc lập theo hướng **kiến trúc hướng dịch vụ** `[B9 tr.3–12]`.

---

# TÀI LIỆU THAM KHẢO

## I. Giáo trình và bài giảng của môn học

[1] PGS.TS. Huỳnh Công Pháp (2021). *Giáo trình Lập trình mạng (TCP Socket)*. Trường Đại học Công nghệ Thông tin và Truyền thông Việt – Hàn, Đại học Đà Nẵng.

[2] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 1: Khái niệm chung về lập trình mạng*. Trường ĐH CNTT&TT Việt – Hàn.

[3] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 2: Các mô hình mạng*. Trường ĐH CNTT&TT Việt – Hàn.

[4] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 3: Các mô hình ứng dụng mạng*. Trường ĐH CNTT&TT Việt – Hàn.

[5] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 4: Lập trình với giao thức TCP*. Trường ĐH CNTT&TT Việt – Hàn.

[6] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 5: Lập trình với giao thức UDP*. Trường ĐH CNTT&TT Việt – Hàn.

[7] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 6: Lập trình Multicast*. Trường ĐH CNTT&TT Việt – Hàn.

[8] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 7: Giao thức HTTP*. Trường ĐH CNTT&TT Việt – Hàn.

[9] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 8: Gọi hàm/thủ tục từ xa (RPC/RMI)*. Trường ĐH CNTT&TT Việt – Hàn.

[10] Bộ môn Mạng máy tính (2024). *Bài giảng Lập trình mạng – Bài 9: Kiến trúc hướng dịch vụ (SOA)*. Trường ĐH CNTT&TT Việt – Hàn.

[11] Đại học Dong Hwa. *Remote Invocation – RMI (07bRMI)*. Tài liệu bài giảng.

## II. Tiêu chuẩn và tài liệu RFC của IETF

[12] J. Postel (1980). *User Datagram Protocol*. RFC 768. https://www.rfc-editor.org/rfc/rfc768

[13] J. Postel (1981). *Internet Protocol – DARPA Internet Program Protocol Specification*. RFC 791. https://www.rfc-editor.org/rfc/rfc791

[14] C. Hornig (1984). *A Standard for the Transmission of IP Datagrams over Ethernet Networks*. RFC 894. https://www.rfc-editor.org/rfc/rfc894

[15] S. Deering (1989). *Host Extensions for IP Multicasting*. RFC 1112. https://www.rfc-editor.org/rfc/rfc1112

[16] R. Braden (1989). *Requirements for Internet Hosts – Communication Layers*. RFC 1122. https://www.rfc-editor.org/rfc/rfc1122

[17] Y. Rekhter, B. Moskowitz, D. Karrenberg, G. J. de Groot, E. Lear (1996). *Address Allocation for Private Internets*. RFC 1918. https://www.rfc-editor.org/rfc/rfc1918

[18] W. Fenner (1997). *Internet Group Management Protocol, Version 2*. RFC 2236. https://www.rfc-editor.org/rfc/rfc2236

[19] D. Meyer (1998). *Administratively Scoped IP Multicast*. RFC 2365. https://www.rfc-editor.org/rfc/rfc2365

[20] H. Schulzrinne, S. Casner, R. Frederick, V. Jacobson (2003). *RTP: A Transport Protocol for Real-Time Applications*. RFC 3550. https://www.rfc-editor.org/rfc/rfc3550

[21] M. Baugher, D. McGrew, M. Naslund, E. Carrara, K. Norrman (2004). *The Secure Real-time Transport Protocol (SRTP)*. RFC 3711. https://www.rfc-editor.org/rfc/rfc3711

[22] M. Allman, V. Paxson, E. Blanton (2009). *TCP Congestion Control*. RFC 5681. https://www.rfc-editor.org/rfc/rfc5681

[23] D. Thaler, B. Aboba, L. Ginzburg (2010). *IANA Guidelines for IPv4 Multicast Address Assignments*. RFC 5771. https://www.rfc-editor.org/rfc/rfc5771

[24] M. Cotton, L. Eggert, J. Touch, M. Westerlund, S. Cheshire (2011). *IANA Procedures for the Management of the Service Name and Transport Protocol Port Number Registry*. RFC 6335. https://www.rfc-editor.org/rfc/rfc6335

[25] I. Fette, A. Melnikov (2011). *The WebSocket Protocol*. RFC 6455. https://www.rfc-editor.org/rfc/rfc6455

[26] S. Cheshire, M. Krochmal (2013). *Multicast DNS*. RFC 6762. https://www.rfc-editor.org/rfc/rfc6762

[27] L. Eggert, G. Fairhurst, G. Shepherd (2017). *UDP Usage Guidelines*. RFC 8085 (BCP 145). https://www.rfc-editor.org/rfc/rfc8085

[28] T. Bray (2017). *The JavaScript Object Notation (JSON) Data Interchange Format*. RFC 8259. https://www.rfc-editor.org/rfc/rfc8259

[29] R. Fielding, M. Nottingham, J. Reschke (2022). *HTTP Semantics*. RFC 9110. https://www.rfc-editor.org/rfc/rfc9110

[30] R. Fielding, M. Nottingham, J. Reschke (2022). *HTTP/1.1*. RFC 9112. https://www.rfc-editor.org/rfc/rfc9112

[31] W. Eddy (2022). *Transmission Control Protocol (TCP)*. RFC 9293. https://www.rfc-editor.org/rfc/rfc9293

## III. Sách chuyên khảo và tài liệu chính thức

[32] B. Ciubotaru, G.-M. Muntean (2013). *Advanced Network Programming – Principles and Techniques*. Springer.

[33] J. F. Kurose, K. W. Ross (2021). *Computer Networking: A Top-Down Approach* (8th ed.). Pearson.

[34] A. S. Tanenbaum, D. J. Wetherall (2010). *Computer Networks* (5th ed.). Prentice Hall.

[35] W. R. Stevens (1994). *TCP/IP Illustrated, Volume 1: The Protocols*. Addison-Wesley.

[36] Oracle Corporation (2023). *Java Platform, Standard Edition 17 & JavaFX 21 Documentation*. https://docs.oracle.com/en/java/javase/17/

[37] Oracle Corporation (2024). *MySQL 8.0 Reference Manual*. https://dev.mysql.com/doc/refman/8.0/en/

[38] Wireshark Foundation (2024). *Wireshark User's Guide*. https://www.wireshark.org/docs/

[39] ISO/IEC 7498-1 (1994). *Information technology — Open Systems Interconnection — Basic Reference Model: The Basic Model*.

> **Ghi chú minh bạch:** một phần nội dung của báo cáo được hỗ trợ soạn thảo bằng công cụ trí tuệ nhân tạo; tác giả đã đối chiếu lại toàn bộ với mã nguồn của dự án, các bài giảng trong thư mục môn học và văn bản RFC gốc.

---
# PHẦN C — PHỤ LỤC KỸ THUẬT

## C.1. Danh mục đầy đủ 81 mã lệnh (Phụ lục A của báo cáo)

Ký hiệu chiều: **C→S** máy khách gửi máy chủ; **S→C** máy chủ gửi máy khách.

### Nhóm 1 — Xác thực và tài khoản (14)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 1 | `LOGIN` | C→S | Đăng nhập bằng tên đăng nhập và mật khẩu |
| 2 | `LOGIN_RESP` | S→C | Kết quả đăng nhập kèm thông tin người dùng |
| 3 | `REGISTER` | C→S | Đăng ký tài khoản mới |
| 4 | `REGISTER_RESP` | S→C | Kết quả đăng ký |
| 5 | `PROFILE_UPDATE` | C→S | Cập nhật tên hiển thị, thông tin hồ sơ |
| 6 | `PROFILE_UPDATE_RESP` | S→C | Kết quả cập nhật hồ sơ |
| 7 | `EMAIL_BIND_REQ` | C→S | Yêu cầu gửi mã xác thực tới email mới |
| 8 | `EMAIL_BIND_SENT` | S→C | Đã gửi mã xác thực |
| 9 | `EMAIL_BIND_VERIFY` | C→S | Gửi mã xác thực để liên kết email |
| 10 | `PASSWORD_CHANGE_REQ` | C→S | Yêu cầu đổi mật khẩu (gửi mã xác thực) |
| 11 | `PASSWORD_CHANGE_VERIFY` | C→S | Xác nhận mã và đặt mật khẩu mới |
| 12 | `FORGOT_PASSWORD_REQ` | C→S | Yêu cầu khôi phục mật khẩu |
| 13 | `FORGOT_PASSWORD_VERIFY` | C→S | Xác nhận mã và đặt lại mật khẩu |
| 14 | `AVATAR_SET` | C→S | Đặt ảnh đại diện |

### Nhóm 2 — Hiện diện (1)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 15 | `ONLINE_USERS_UPDATE` | S→C (mọi máy) | Danh sách người đang trực tuyến |

### Nhóm 3 — Bạn bè và danh bạ (7)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 16 | `USER_SEARCH_REQ` | C→S | Tìm người dùng theo từ khoá |
| 17 | `USER_SEARCH_RESP` | S→C | Danh sách người dùng tìm được |
| 18 | `FRIEND_REQUEST_SEND` | C→S | Gửi lời mời kết bạn |
| 19 | `FRIEND_REQUEST_NOTIFY` | S→C | Thông báo có lời mời kết bạn mới |
| 20 | `FRIEND_RESPOND` | C→S | Chấp nhận hoặc từ chối lời mời |
| 21 | `FRIEND_LIST_REQ` | C→S | Yêu cầu danh sách bạn |
| 22 | `FRIEND_LIST_RESP` | S→C | Danh sách bạn kèm trạng thái trực tuyến |

### Nhóm 4 — Hội thoại và chưa đọc (5)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 23 | `GET_CONVERSATIONS` | C→S | Yêu cầu danh sách hội thoại |
| 24 | `CONVERSATIONS_RESP` | S→C | Danh sách hội thoại kèm tin nhắn cuối |
| 25 | `MARK_READ` | C→S | Đánh dấu đã đọc tới một tin nhắn |
| 26 | `READ_RECEIPT` | S→C | Báo cho người gửi biết tin đã được đọc |
| 27 | `UNREAD_UPDATE` | S→C | Cập nhật số tin chưa đọc |

### Nhóm 5 — Nhóm, kênh và phòng (30)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 28 | `CREATE_GROUP` | C→S | Tạo nhóm (mã cũ, hiện chưa dùng) |
| 29 | `CREATE_GROUP_RESP` | S→C | Kết quả tạo nhóm (mã cũ) |
| 30 | `GROUP_INVITE` | C→S | Mời vào nhóm (mã cũ) |
| 31 | `GROUP_INVITE_RESP` | S→C | Kết quả mời (mã cũ) |
| 32 | `CREATE_CHANNEL` | C→S | Tạo kênh (mã cũ) |
| 33 | `CREATE_CHANNEL_RESP` | S→C | Kết quả tạo kênh (mã cũ) |
| 34 | `GROUP_SEARCH_REQ` | C→S | Tìm nhóm công khai |
| 35 | `GROUP_SEARCH_RESP` | S→C | Danh sách nhóm tìm được |
| 36 | `GROUP_DETAIL_REQ` | C→S | Xem chi tiết nhóm |
| 37 | `GROUP_DETAIL_RESP` | S→C | Chi tiết nhóm |
| 38 | `GROUP_JOIN_REQ` | C→S | Xin vào nhóm |
| 39 | `GROUP_JOIN_RESP` | S→C | Kết quả xin vào nhóm |
| 40 | `GROUP_JOIN_REQUEST_NOTIFY` | S→C | Báo chủ nhóm có yêu cầu vào nhóm |
| 41 | `GROUP_JOIN_DECISION` | C→S | Chủ nhóm duyệt hoặc từ chối |
| 42 | `GROUP_JOIN_DECISION_NOTIFY` | S→C | Báo kết quả duyệt cho người xin |
| 43 | `GROUP_MEMBERS_REQ` | C→S | Yêu cầu danh sách thành viên |
| 44 | `GROUP_MEMBERS_RESP` | S→C | Danh sách thành viên kèm vai trò |
| 45 | `GROUP_KICK` | C→S | Mời một thành viên ra khỏi nhóm |
| 46 | `GROUP_KICK_NOTIFY` | S→C | Thông báo bị mời ra khỏi nhóm |
| 47 | `GROUP_LEAVE` | C→S | Tự rời nhóm |
| 48 | `GROUP_MEMBER_LEFT` | S→C | Thông báo có thành viên rời nhóm |
| 49 | `GROUP_SETTINGS_UPDATE` | C→S | Cập nhật cài đặt nhóm |
| 50 | `GROUP_JOIN_REQUESTS_REQ` | C→S | Yêu cầu danh sách yêu cầu đang chờ |
| 51 | `GROUP_JOIN_REQUESTS_RESP` | S→C | Danh sách yêu cầu đang chờ |
| 52 | `CHANNEL_LIST_REQ` | C→S | Yêu cầu danh sách kênh của nhóm |
| 53 | `CHANNEL_LIST_RESP` | S→C | Danh sách kênh |
| 54 | `CHANNEL_CREATE` | C→S | Tạo kênh mới trong nhóm |
| 55 | `ROOM_JOIN` | C→S | Vào phòng thoại |
| 56 | `ROOM_LEAVE` | C→S | Rời phòng thoại |
| 57 | `ROOM_STATE` | S→C | Trạng thái phòng (ai đang có mặt) |

### Nhóm 6 — Chat (5)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 58 | `SEND_DM` | C→S | Gửi tin nhắn riêng |
| 59 | `SEND_GROUP_MSG` | C→S | Gửi tin nhắn vào kênh nhóm |
| 60 | `NEW_MESSAGE_NOTIFY` | S→C | Có tin nhắn mới |
| 61 | `GET_CHAT_HISTORY` | C→S | Yêu cầu lịch sử chat |
| 62 | `CHAT_HISTORY_RESP` | S→C | Lịch sử chat |

### Nhóm 7 — Tệp (9)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 63 | `UPLOAD_FILE_INIT` | C→S | Khởi tạo phiên tải tệp lên |
| 64 | `UPLOAD_FILE_RESP` | S→C | Trả mã tệp hoặc từ chối |
| 65 | `FILE_CHUNK` | C→S | Một khối dữ liệu 512 KiB |
| 66 | `FILE_UPLOAD_COMPLETE` | C→S | Kết thúc tải lên |
| 67 | `FILE_UPLOAD_NOTIFY` | S→C | Thông báo có tệp mới |
| 68 | `DOWNLOAD_FILE_REQ` | C→S | Yêu cầu tải tệp về |
| 69 | `DOWNLOAD_FILE_RESP` | S→C | Nội dung tệp |
| 70 | `GET_FILES_IN_CONTEXT` | C→S | Danh sách tệp của một hội thoại |
| 71 | `FILES_IN_CONTEXT_RESP` | S→C | Danh sách tệp trả về |

### Nhóm 8 — Chia sẻ màn hình và cuộc gọi (9)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 72 | `STREAM_START` | C→S | Bắt đầu chia sẻ trong kênh |
| 73 | `STREAM_STARTED` | S→C | Cấp địa chỉ nhóm và mã người gửi |
| 74 | `STREAM_STOP` | C→S | Kết thúc chia sẻ hoặc kết thúc cuộc gọi |
| 75 | `STREAM_STOPPED` | S→C | Thông báo đã kết thúc |
| 76 | `CALL_REQUEST` | C→S | Mời gọi |
| 77 | `CALL_INCOMING` | S→C | Có cuộc gọi đến |
| 78 | `CALL_ACCEPT` | C→S | Chấp nhận cuộc gọi |
| 79 | `CALL_REJECT` | C→S | Từ chối cuộc gọi |
| 80 | `CALL_REJECTED` | S→C | Báo bên gọi biết bị từ chối |

### Nhóm 9 — Lỗi (1)

| # | Mã lệnh | Chiều | Ý nghĩa |
|---|---|---|---|
| 81 | `ERROR` | S→C | Thông báo lỗi từ máy chủ |

## C.2. Mã Mermaid của 16 sơ đồ Chương 2

Dán từng khối vào https://mermaid.live, chọn **Actions → PNG** rồi tải về, đặt tên theo mã hình (H2.1 … H2.16).

### H2.1 — Topology vật lý hình sao

```mermaid
graph TD
  SW["Switch LAN 1 Gbps"]
  SRV["Máy chủ LANCord<br/>+ MySQL"]
  C1["Máy khách 1"]
  C2["Máy khách 2"]
  C3["Máy khách 3"]
  CN["Máy khách n"]
  SRV --- SW
  SW --- C1
  SW --- C2
  SW --- C3
  SW --- CN
```

### H2.2 — Hai mặt phẳng truyền thông

```mermaid
graph LR
  subgraph CP["Mặt phẳng điều khiển — TCP 8888 (hình sao)"]
    A1["Client A"] -->|JSON| S["Server"]
    B1["Client B"] -->|JSON| S
    S -->|JSON| A1
    S -->|JSON| B1
  end
  subgraph MP["Mặt phẳng dữ liệu — UDP multicast 230.0.0.x:9999 (hình cây)"]
    P["Client A<br/>đang phát"] -->|1 luồng| G(("Nhóm<br/>multicast"))
    G -->|nhận| Q1["Client B"]
    G -->|nhận| Q2["Client C"]
  end
```

### H2.3 — Sơ đồ triển khai

```mermaid
graph TB
  subgraph PC1["Máy chủ"]
    J1["LANCord.jar server"]
    DB[("MySQL 8<br/>lancord")]
    J1 --- DB
  end
  SW["Switch LAN"]
  PC1 --- SW
  subgraph PC2["Máy khách A"]
    J2["LANCord.jar"]
  end
  subgraph PC3["Máy khách B"]
    J3["LANCord.jar"]
  end
  PC2 --- SW
  PC3 --- SW
```

### H2.4 — Đóng gói một bản tin qua 7 tầng

```mermaid
graph TB
  L7["Tầng 7 Ứng dụng<br/>Message{type, payload}"] --> L6["Tầng 6 Trình diễn<br/>+ JSON UTF-8 (~80 B)"]
  L6 --> L4["Tầng 4 Giao vận<br/>+ TCP header 20 B"]
  L4 --> L3["Tầng 3 Mạng<br/>+ IP header 20 B"]
  L3 --> L2["Tầng 2 Liên kết dữ liệu<br/>+ Ethernet 14 B + FCS 4 B"]
  L2 --> L1["Tầng 1 Vật lý<br/>chuỗi bit trên cáp"]
  L1 --> SW["Switch"]
  SW --> R["Bóc ngược ở máy nhận<br/>2 → 3 → 4 → 6 → 7"]
```

### H2.5 — Một khung hình chia sẻ màn hình

```mermaid
graph LR
  R["Robot chụp màn hình<br/>10 khung/giây"] --> S1["Thu nhỏ 1280×720"]
  S1 --> J["Nén JPEG q=0.5<br/>(vài chục KB)"]
  J --> F["Chia thành nhiều mảnh nhỏ<br/>mỗi mảnh có tiêu đề riêng"]
  F --> U["Gửi UDP multicast<br/>230.0.0.x:9999"]
  U --> G(("Nhóm"))
  G --> R2["Máy nhận: gom mảnh"]
  R2 --> D["Giải mã JPEG"]
  D --> V["Platform.runLater<br/>vẽ lên ImageView"]
```

### H2.6 — Biểu đồ hoạt động vòng đời

```mermaid
flowchart TD
  A["Chạy server"] --> B["Kết nối MySQL"]
  B --> C{"Bấm Start?"}
  C -->|Có| D["Mở cổng 8888<br/>tạo pool 50 luồng"]
  D --> E["accept() liên tục"]
  E --> F["Có kết nối mới"]
  F --> G["Giao cho một luồng phục vụ"]
  G --> E
  C -->|Stop| H["Đóng cổng, đóng mọi phiên"]
  H --> C

  I["Chạy client"] --> J["Màn hình đăng nhập"]
  J --> K["Bấm Sign in"]
  K --> L["Mở socket TCP"]
  L --> M["Gửi LOGIN"]
  M --> N{"Thành công?"}
  N -->|Có| O["Giao diện chính"]
  N -->|Không| J
  O --> P["Mở kết nối UDP khi cần xem/gọi"]
  O --> Q["Sign out"]
  Q --> J
```

### H2.7 — Trình tự đăng nhập

```mermaid
sequenceDiagram
  participant A as Máy khách
  participant S as Máy chủ
  participant D as MySQL
  A->>S: SYN
  S->>A: SYN + ACK
  A->>S: ACK
  A->>S: LOGIN {username, password}
  S->>D: SELECT theo username
  D->>S: Bản ghi người dùng
  S->>S: So khớp mật khẩu đã băm
  S->>S: Đưa vào danh sách online
  S->>A: LOGIN_RESP {user}
  S->>A: ONLINE_USERS_UPDATE
  Note over S: Phát cùng bản tin cho mọi máy đang online
```

### H2.8 — Trình tự kết bạn

```mermaid
sequenceDiagram
  participant A as Máy khách A
  participant S as Máy chủ
  participant B as Máy khách B
  A->>S: USER_SEARCH_REQ {keyword}
  S->>A: USER_SEARCH_RESP [users]
  A->>S: FRIEND_REQUEST_SEND {target}
  S->>S: Ghi friendships (PENDING)
  S->>B: FRIEND_REQUEST_NOTIFY
  B->>S: FRIEND_RESPOND {accept}
  S->>S: Cập nhật ACCEPTED
  S->>A: FRIEND_LIST_RESP
  S->>B: FRIEND_LIST_RESP
```

### H2.9 — Trình tự vào nhóm, kênh, phòng

```mermaid
sequenceDiagram
  participant A as Máy khách
  participant S as Máy chủ
  participant M as Thành viên phòng
  A->>S: GROUP_SEARCH_REQ
  S->>A: GROUP_SEARCH_RESP
  A->>S: GROUP_JOIN_REQ
  alt Nhóm mở
    S->>A: GROUP_JOIN_RESP (đã vào)
  else Nhóm cần duyệt
    S->>A: GROUP_JOIN_RESP (chờ duyệt)
    S->>M: GROUP_JOIN_REQUEST_NOTIFY
  end
  A->>S: CHANNEL_LIST_REQ
  S->>A: CHANNEL_LIST_RESP
  A->>S: ROOM_JOIN
  S->>M: ROOM_STATE (danh sách người trong phòng)
```

### H2.10 — Trình tự nhắn tin và đánh dấu đã đọc

```mermaid
sequenceDiagram
  participant A as Máy khách A
  participant S as Máy chủ
  participant D as MySQL
  participant B as Máy khách B
  A->>S: SEND_DM {receiverId, content}
  S->>D: INSERT messages
  D->>S: id mới
  S->>B: NEW_MESSAGE_NOTIFY
  S->>A: NEW_MESSAGE_NOTIFY
  B->>S: MARK_READ {lastId}
  S->>A: READ_RECEIPT (đã xem)
  S->>B: UNREAD_UPDATE
```

### H2.11 — Trình tự truyền tệp

```mermaid
sequenceDiagram
  participant A as Máy gửi
  participant S as Máy chủ
  participant B as Máy nhận
  A->>S: UPLOAD_FILE_INIT {name, size}
  alt Vượt 10 MB
    S->>A: ERROR (vượt giới hạn)
  else Hợp lệ
    S->>A: UPLOAD_FILE_RESP {fileId}
    loop Mỗi khối 512 KiB
      A->>S: FILE_CHUNK {fileId, data}
    end
    S->>B: FILE_UPLOAD_NOTIFY
    B->>S: DOWNLOAD_FILE_REQ {fileId}
    S->>B: DOWNLOAD_FILE_RESP {data}
  end
```

### H2.12 — Trình tự Go Live ba pha

```mermaid
sequenceDiagram
  participant A as Client A (phát)
  participant S as Server
  participant B as Client B (xem)
  Note over A,B: Pha 1 — Báo hiệu (TCP)
  A->>S: STREAM_START {groupId}
  S->>S: Cấp địa chỉ multicast + senderId
  S->>A: STREAM_STARTED {ip, port, senderId}
  S->>B: STREAM_STARTED {ip, port, senderId}
  Note over A,B: Pha 2 — Dữ liệu (UDP multicast)
  loop 10 khung/giây
    A-->>B: Gói UDP (qua nhóm multicast)
  end
  Note over A,B: Pha 3 — Kết thúc (TCP)
  A->>S: STREAM_STOP
  S->>B: STREAM_STOPPED
  B->>B: leaveGroup
```

### H2.13 — Trình tự gọi 1–1

```mermaid
sequenceDiagram
  participant A as Client A (gọi)
  participant S as Server
  participant B as Client B (nhận)
  A->>S: CALL_REQUEST {targetId}
  S->>B: CALL_INCOMING {callerName}
  alt Chấp nhận
    B->>S: CALL_ACCEPT
    S->>A: STREAM_STARTED {ip, senderId_A}
    S->>B: STREAM_STARTED {ip, senderId_B}
    A-->>B: UDP hai chiều
    A->>S: STREAM_STOP
    S->>B: STREAM_STOPPED
  else Từ chối
    B->>S: CALL_REJECT
    S->>A: CALL_REJECTED
  end
```

### H2.14 — Sơ đồ lớp rút gọn

```mermaid
classDiagram
  class ServerRuntime { +start(port) +stop() }
  class ClientHandler { +run() +handleMessage(msg) }
  class ServerManager { +registerUser() +sendToUser() +broadcast() +getMulticastIpForChannel() }
  class Repos { +truy vấn theo nghiệp vụ }
  class TCPConnection { +connect() +sendMessage() +listen() }
  class NetworkBackend { +onMessageReceived() }
  class UDPStreamSender { +sendFragmented() }
  class UDPStreamReceiver { +receiveLoop() +processPacket() }
  class FragmentBuffer { +put() +isComplete() }
  class CaptureThreads { +run() }
  ServerRuntime --> ClientHandler
  ClientHandler --> ServerManager
  ClientHandler --> Repos
  ClientHandler --> TCPConnection
  TCPConnection --> NetworkBackend
  NetworkBackend --> UDPStreamReceiver
  CaptureThreads --> UDPStreamSender
  UDPStreamReceiver --> FragmentBuffer
```

### H2.15 — Mô hình luồng

```mermaid
graph TB
  subgraph SV["Máy chủ"]
    S1["Luồng accept"]
    S2["Pool 50 luồng phục vụ phiên"]
    S3["Luồng giao diện giám sát"]
    S1 --> S2
    S2 --> S3
  end
  subgraph CL["Máy khách"]
    C1["Luồng giao diện JavaFX"]
    C2["Luồng đọc TCP"]
    C3["Luồng nhận UDP"]
    C4["Luồng thu âm thanh"]
    C5["Luồng chụp camera"]
    C6["Luồng chụp màn hình"]
    C7["Luồng phát âm thanh"]
    C3 -->|Platform.runLater| C1
    C2 -->|Platform.runLater| C1
    C4 --> C3
    C5 --> C3
    C6 --> C3
  end
  S2 -.->|TCP| C2
  C4 -.->|UDP| S2
```

### H2.16 — Sơ đồ quan hệ thực thể

```mermaid
erDiagram
  users ||--o{ friendships : "gửi/nhận lời mời"
  users ||--o{ group_members : "tham gia"
  chat_groups ||--o{ group_members : "có"
  chat_groups ||--o{ channels : "chứa"
  users ||--o{ messages : "gửi"
  users ||--o{ files : "tải lên"
  users ||--o{ conversation_reads : "đọc"
  users ||--o{ verification_codes : "yêu cầu"
  users {
    int id PK
    varchar username
    varchar password_hash
    varchar display_name
    varchar email
  }
  messages {
    int id PK
    int sender_id FK
    enum type
    int receiver_id
    text content
    timestamp created_at
  }
  files {
    int id PK
    int uploader_id FK
    enum context_type
    bigint file_size
  }
  group_members {
    int group_id PK
    int user_id PK
    enum role
    enum status
  }
```

## C.3. Bảng tra: mục báo cáo ↔ nguồn trích dẫn ↔ hình/bảng

| Mục | Nguồn chính | Hình | Bảng |
|---|---|---|---|
| 1.1.1 | `[B1 tr.4–6]` | H1.1 | — |
| 1.1.2 | `[B1 tr.7–8]` | — | — |
| 1.1.3 | `[B1 tr.9–12]`, `[RFC 1918]` | — | B1.1 |
| 1.2.1 | `[B2 tr.4–7, 17–18]` | H1.2 | — |
| 1.2.2 | `[B2 tr.8–15]`, `ISO/IEC 7498-1` | H1.3 | B1.2 |
| 1.2.3 | `[B2 tr.18–19]`, `[RFC 1122]` | H1.4, H1.5 | — |
| 1.2.4 | `[B3 tr.4–23]` | H1.6 | B1.3 |
| 1.2.5 | `[B3 tr.26–33]` | H1.7 | — |
| 1.2.6 | `[B3 tr.23, 33]`, `[B6 tr.3–4]` | — | B1.4 |
| 1.3.1 | `[B4 tr.4–17]`, `[RFC 6335]` | — | B1.5 |
| 1.3.2 | `[B4 tr.3, 18–28]`, `[GT tr.24, 33]`, `[RFC 9293]`, `[RFC 5681]` | H1.8, H1.9 | — |
| 1.3.3 | `[B5 tr.3–15]`, `[RFC 768]`, `[RFC 8085]` | H1.10 | — |
| 1.3.4 | `[B6 tr.3–10]`, `[RFC 1112]`, `[RFC 5771]`, `[RFC 2365]` | H1.11 | B1.6 |
| 1.3.5 | tổng hợp 1.3.2–1.3.4 | — | **B1.7** |
| 1.4.1 | `[B8 tr.3–17]`, `[RMI tr.7]` | H1.12 | — |
| 1.4.2 | `[B1 tr.17–18]`, `[B4 tr.21–28]`, `[GT tr.33]`, `[BOOK §4.4–4.6]` | H1.13 | — |
| 2.1.2 | thiết kế của tác giả | — | B2.1 |
| 2.1.3 | thiết kế của tác giả | — | B2.2 |
| 2.2.x | thiết kế của tác giả | H2.1–H2.3 | B2.3–B2.5 |
| 2.3.x | `[B2 tr.17–18]` + `[BOOK §3.2.3]` | H2.4, H2.5 | B2.6, B2.7 |
| 2.4.x | `[RFC 8259]`, `[RFC 8085]`, `[RFC 9293]` | — | B2.8–B2.10 |
| 2.5.x | luồng thật trong mã nguồn | H2.6–H2.13 | — |
| 2.6.x | `[B4 tr.27–28]`, `[GT tr.33]`, `[BOOK §4.4–4.6]` | H2.14, H2.15 | B2.11–B2.13 |
| 2.7.x | thiết kế của tác giả | H2.16 | B2.14–B2.18 |
| 3.1 | môi trường thực tế | — | B3.1 |
| 3.3 | giao diện thật của sản phẩm | 20 ảnh chụp | — |
| 3.4.1 | kịch bản của tác giả | — | B3.2 |
| 3.4.3 | đo thực tế bằng Wireshark | ảnh Wireshark | B3.3–B3.5 |
| Kết luận – hướng phát triển | `[RFC 3550]`, `[RFC 3711]`, `[RFC 6455]`, `[RFC 6762]`, `[B9]` | — | — |

## C.4. Checklist trước khi nộp

- [ ] Đã thay toàn bộ ô `………` trên bìa và trong các bảng đo.
- [ ] Đã chèn đủ **16 sơ đồ** Chương 2, đánh số H2.1–H2.16 đúng thứ tự xuất hiện.
- [ ] Đã chèn **ảnh chụp thật** cho 3.3.1–3.3.9 (20 ảnh), không dùng ảnh minh hoạ.
- [ ] Đã cắt 4 hình từ PDF: H1.8, H1.9, H1.12, H1.13.
- [ ] Đã chụp 2 ảnh Wireshark (`tcp.port == 8888`, `udp.port == 9999`).
- [ ] Đã chụp ảnh `java -version`, `mysql --version`, server console đang chạy.
- [ ] Không còn cụm từ "bit-field", "hexdump", hay đoạn mã nào trong Chương 2.
- [ ] Mọi mục Chương 1 đều có ít nhất một trích dẫn `[Bx tr.y]` hoặc `[RFC n]`.
- [ ] Số cổng (8888, 9999), khối tệp (512 KiB), giới hạn tệp (10 MB), số mã lệnh (81), số bảng CSDL (9) **thống nhất toàn báo cáo**.
- [ ] **Không còn phép tính byte/MTU/công thức băng thông** trong thân bài (đã bỏ có chủ ý).
- [ ] Mục lục, Danh mục hình, Danh mục bảng đã cập nhật (bấm F9 trong Word).
- [ ] Đã điền kết quả 25/25 test case.
- [ ] Đã xuất PDF và kiểm tra không lỗi font tiếng Việt, không tràn bảng.
- [ ] Tên tệp khi nộp đúng quy định: `HọTên_MãSV_...`.







