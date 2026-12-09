## Chặng 1: Khởi Chạy Ứng Dụng & Mở Cửa Sổ Game

- **File cần mở:** `src/core/Main.java`, `src/core/AssetPaths.java`, `src/util/ImageLoader.java`
- **Hàm cần chỉ:** `Main.main(String[] args)`
- **Ý chính để giảng (3–4 ý):**
  1. `Main.main()` đẩy việc dựng cửa sổ lên luồng **EDT** (`SwingUtilities.invokeLater`) để giao diện Swing chạy an toàn, không bị treo.
  2. Game tắt khung Windows mặc định (`setUndecorated(true)`) để tự vẽ thanh tiêu đề riêng có icon đa độ phân giải (16px → 256px), hỗ trợ kéo thả cửa sổ và 2 nút Thu nhỏ / Đóng.
  3. Toàn bộ phần vỏ cửa sổ nằm ở `Main`, còn phần ruột game nằm gọn trong `GamePanel` (nguyên lý **Đơn trách nhiệm - SRP**).
  4. Dòng cuối cùng gọi `gamePanel.startGameThread()` để bật "động cơ" 60 FPS; mọi đường dẫn ảnh/nhạc đều được quản lý tập trung tại `AssetPaths` (nguyên lý **DRY**).

---

## Chặng 2: Trái Tim 60 FPS & Hệ Thống Camera 2.5D

- **File cần mở:** `src/core/GamePanel.java`, `src/audio/SoundManager.java`
- **Hàm cần chỉ:** `GamePanel.run()`, `GamePanel.update()`, `GamePanel.setupMouseListeners()`, `GamePanel.screenToWorldX/Y()`
- **Ý chính để giảng:**
  1. `GamePanel` kế thừa `JPanel` và triển khai `Runnable` để chạy vòng lặp game trên luồng riêng: mỗi khung hình chiếm `1 / 60` giây (~16.67 ms), lần lượt chạy `update()` → `repaint()` → `Thread.sleep(remainingTime)`.
  2. **Camera thông minh:** Kéo chuột quá 5px sẽ dịch camera (`cameraX`, `cameraY`) chứ không kích hoạt click; lăn chuột phóng to/thu nhỏ giữ cố định đúng điểm bản đồ ngay dưới mũi tên chuột (**zoom-to-cursor**); `clampCamera()` kẹp khung hình không cho lộ vùng đen ngoài rìa.
  3. **Chuyển đổi tọa độ Screen ↔ World:** Khi vẽ, thế giới được phóng to & dịch bằng `(world + camera) * zoom`, nên khi người chơi click chuột phải đảo ngược `(screen / zoom) - camera` để tìm đúng điểm trong thế giới 13.000×10.000 px.
  4. `SoundManager` đóng vai trò **Facade** bọc API âm thanh Java, tự động lưu đệm (cache) `Clip` SFX trong `ConcurrentHashMap` để bấm nút/trồng cây phát tiếng tức thì không bị lag.

---

## Chặng 3: Bộ Điều Phối Màn Hình (State Pattern) — Intro → Menu → Story

- **File cần mở:** `src/state/GameState.java`, `src/state/GameStateManager.java`, `src/state/IntroState.java`, `src/state/MenuState.java`, `src/state/StoryState.java`
- **Hàm cần chỉ:** `GameStateManager.setState()`, `startNewGameDirectly()`, `startPlay()`, `resumePlayState()`, `IntroState.update()`
- **Ý chính để giảng:**
  1. Mọi màn hình trong game đều kế thừa lớp trừu tượng `GameState` với đúng 5 hàm chuẩn (`init`, `update`, `draw`, `mousePressed`, `mouseMoved`).
  2. `GameStateManager` chỉ giữ 1 biến `currentState` kiểu lớp cha `GameState`. Nhờ **Đa hình (Polymorphism)**, `GamePanel` cứ gọi `gsm.update()` / `gsm.draw()` là tự động chạy đúng màn hình đang mở mà không cần `if-else`.
  3. Luồng người chơi mới đi lần lượt: `IntroState` (3 pha: Logo game → Logo nhóm + 4 linh vật bay elip → mờ dần) → `MenuState` (New Game / Load / Settings / Exit) → `StoryState` (5 cảnh mở đầu + nút Skip) → `PlayState`.
  4. Khi mở màn hình phụ (`AvatarState`, `GachaState`, `SaveLoadState`) từ lúc đang chơi, `GameStateManager` truyền đối tượng `PlayState` hiện tại sang và dùng `resumePlayState()` khi đóng — nhờ đó không mất vị trí camera hay tiến trình đang chơi.

