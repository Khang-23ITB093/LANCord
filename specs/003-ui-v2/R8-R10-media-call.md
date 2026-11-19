# R8–R10 — Media inline trong chat + Call UI (kế hoạch đã duyệt, CHƯA làm)

- **Ngày duyệt:** 2026-11-18 · **Trạng thái:** plan approved, **implementation rolled back** (xem `WORKLOG.md` block `23:50`).
- **Bối cảnh:** UI v2 (R1–R7) đã chạy thật: đăng nhập, chat, nhóm, file/ảnh/audio upload, gọi DM, share màn hình, avatar. Còn 3 khoảng trống dưới đây.

## 0. Hiện trạng liên quan (đọc trước khi sửa)

| Thành phần | File | Ghi chú |
|---|---|---|
| Thread chat | `ui/v2/pages/chat/ChatThreadBinder.java` | `appendFileCard()` hiện: ảnh chỉ hiện nếu có file local; audio là card tĩnh; video rơi vào card file “Download” |
| Card media | `ui/v2/components/{ChatImageCard,ChatAudioCard,ChatFileCard}.java` | `ChatAudioCard` **không** có `MediaPlayer`; `ChatImageCard` cố định 220×160 |
| File API | `ui/v2/api/FileApi.java` + `net/NetworkBackend.java` | có `upload/download/listFiles/onFileReceived`; **chưa có** `fetch` (cache theo fileId, single-flight) |
| Gọi điện | `ui/v2/media/MediaEngine.java` | đang tự dựng `Stage` tối giản: 1 `ImageView` + End; **không** dùng `call-window.fxml`, không PiP, không cam/share |
| Gọi đến | `ui/v2/shell/AppShellController.java` | dùng `Alert` (**xấu**); `overlays/incoming-call.fxml` + `IncomingCallOverlay` có sẵn nhưng bị bỏ không dùng |
| Capture | `client/media/{WebcamCaptureThread,ScreenCaptureThread,AudioCaptureThread}.java` | **không** phát frame ra ngoài → không thể hiện PiP self; không có mute |

## 1. R8 — Media inline trong chat

### 1.1 UX spec

**Ảnh**
- Inline trong bubble, giữ tỉ lệ, tối đa **320×240** (min 120×90), radius 12, viền 1px `-zc-divider`.
- Loading: skeleton `#EBEDF0` + spinner nhỏ + “Loading image…”. Lỗi: “Image unavailable” + click để thử lại.
- Hover: scale 1.02 (120ms), cursor hand. Click → viewer nền sáng (Save as… / Open).

**Audio**
- Card cao **56**, rộng 280: nút tròn 36 (play/pause, nền `-zc-blue-soft`, icon `-zc-blue`) + waveform 24 thanh (tĩnh, cao 6–20) + thời lượng `0:12 / 0:34` (11px `-zc-ink-3`).
- Phát: thanh đã phát đổi màu; click waveform → seek. Loading/playing/paused/error.

**Video**
- Khung **320×180**, radius 12, nền `#0B1220`, nút play tròn 48. Bấm play → `MediaView` inline + thanh điều khiển mảnh + nút mở cửa sổ.
- Chỉ **một** video phát tại một thời điểm (phát cái mới → pause cái cũ). Codec lỗi → card file + “Open in player”.

**Chung**
- Người nhận **không bấm Download**: tự tải về `client_downloads/<user>/media/<fileId>_<name>`, **single-flight** cho cùng `fileId`.
- Chỉ file không phải media mới giữ nút Download.

### 1.2 File cần sửa/thêm

| File | Việc |
|---|---|
| `app/FileStore.java` | thêm `mediaDir()`, `safeName()`, `mediaCachePath(fileId, name)` |
| `api/FileApi.java` | thêm `void fetch(FileMetadata, Consumer<Path>, Consumer<String>)` |
| `net/NetworkBackend.java` | implement `fetch` (cache + single-flight `fetchWaiters`); `DownloadJob` thêm `target` để ghi thẳng vào cache media |
| **mới** `components/ImageMessageCard` + FXML | tải + hiện ảnh inline, click mở viewer; decode `new Image(stream, 640, 0, true, true)` |
| **mới** `components/AudioMessageCard` + FXML | `Media`/`MediaPlayer`, play/pause/seek, `dispose()` |
| **mới** `components/VideoMessageCard` + FXML | thumbnail + `MediaView` inline, 1 video/lúc |
| **mới** `media/MediaViewerV2.java` | viewer ảnh/video nền sáng (token Zalo) — **không sửa** `MediaViewer` v1 |
| `pages/chat/ChatThreadBinder.java` | dispatch theo đuôi file; theo dõi `List<Disposable>` player và dispose trong `onDispose()` |

## 2. R9 — Call UI

### 2.1 Cửa sổ gọi 960×600 (thay `call-window.fxml`)

```
┌──────────────────────────────────────────────────────┐
│ avatar24  bob · ● Connected      00:42     [–] [✕]   │ top bar 56, #111827
├──────────────────────────────────────────────────────┤
│              remote ImageView (fill, preserve)       │ nền #030712
│                                  ┌─────────────────┐ │
│                                  │ self PiP 200×130│ │ radius 12, viền 2 #0068FF
│                                  └─────────────────┘ │ cách phải/đáy 20
├──────────────────────────────────────────────────────┤
│   [🎙 Mic]     [📷 Camera]     [🖥 Share]   [✕ End]   │ bar 72, #1F2937
└──────────────────────────────────────────────────────┘
```
- Chưa có frame: avatar 96 + “Calling…” + 3 chấm nhấp nháy; có frame đầu → fade 160ms sang video.
- Toggle: bật = `#18A957` (mic/cam) / `#0068FF` (share); tắt = `#374151` + icon gạch chéo.
- Share: dừng webcam → `ScreenCaptureThread` trên **cùng senderId**; tắt → quay lại webcam.
- End/✕/Esc → `STREAM_STOP` + đóng UDP + stop capture + dispose player.
- Đang gọi mà có cuộc mới → auto reject + toast.

