---
name: 20-code-standards
description: >-
  Quy ước Java/JavaFX của LANCord: đơn giản trên hết, không lạm dụng lambda, xử lý
  lỗi, thread, charset, đặt tên, dependency.
trigger: model_decision
---

# Code standards

## Nguyên tắc số 1: dễ hiểu hơn thông minh

Chủ dự án đọc lại code sau nhiều ngày. Ưu tiên vòng `for` thường, `if` rõ ràng, tên biến tự giải thích.

- ❌ `list.stream().filter(x -> ...).map(...).collect(...)` dài hơn 1 bước
- ❌ lambda lồng trong lambda
- ❌ method reference dây chuyền khó đọc
- ✅ lambda **chỉ** cho event handler 1 dòng (`e -> handleX()`, `Platform.runLater(() -> ui())`)
- ✅ method ≤ ~50 dòng; class ≤ ~500 dòng (trừ khi có lý do ghi trong comment)

## Đặt tên & cấu trúc

- Class `PascalCase`, method/biến `camelCase`, hằng `UPPER_SNAKE_CASE`.
- Tên theo nghiệp vụ: `openDmConversation`, không phải `doThing2`.
- Một class một trách nhiệm. Feature mới **không** được nhồi thêm vào `MainController` — tạo controller/service riêng.
- Comment tiếng Việt ở chỗ có logic mạng, thread, hoặc mã hoá khung hình.

## Hằng số

- Không rải số ma thuật. Port, multicast port, group id, giới hạn file, thư mục download phải là hằng có tên (gom vào class hằng số dùng chung khi có ≥2 nơi dùng).
- `schema.sql` là nguồn duy nhất cho cấu trúc bảng.

## Xử lý lỗi

- ❌ `catch (Exception e) {}` — cấm tuyệt đối.
- ✅ Bắt ở boundary, log kèm ngữ cảnh (`messageType`, username, file), rồi gửi `ERROR` có nội dung cho client.
- Không `e.printStackTrace()` trong code chạy thật; nếu cần log thì dùng `System.err` có tiền tố hoặc logger.
- Lỗi tới người dùng phải hiện trên UI, không chỉ nằm trong console.

## Thread & JavaFX

- Mọi cập nhật node JavaFX **phải** trong `Platform.runLater`.
- I/O file, `ImageIO.read`, decode media **không** được chạy trên FX thread → dùng `Task`/thread riêng, xong mới `runLater`.
- Thread nền phải có tên + `setDaemon(true)` và có đường dừng tường minh; đóng tài nguyên trong `finally`.
- Socket đọc/ghi: khai báo charset `UTF-8` tường minh, không dựa vào charset mặc định của máy.

## Dependency

- Chỉ thêm khi có duyệt; thêm xong phải cập nhật `module-info.java` (`requires`).
- Ưu tiên JDK + thư viện đã có. Không thêm thư viện chỉ để làm 1 việc 5 dòng.

## Verify

`.\mvnw.cmd clean package` phải `BUILD SUCCESS` và không sinh warning mới.