---

## Chặng 4: Vào Màn Chơi Chính `PlayState` & 5 Hòn Đảo Isometric Đa Hình

- **File cần mở:** `src/state/PlayState.java`, `src/map/MapGeometry.java`, `src/map/MapArea.java`, `src/map/ThunderArea.java`, `src/map/WaterArea.java`
- **Hàm cần chỉ:** `PlayState.update()`, `PlayState.draw()`, `PlayState.drawFiveFloatingIslands()`, `MapGeometry.getIslandIsoX/Y()`, `MapGeometry.findTileAtWorld()`, `MapArea.drawBaseLayer()`, `MapArea.drawStageLayer()`
- **Ý chính để giảng:**
  1. `PlayState` là "nhạc trưởng" áp dụng **Composition + SRP**: giao việc chuyên sâu cho 8 module (`PlayerProgress`, `PlayHUD`, `TileActionPopup`, `SettingsModal`, `IslandFogRenderer`, `LuminaFeaturesUI`, `CutsceneRenderer`, `AvatarDialogueBubble`).
  2. Trong `PlayState.draw()`, trước khi vẽ bản đồ sẽ lưu `AffineTransform` gốc để áp dụng Zoom/Camera (**World Space**), sau đó `setTransform(originalTransform)` để vẽ HUD cố định trên 800×600 (**Screen Space**).
  3. **Đa hình & Template Method trên bản đồ:** 5 hòn đảo (`TempleArea`, `FireArea`, `WaterArea` đóng gói nội bộ `WinterEffectsManager`, `ThunderArea`, `WindArea`) kế thừa `MapArea`. Lớp cha chuẩn hóa mốc 5/10/15 cây (`drawBaseLayer`, `drawStageLayer`), còn `PlayState` chỉ duyệt 1 vòng `for` trên `MapArea[]` qua 5 tầng chiều sâu (Nền → Vật thể dưới → Hào quang → Cây → Lớp phủ & Sương mù).
  4. **Toán học Isometric trong `MapGeometry`:** 4 đảo được đặt quanh Đền Thờ theo góc ngũ giác (Y nhân `0.5` để ép phối cảnh 2:1); từng ô lưới chiếu xuôi bằng `offsetC - offsetR` (X) và `offsetC + offsetR` (Y), đồng thời chiếu ngược bằng `findTileAtWorld()` khi người chơi click chọn ô đất; còn việc nạp/cache ảnh đã được tách gọn sang `util.ImageLoader`.

---

## Chặng 5: Tương Tác Gameplay — Trồng Cây, Fever, Gacha & Avatar

