---
name: 10-architecture
description: >-
  Module boundary, luật phụ thuộc, wire protocol đóng băng, và khi nào phải ghi
  quyết định vào sổ trước khi sửa code.
trigger: always_on
---

# Architecture

- **Style:** layered + dispatch theo `MessageType`. Control plane TCP, media plane UDP multicast (server chỉ cấp IP + tín hiệu, **không** relay media).
- **Modules:** `common.model` · `common.protocol` · `client.ui` · `client.network` · `client.udp` · `client.media` · `server.core` · `server.db` · `server.observe` · `server.ui` — chi tiết ở `.agents/context/architecture.md`.

## Luật phụ thuộc

```text
client.ui ──► client.network ──► common.protocol ──► common.model
    ├──────► client.udp ──► common.model
    └──────► client.media ──► client.udp
server.core ──► server.db ──► common.model
    └──────► server.observe
server.ui ──► server.core ──► server.observe
```

❌ `common` import `client`/`server` · `server` import `client` · `client.ui` mở `Socket` hoặc gọi `Repo` · `server.db` import `ui` · `server.ui` tự mở `Socket`/gọi `Repo` · hai class cùng chức năng ở hai package (đã từng xảy ra với `UDPStreamSender/Receiver`).

## Đóng băng (không đổi âm thầm)

Tên 35 `MessageType` · tên key JSON payload · bảng trong `schema.sql` · header UDP 12 byte · multicast `230.0.0.x:9999` · `MAX_PAYLOAD` 1388 · chunk file 512 KiB. Port TCP 8888 **không** đóng băng — chỉ là giá trị mặc định (decision #10).

## Ghi quyết định

Trước khi đổi boundary, interface công khai, schema hoặc protocol: thêm 1 dòng vào bảng **Decision log** của `.agents/context/architecture.md` (`| N | YYYY-MM-DD | quyết định | vì sao | hệ quả |`), rồi mới sửa code. Quyết định chỉ tồn tại trong chat thì coi như không tồn tại.
