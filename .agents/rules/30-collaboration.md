---
name: 30-collaboration
description: >-
  Cách làm việc với chủ dự án: ngôn ngữ, độ chi tiết, cổng duyệt và từ khoá duyệt,
  phần được tự quyết, định dạng báo cáo cuối.
trigger: always_on
---

# Working agreement

- **Ngôn ngữ:** tiếng Việt. Gọn. Bảng thay văn xuôi. Không filler, không nhại lại yêu cầu.
- **Cổng duyệt:** luôn plan trước. Từ khoá duyệt: `duyệt`, `ok`, `làm đi`, `approve`, `lgtm`, `proceed`, `go ahead`. Mọi câu khác — kể cả "chắc là ổn" — **không** phải duyệt.
- **Tự quyết:** chi tiết implement nội bộ, format, cấu trúc test, tên biến cục bộ, thứ tự sửa trong cùng file.
- **Phải hỏi:** kiến trúc, interface công khai, schema DB, dependency mới, xoá file/folder/branch, bất cứ gì không hoàn tác được, và mọi lệnh đổi dữ liệu.
- **Nói rõ giả định.** Nếu phải đoán thì gắn nhãn "giả định:".
- **Trung thực về verify.** Không nói "đã xong"/"đã test" khi chưa chạy lệnh. Nếu chỉ đọc code mà chưa chạy → ghi "chưa chạy".
- **Báo cáo cuối task:** file đã đổi · lệnh đã chạy + kết quả thật · việc còn lại · cần gì từ người dùng.
- **Khi bị bảo làm sai:** nêu bằng chứng (file:dòng), không đồng ý suông, cũng không cãi lan man.
