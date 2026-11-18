# Plan — <tên feature>

> Copy thành `specs/NNN-<slug>/plan.md`, viết **sau** khi spec.md được chốt.

## 1. Hướng kỹ thuật

<3–5 câu: làm thế nào, dựa vào class/hạ tầng nào đã có>

## 2. File sẽ đụng

| File | Việc | Loại |
|---|---|---|
| `<path>` | <mô tả 1 dòng> | create / modify / delete |

## 3. Ảnh hưởng hợp đồng

- Wire protocol (`MessageType`/field JSON): <có/không>
- `schema.sql`: <có/không>
- Module boundary / `module-info.java`: <có/không>
- → Decision log trong `.agents/context/architecture.md`: <đã thêm dòng #N / không cần>

## 4. Rủi ro

| Rủi ro | Xử lý |
|---|---|
| <...> | <...> |

## 5. Cách verify

<Kịch bản cụ thể trong `.agents/rules/60-verify-protocol.md` + lệnh build>

## 6. Thứ tự thực hiện

1. <bước nhỏ nhất chạy được>
2. <...>
