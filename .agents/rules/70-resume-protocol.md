---
name: 70-resume-protocol
description: >-
  Nhật ký từng bước và cách tiếp quản việc dở dang khi phiên trước bị ngắt (mất mạng,
  hết token, crash). Trạng thái phải nằm trên đĩa, không nằm trong chat.
trigger: always_on
---

# Resume protocol

## Bất biến
1. **Trạng thái sống trên đĩa.** Việc đang làm, việc còn lại, lý do hoãn phải nằm trong `WORKLOG.md`.
2. **Git thắng worklog.** Mâu thuẫn thì tin git; file dirty không có trong worklog = chưa rõ, đọc `git diff` trước khi sửa.
3. **Chỉ nối thêm.** Không sửa block của host khác; muốn đính chính thì thêm block mới.
4. **Thứ tự sửa an toàn.** Thêm cái mới trước, xoá cái cũ sau; mỗi lần sửa để lại trạng thái compile được.

## Ghi (write-ahead)
Trước khi bắt đầu một bước, **thêm block** vào cuối `WORKLOG.md`:

```text
## HOST · YYYY-MM-DDTHH:mmTZ · task: slug
status: in-progress | done | broken
doing: mục tiêu 1 dòng
files: file dự kiến sửa
next: 1) ... 2) ...
verify: chưa chạy | compile-only | build-ok | manual + mục đã kiểm
ngoài-repo: none | lệnh SQL/migration đã hoặc cần chạy
```

Xong bước: thêm block mới `status: done` kèm `verify` thật.
Compile đỏ lúc phải dừng: block `status: broken`, ghi rõ **"đang hỏng — đừng build rồi kết luận xong"**.

## Vào phiên (Bước 0)
Đọc block cuối → `git status --short` + `git log --oneline -3` → nếu block cuối khác `done` thì `.\mvnw.cmd -q compile` → in 1 dòng trạng thái rồi làm tiếp.
Chỉ dừng và hỏi khi: block cuối `in-progress` của host khác mới hơn 30 phút, hoặc `broken` không rõ nguyên nhân.

**Nhiều host:** Mỗi block có `host` + thời gian; tiếp quản bằng block `takeover from HOST`. Nối block bằng append — không "đọc cả file rồi ghi lại" (hai host ghi gần nhau sẽ mất cập nhật).


`WORKLOG.md` không thay `PROGRESS.md`: worklog là trạng thái sống (ghi **trước** khi làm), PROGRESS là tóm tắt đã xong (ghi khi đóng bước). Block `done` → tóm 1 dòng vào PROGRESS, giữ ~10 block gần nhất. Worklog chỉ chứa dữ kiện đối chiếu được với git, không chứa mô tả kiến trúc → không "lệch" kiểu charter. Commit theo `.agents/rules/40-git-workflow.md` (chỉ khi được yêu cầu, cấm tự push).
