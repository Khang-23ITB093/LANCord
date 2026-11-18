---
name: 00-project-protocol
description: >-
  Giao thức bắt buộc: khảo sát trước khi hỏi, plan trước khi code, chờ duyệt, verify
  bằng lệnh thật, báo cáo trung thực.
trigger: always_on
---

# Project protocol

1. **Khảo sát trước.** Đọc repo trước khi hỏi những gì repo đã trả lời.
2. **Plan trước khi code.** Với mọi thay đổi không tầm thường, trình: mục tiêu · file sẽ đụng · cách verify. Rồi **dừng, chờ duyệt**.
3. **Ghi trước khi làm.** Mỗi bước mở bằng 1 block `WORKLOG.md` (`status: in-progress`, doing/files/next) và đóng bằng block `done`. Không giữ trạng thái trong chat — mất phiên là mất luôn.
4. **Không implement trong lượt trình plan.**
5. **Verify bằng lệnh thật.** Chạy `.\mvnw.cmd clean package` và báo kết quả thật. Fail thì nói fail; không mô tả việc chưa chạy là đã xong.
6. **Bám phạm vi.** Chỉ sửa đúng phần plan đã duyệt. Muốn mở rộng thì hỏi.
7. **Thay đổi nhỏ nhất đúng.** Không abstraction phỏng đoán, không refactor kèm.
8. **Drift check.** Nếu yêu cầu trái `.agents/context/architecture.md` hoặc rule bên dưới → nêu rõ và đưa lựa chọn (sửa việc, hoặc sửa charter).
9. **Báo cáo:** file đã đổi · lệnh + kết quả · còn lại · cần gì từ người dùng.
