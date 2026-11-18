# Verify — <tên feature>

> Copy thành `specs/NNN-<slug>/verify.md`. Điền **bằng kết quả thật**, không điền sau khi đã "chắc là chạy được".

- **Ngày:** <YYYY-MM-DD>
- **Commit:** <sha ngắn>
- **Người chạy:** <tên>

## Build

```text
$ .\mvnw.cmd clean package
<dán 3 dòng cuối output>
```

Kết quả: <BUILD SUCCESS / FAIL>

## Kịch bản đã chạy

| # | Kịch bản | Kỳ vọng | Thực tế | Đạt |
|---|---|---|---|---|
| 1 | <...> | <...> | <...> | ✅/❌ |
| 2 | <...> | <...> | <...> | ✅/❌ |

## Chưa kiểm được

- <ví dụ: 2 máy LAN thật — chưa có máy thứ 2; cần trước demo>

## Ghi chú / lỗi phát hiện thêm

- <...>
