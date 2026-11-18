# Spec — <tên feature>

> Copy file này thành `specs/NNN-<slug>/spec.md` **trước khi** viết code.
> Bắt buộc cho feature đụng wire protocol, DB schema, hoặc luồng đa client.
> Không cần cho việc sửa CSS, đổi icon, thêm 1 dialog đơn giản.

## 1. Vì sao

<1–3 câu: người dùng đang thiếu gì, feature này giải quyết gì>

## 2. Phạm vi

**Trong phạm vi**
- <...>

**Ngoài phạm vi**
- <...>

## 3. Kịch bản chấp nhận (Given/When/Then)

```gherkin
Scenario: <tên>
  Given <trạng thái ban đầu>
  When  <hành động>
  Then  <kết quả quan sát được>
```

## 4. Ảnh hưởng protocol / dữ liệu

- `MessageType` mới hoặc đổi nghĩa: <có/không → liệt kê>
- Field JSON mới: <...>
- Đổi `schema.sql`: <...>
- Vì thế **phải** thêm dòng Decision log vào `.agents/context/architecture.md`: <có/không>

## 5. Câu hỏi mở

- <... hoặc "không có">
