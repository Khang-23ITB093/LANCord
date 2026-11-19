# GÓI HANDOFF — GỬI AI MẠNH HƠN REVIEW BÁO CÁO LANCORD

> **Prompt chi tiết nằm ở `PROMPT_REVIEW.md`** — dán nguyên khối đó. File này chỉ trả lời: gửi gì, chia phần thế nào, và cảnh báo điều gì.
>
> **Nguyên tắc độ sâu của cả báo cáo:** mọi nội dung phải giải thích miệng được trong **~60 giây** bằng kiến thức 9 bài giảng. Thứ gì cần mở RFC mới giải thích được thì **không có trong thân bài**.

---

## 1. Gửi 4 tệp, theo thứ tự này

| # | Tệp | Vì sao phải gửi | Nếu thiếu |
|---|---|---|---|
| 1 | `LANCord_BaoCao.md` | Bài cần review (Phần A kế hoạch, B nội dung, C phụ lục) | Không review được |
| 2 | `Bổ sung yêu cầu của thầy giáo.txt` | **Tiêu chí chấm thật** — 17 gạch đầu dòng | AI áp tiêu chí báo cáo đồ án chung, sai hướng |
| 3 | `yêu cầu giảng viên.txt` | Ràng buộc nguồn: slide/PDF/RFC, ghi rõ số RFC, không ảnh AI | AI bỏ qua phần trích dẫn |
| 4 | `Mau_Bao_Cao_Giao_Vien_Khen.docx` | Mẫu thầy đã khen — chuẩn "vừa phải" | AI bảo viết dài thêm |

Không cần gửi mã nguồn, ảnh, PDF bài giảng.

## 2. Nếu context không đủ — chia 3 lần

Bài dài ~2239 dòng (~55–70k token).

| Lần | Dòng | Nội dung |
|---|---|---|
| 1 | 1 – 285 | PHẦN A — kế hoạch, ràng buộc, quyết định, mục lục, tham số, kế hoạch hình |
| 2 | 286 – 1700 | PHẦN B — toàn bộ nội dung báo cáo |
| 3 | 1701 – hết | PHẦN C — 81 mã lệnh, mã Mermaid, bảng tra, checklist |

Câu mở đầu mỗi lần gửi: *"Đây là phần X/3 của một báo cáo. Chưa nhận đủ 3 phần, đừng kết luận."*

Ran hết dòng có thể lệch vài dòng sau khi sửa — cắt theo tiêu đề `# PHẦN B` và `# PHẦN C` cho chắc.

## 3. Bối cảnh dán kèm (nếu dùng prompt rút gọn)

Prompt trong `PROMPT_REVIEW.md` đã có sẵn khối bối cảnh. Chỉ dùng khối dưới đây khi bạn muốn một phiên review ngắn:

```
BỐI CẢNH

Đề tài: LANCord — chat + chia sẻ màn hình + gọi 1-1 chạy trong LAN kiểu Discord.
Đồ án môn Lập trình mạng, Java 17 + JavaFX 21, MySQL 8, Maven.

Kiến trúc hai mặt phẳng:
- Điều khiển: TCP 8888, mỗi bản tin là 1 dòng JSON UTF-8, 81 loại bản tin.
- Dữ liệu thời gian thực: UDP multicast 230.0.0.x:9999, mỗi gói mang tiêu đề ngắn để gom mảnh.
Máy chủ KHÔNG chuyển tiếp media, chỉ cấp địa chỉ nhóm và mã người gửi.

Số liệu đã đối chiếu mã nguồn: 159 tệp Java / 16.424 dòng / 57 FXML / 5 CSS;
81 MessageType; 9 bảng CSDL; pool 50 luồng; chunk tệp 512 KiB; giới hạn tệp 10 MB.

QUYẾT ĐỊNH CÓ CHỦ Ý — KHÔNG đề nghị đổi:
1. Chương 2 không có dòng mã nào (yêu cầu #10 của giảng viên).
2. Không use case, không tác nhân (yêu cầu #2).
3. Chương 2 mở đầu bằng topology, không bằng use case (yêu cầu #3).
4. Tiêu đề UDP chỉ mô tả khái niệm; không số byte, không bit, không hexdump.
5. Không có mục riêng về bảo mật/mã hoá/SQL injection.
6. Ba bảng đo ở 3.4.3 để trống số vì chưa đo.
7. Bìa, Mục lục, Danh mục hình/bảng để trống vì sinh tự động trong Word.
8. Ảnh chưa chèn; vị trí ghi bằng "Hình x.y — mô tả".
9. Không có phép tính kích thước byte, không công thức MTU/số mảnh, không công thức
   băng thông n×r, không tranh luận phiên bản RFC.

NGUYÊN TẮC ĐỘ SÂU: giải thích miệng được trong 60 giây bằng kiến thức 9 bài giảng.
```

## 4. Nhờ AI soi 6 điểm này

1. **Gán tầng ở 2.3.1** — bản tin tầng 7, JSON/JPEG/PCM tầng 6, phiên đăng nhập tầng 5. Có tầng nào gán sai chức năng?
2. **Trình tự 10 bước ở 2.3.2** — thứ tự tầng khi gửi (7→1) và khi nhận (1→7), bước nào đặt sai tầng.
3. **Nhất quán 2.5.7 (mô tả Go Live) với 3.3.7 (thao tác người dùng)** — cùng một chức năng, hai góc, dễ lệch.
4. **"Giao thức lai" ở 1.2.4** — có lẫn với "kiến trúc lai" ở 1.2.6 không.
5. **81 mã lệnh chia 9 nhóm** — cộng lại từ Phụ lục C.1 (phép đếm đơn giản, đáng kiểm).
6. **Tên lớp/phương thức ở bảng 2.11–2.12** — AI không có mã nguồn nên chỉ bắt được tên phản trực giác.

Và một việc nên nhờ thêm: **chỉ ra chỗ nào vẫn còn quá sâu so với mức môn học** (Vòng 3b trong prompt).

## 5. Sau khi AI trả kết quả

Gửi lại tôi: **bảng Vòng 6 + TOP 3 việc**. Tôi sửa thẳng vào `LANCord_BaoCao.md`, giữ nguyên số liệu đã chốt, rồi mới dựng `.docx`.

Nếu AI đề nghị đụng tới 9 quyết định ở mục 3 → **bỏ qua**, trừ khi nó nêu được lý do cụ thể khiến giảng viên trừ điểm.

Nếu AI đề nghị **làm sâu hơn** (thêm phép tính byte, thêm công thức, thêm tranh luận RFC) → **bỏ qua ngay**, đó là hướng ngược với yêu cầu.