- **File cần mở:** `src/data/ElementType.java`, `src/data/AvatarType.java`, `src/data/PlayerProgress.java`, `src/entity/Plant.java`, `src/ui/TileActionPopup.java`, `src/ui/LuminaFeaturesUI.java`, `src/ui/GachaSystem.java`
- **Hàm cần chỉ:** `PlayState.mousePressed()`, `TileActionPopup.handleClick()`, `Plant.draw()`, `PlayerProgress.produceEnergyTick()`, `GachaSystem.doRoll()`, `GachaSystem.rollOnce()`, `LuminaFeaturesUI.addFeverCharge()`
- **Ý chính để giảng:**
  1. **Thứ tự ưu tiên click chuột (`PlayState.mousePressed`):** Chặn từ lớp trên cùng xuống dưới cùng: `[Bước 1]` Cutscene → `[Bước 2]` SettingsModal → `[Bước 3]` Thanh Fever / Nav đảo / Popup ô đất → `[Bước 4]` 4 nút HUD → `[Bước 5–6]` Đổi Screen→World để nhặt Spirit Orb hoặc chọn ô Isometric.
  2. **Trồng cây & sinh năng lượng:** `TileActionPopup` trừ hạt giống/năng lượng an toàn qua `PlayerProgress` (đóng gói `private`), tạo/nâng cấp `Plant` (Lv.1→3). Mỗi frame 1/60s, `produceEnergyTick()` nhân đồng thời: `Sản lượng gốc × Mốc đảo (10/15 cây) × Nội tại Avatar × Fever (x2 trong 30s)`.
  3. **Cơ chế Gacha (`CUT` / `DROP`):** `GachaSystem.rollOnce()` sinh số ngẫu nhiên `0..99` đối chiếu ngưỡng tích lũy (ví dụ Banner 1 `{50, 99, 100}`: `0..49` = 50% hụt, `50..98` = 49% hạt Lửa, `99` = 1% hạt Nước mở Đảo 2 + nổ pháo hoa SSR; Banner 4 có 1% rơi Sách Phép để kích hoạt Ending ở `CutsceneRenderer`).
  4. **Single Source of Truth với Enum:** Toàn bộ 4 nguyên tố (`FIRE`, `WATER`, `THUNDER`, `WIND`) nằm tại `ElementType` và 6 nhân vật nằm tại `AvatarType`, giúp `PlayHUD`, `LuminaFeaturesUI`, `GachaSystem`, `AvatarCollectionTab` và `SaveLoadState` luôn đồng nhất màu sắc, tên gọi và nội tại.

---

## Chặng 6: Lưu & Tải Game An Toàn (Atomic Save & Backward Compatibility)

- **File cần mở:** `src/state/SaveLoadState.java`, `src/data/PlayerProgress.java`, `src/data/SaveData.java`, `src/data/SaveManager.java`
- **Hàm cần chỉ:** `SaveLoadState.mousePressed()`, `PlayerProgress.exportSaveData()`, `PlayerProgress.importSaveData()`, `SaveManager.save()`, `SaveManager.load()`, `SaveData.readResolve()`
- **Ý chính để giảng:**
  1. **Tách dữ liệu khỏi đồ họa:** Không serialize trực tiếp mảng `Plant[][][]` vì `Plant` chứa `BufferedImage` không ghi thành file nhị phân được. `PlayerProgress.exportSaveData()` rút gọn thành 2 mảng số nguyên `plantElement[][][]` và `plantLevel[][][]` bỏ vào `SaveData`; khi tải lại, `importSaveData()` dựng lại từng đối tượng `Plant` và gọi `setLevelDirect()`.
  2. **Ghi file nguyên tử (Atomic Save) trong `SaveManager.save()`:** Ghi `SaveData` ra tệp tạm `.tmp` trước, khi ghi xong 100% mới gọi `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)` đổi thành `slotX.dat` — bảo vệ file save gốc không bao giờ bị hỏng dù tắt máy đột ngột giữa lúc lưu.
  3. **Phòng vệ & tương thích ngược trong `SaveData`:** Mọi getter/setter mảng đều dùng `.clone()` chống sửa lậu dữ liệu gốc, và `readResolve()` tự khởi tạo giá trị mặc định cho các trường bị `null` nếu đọc file save từ phiên bản cũ.
  4. `SaveLoadState` tái sử dụng cùng 1 giao diện cho cả `MODE_SAVE` lẫn `MODE_LOAD` với 3 khe lưu hiển thị ảnh chibi Avatar, thời gian lưu, số đảo đã mở và tài nguyên 4 hệ.