### 2.2 Gọi đến (dùng `incoming-call.fxml`, bỏ `Alert`)

- Scrim `rgba(0,0,0,.45)` phủ `overlayHost`; card trắng **320×360**, radius 16, shadow level 2.
- Avatar 96 + pulse ring (scale 1→1.15, opacity .5→0, 1.2s lặp) + tên 20/700 + “Incoming video call” 14 `-zc-ink-2` + “Ringing…” 11.
- **Decline** outline đỏ `#F5325B` 44 (trái) · **Accept** solid `#18A957` 44 (phải), mỗi nút rộng 120, cách 16.
- Vào: fade + translateY 12→0 (160ms). Esc = decline.

### 2.3 File cần sửa/thêm

| File | Việc |
|---|---|
| `shell/app-shell.fxml` | thêm `StackPane fx:id="overlayHost"` trên `contentHost`, dưới `toastLayer`; mặc định `mouseTransparent=true` |
| `shell/AppShellController.java` | `showOverlay(Node)/hideOverlay()`; thay `Alert` bằng `IncomingCallOverlay`; Esc |
| `overlays/incoming-call.fxml` | restyle theo 2.2 |
| `overlays/call-window.fxml` | viết lại theo 2.1 (`ImageView remoteView`, `selfPip` + `ImageView selfView`, 4 nút, timer) |
| `overlays/CallWindow.java` | API: `setPeer`, `setOnEnd`, `setOnToggleMic/Cam/Share`, `attachRemote/Self`, `setStatus`, `startTimer/stopTimer` |
| `media/MediaEngine.java` | bỏ Stage tự dựng; expose `onRemoteFrame/onSelfFrame`; thêm `toggleMic/toggleCamera/toggleShare`; auto-reject khi đang gọi |
| `client/media/WebcamCaptureThread.java` | **thêm** `setFrameListener(Consumer<BufferedImage>)` (additive) |
| `client/media/ScreenCaptureThread.java` | như trên |
| `client/media/AudioCaptureThread.java` | thêm `setMuted(boolean)` (vẫn đọc line, không gửi) |
| `pages/chat/DmPageController.java` | nút gọi → MediaEngine; mở `CallWindow` qua overlay host |
| `pages/chat/RoomPageController.java` | share/cam dùng `toggleShare/toggleCamera` |

## 3. R10 — Polish

- `theme/components.css`: `.media-image`, `.audio-card`, `.video-card`, `.call-window`, `.call-topbar`, `.call-controls`, `.pip`, `.incoming-call-*`; animation 120–200ms.
- Cập nhật `design-system.md` (component mới), `tasks.md`, `PROGRESS.md`, `WORKLOG.md`.

## 4. Ràng buộc

1. **Không đổi wire protocol** — dùng type sẵn có (`UPLOAD_FILE_*`, `DOWNLOAD_FILE_REQ`, `GET_FILES_IN_CONTEXT`, `CALL_*`, `STREAM_*`).
2. **Không sửa UI v1** (`ui/MainController`, `ui/components/*`, `main.fxml`); chỉ thêm method vào `client/media/*`.
3. `ui.v2` không mở `Socket` trực tiếp; chỉ `MediaEngine` dùng `UDPStreamSender/Receiver`.
4. Callback mạng phải qua `Platform.runLater`; player/capture phải `dispose()/stopCapture()` trong `onDispose()`.
5. Decode ảnh phải có `requestedWidth` (≤640).
6. Controller ≤250 dòng, component ≤150 dòng, không `catch {}` rỗng.

## 5. Verify (DoD)

1. `.\mvnw.cmd clean package` = BUILD SUCCESS, 0 warning mới.
2. `tools\smoke-protocol.ps1` = 14/14 PASS (không hồi quy).
3. `dev/ClientSmokeRunner` = 6/6 PASS.
4. A gửi ảnh → B thấy ảnh tự hiện ≤2s, click mở viewer.
5. A gửi audio → B phát **trong chat**, seek được.
6. A gửi video → B phát **trong chat** (fallback mở cửa sổ nếu codec lỗi).
7. Gọi 2 client: thấy camera đối phương + PiP self; Mic/Cam tắt-bật có tác dụng; End sạch.
8. Share trong call: B thấy màn hình A; tắt → quay lại camera.
9. Gọi đến: overlay đúng thiết kế (không `Alert`); Accept/Decline đúng.
10. Rời route 10 lần: không rò `MediaPlayer`/thread capture.
11. Gọi khi đang gọi: auto-reject + toast.

## 6. Ba câu hỏi chốt (mặc định đã chọn)

| Câu hỏi | Mặc định trong plan |
|---|---|
| Video inline hay mở cửa sổ? | **Inline** + nút mở cửa sổ |
| Chuông gọi đến? | **Không** tiếng, chỉ pulse (tránh thêm asset) |
| Kích thước call window? | **960×600** |

## 7. Trạng thái mã nguồn khi bàn giao

- `R8` đã bị **revert hoàn toàn**: không còn `ImageMessageCard`, `FileApi.fetch`, `fetchWaiters`, `mediaCachePath`.
- Build xanh + smoke xanh đúng baseline R1–R7 (xem `WORKLOG.md` block `2026-11-18T23:50`).
- Mọi thay đổi đều **chưa commit** → dùng `git status` trước khi sửa; đừng `git checkout` mù.
