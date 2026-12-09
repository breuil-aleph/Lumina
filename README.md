# Lumina — Khu Vườn Nguyên Tố (Đồ Án Lập Trình Hướng Đối Tượng - Java)

**Lumina** là tựa game mô phỏng xây dựng & khám phá khu vườn ma thuật 2.5D (góc nhìn Isometric) được phát triển bằng **Java Swing / Java2D** thuần (không sử dụng game engine bên ngoài). Người chơi vào vai Lữ Khách đánh thức 4 hòn đảo nguyên tố (**Lửa**, **Nước**, **Sét**, **Gió**), trồng và nâng cấp cây để thu thập năng lượng, quay vòng quay **Gacha** mở khóa các đảo phong ấn cùng cuốn **Sách Thánh**, từ đó hồi sinh **Cây Thần** tại **Đền Thờ Trung Tâm**.

---

## 1. Luồng Chạy Ứng Dụng (Execution Flow)

Khi khởi động ứng dụng, hệ thống vận hành theo mô hình **Game Loop 60 FPS** kết hợp **State Pattern**:

```text
Main.main()
  └─► JFrame (thanh tiêu đề tùy biến) + GamePanel (800×600, Runnable 60 FPS)
        └─► GameStateManager (quản lý trạng thái hiện hành)
              ├─► IntroState   (Logo Lumina → Logo nhóm & 4 linh vật quay elip → fade out)
              │     └─► MenuState   (New Game / Load Game / Settings / Exit)
              │           ├─► [New Game]  → StoryState (5 cảnh cốt truyện mở đầu / Skip)
              │           │                     └─► PlayState (Màn chơi chính - 5 đảo bay)
              │           └─► [Load Game] → SaveLoadState (MODE_LOAD) → PlayState
              │
              └─► Trong PlayState (tạm dừng & quay lại đúng phiên đang chơi qua resumePlayState):
                    ├─► AvatarState    (Tab Bộ Sưu Tập Avatar & Tab Thống Kê / Nguyên Tố)
                    ├─► GachaState     (Bọc GachaSystem: 4 Banner, tỉ lệ 1% SSR, lịch sử)
                    ├─► SaveLoadState  (MODE_SAVE / MODE_LOAD - 3 khe lưu saves/slot1..3.dat)
                    └─► CutsceneRenderer (Mở khóa đảo mới → Ending hồi sinh Đền Thờ → Victory)
```

### Vòng đời mỗi khung hình (60 FPS)
1. `GamePanel.run()` duy trì chu kỳ `1_000_000_000 / 60` ns, lần lượt gọi `update()` và `repaint()`.
2. `GamePanel.update()` nội suy camera lướt mượt (`smoothPanAndZoomTo`) và gọi `gsm.update()`.
3. Trong `PlayState.update()`: cộng thời gian chơi, tính sản lượng năng lượng từng cây (`PlayerProgress.produceEnergyTick`), cập nhật hiệu ứng vũ trụ / Tinh Hoa Rơi / Fever (`LuminaFeaturesUI`), bong bóng thoại Avatar (`AvatarDialogueBubble`) và kiểm tra kích hoạt cutscene mở đảo (`CutsceneRenderer`).
4. Trong `PlayState.draw()`:
   - **World Space** (áp dụng `scale(zoom)` + `translate(cameraX, cameraY)`): nền vũ trụ → 5 hòn đảo theo 5 tầng chiều sâu (Nền đảo → Vật thể dưới → Hào quang tiến độ → Cây trồng → Lớp phủ & Sương mù phong ấn) → Tinh Hoa Rơi & chữ `+NL`.
   - **Screen Space** (tọa độ cố định 800×600): Cutscene toàn màn hình (nếu có) hoặc Popup ô đất (`TileActionPopup`) → HUD tài nguyên/nút (`PlayHUD`) → Thanh Fever & nút dịch chuyển nhanh (`LuminaFeaturesUI`) → Bong bóng thoại (`AvatarDialogueBubble`) → Hộp thoại Settings (`SettingsModal`).

---

## 2. Cấu Trúc Thư Mục Mã Nguồn (`src/`) & Tài Nguyên (`res/`)

### 2.1. Kiến trúc 8 Package trong `src/` (40 lớp Java)

```text
src/
├── core/                         # Lõi ứng dụng, vòng lặp game & hằng số đường dẫn
│   ├── Main.java                 # Điểm khởi chạy, JFrame không viền & thanh tiêu đề tùy biến
│   ├── GamePanel.java            # Vòng lặp 60 FPS, camera pan/zoom/glide & chuyển đổi tọa độ
│   └── AssetPaths.java           # Quản lý tập trung toàn bộ đường dẫn tài nguyên trong res/
│
├── util/                         # Tiện ích nền tảng dùng chung (không phụ thuộc tầng trên)
│   └── ImageLoader.java          # Nạp ảnh, cache RAM (imageCache/trimmedCache) & cắt viền trong suốt
│
├── audio/                        # Hệ thống âm thanh
│   └── SoundManager.java         # Phát BGM, âm thanh lá gió (Ambient), cache Clip cho SFX
│
├── data/                         # Mô hình dữ liệu, Enum & Lưu/Tải an toàn
│   ├── ElementType.java          # Enum 4 nguyên tố (ID, tên, tên đảo, thư mục, bảng màu)
│   ├── AvatarType.java           # Enum 6 nhân vật (mô tả, điều kiện mở khóa, nội tại cộng NL)
│   ├── PlayerProgress.java       # Trạng thái tiến trình người chơi & tính sản lượng năng lượng
│   ├── PlayerStats.java          # Thống kê tích lũy (thời gian chơi, cây, NL, lượt Gacha)
│   ├── SaveData.java             # DTO tuần tự hóa (Serializable) kèm readResolve() tương thích ngược
│   └── SaveManager.java          # Lưu/Tải file saves/slotX.dat an toàn bằng atomic temp + replace
│
├── entity/                       # Thực thể trong màn chơi
│   └── Plant.java                # Cây nguyên tố (Lv.1–3, nâng cấp, VFX nổ cấp, đom đóm, popup +NL)
│
├── map/                          # Hệ thống 5 hòn đảo & toán học bản đồ Isometric
│   ├── MapGeometry.java          # Bố cục ngũ giác 5 đảo, chiếu xuôi/ngược Isometric 2:1 & vẽ ô đất
│   ├── MapArea.java              # Lớp trừu tượng đảo bay (Template Method cho mốc 5/10/15 cây)
│   ├── TempleArea.java           # Đảo 0 - Đền Thờ Trung Tâm (cross-fade 5 bước Ending)
│   ├── FireArea.java             # Đảo 1 - Hỏa Tinh Đảo (dung nham, khói, thiên thạch, tàn tro)
│   ├── WaterArea.java            # Đảo 2 - Băng Tuyết Đảo (đóng gói WinterEffectsManager: tuyết, tuần lộc)
│   ├── ThunderArea.java          # Đảo 3 - Lôi Đình Đảo (cổng sấm sét, hồ, 3 kênh sét, Lôi Cầu overlay)
│   └── WindArea.java             # Đảo 4 - Phong Vân Đảo (dải lụa gió, tinh linh gió, 200 lá ngọc)
│
├── state/                        # Thuần khiết State Pattern (quản lý & 7 màn hình)
│   ├── GameState.java            # Lớp trừu tượng chuẩn hóa vòng đời mỗi màn hình
│   ├── GameStateManager.java     # Điều phối chuyển trạng thái & khôi phục PlayState
│   ├── IntroState.java           # Màn hình mở đầu 3 pha (Logo game → Logo nhóm → Fade out)
│   ├── MenuState.java            # Menu chính (New Game, Load Game, Settings, Exit)
│   ├── StoryState.java           # Cốt truyện mở đầu 5 cảnh + 6 thoại
│   ├── PlayState.java            # Màn chơi chính (điều phối toàn bộ gameplay)
│   ├── AvatarState.java          # Hộp thoại Hồ sơ gồm 2 tab (Avatar & Thống kê)
│   ├── GachaState.java           # Wrapper State mở ui.GachaSystem đè trên nền PlayState
│   └── SaveLoadState.java        # Màn hình Lưu/Tải 3 slot hiển thị preview tiến trình
│
└── ui/                           # Toàn bộ thành phần giao diện, HUD, modal & hệ thống tương tác
    ├── LuminaTheme.java          # Design System (bảng màu, font, căn chữ, word-wrap, khung vàng)
    ├── PlayHUD.java              # HUD tài nguyên 4 nguyên tố & nút Avatar/Gacha/Settings/Sách Phép
    ├── TileActionPopup.java      # Popup tương tác trên ô đất (Trồng / Nâng cấp / Đào cây)
    ├── LuminaFeaturesUI.java     # Nền vũ trụ, Spirit Orb, Fever x2, mốc 5/10/15 cây & nút Nav 5 đảo
    ├── CutsceneRenderer.java     # Cutscene mở đảo mới, Ending hồi sinh & màn hình Victory
    ├── IslandFogRenderer.java    # Sương mù phong ấn & vòng ma pháp trên đảo chưa mở khóa
    ├── SettingsModal.java        # Hộp thoại Cài đặt trong màn chơi
    ├── GachaSystem.java          # Giao diện & nghiệp vụ Gacha 4 Banner, bảng tỉ lệ CUT/DROP, nổ SSR
    ├── AvatarCollectionTab.java  # Tab Bộ Sưu Tập Avatar (xem, mở khóa, trang bị)
    ├── PlayerStatsTab.java       # Tab Thống Kê & thanh tiến độ 4 nguyên tố
    ├── AvatarDialogueBubble.java # Bong bóng thoại tự động hiện khi người chơi nhàn rỗi
    └── AvatarDialogues.java      # Kho câu thoại đặc trưng của 6 nhân vật
```

### 2.2. Tổ chức thư mục tài nguyên (`res/`)

```text
res/
├── audio/
│   ├── bgm/             # Nhạc nền menu, màn chơi và âm thanh lá gió (amb_leaves.wav)
│   └── sfx/             # Hiệu ứng bấm nút, nổ lớn (boom) và quay Gacha
├── avatars/             # Ảnh toàn thân (<id>.png) & chibi (<id>_chibi.png) của 6 Avatar
├── maps/
│   ├── temple/          # Ảnh nền Đền Thờ và 5 giai đoạn hồi sinh (temple_end1..5.png)
│   ├── fire/            # Ảnh Đảo Lửa (tươi & hoang) và cây 3 cấp (plant_lv1..3.png)
│   ├── water/           # Ảnh Đảo Nước, cây 3 cấp, bông tuyết và sprite tuần lộc
│   ├── thunder/         # Ảnh Đảo Sét, cây 3 cấp, cổng sấm sét (gate) & Lôi Cầu (center_orb)
│   └── wind/            # Ảnh Đảo Gió, cây 3 cấp & lõi Zephyr (zephyr_core)
├── scenes/
│   ├── intro/           # GIF nền động, logo game, logo nhóm và 4 linh vật bay
│   ├── story/           # 5 cảnh mở đầu, 4 cảnh mở khóa đảo, hộp thoại & ảnh chiến thắng
│   └── ending/          # 5 ảnh nền thế giới cho chuỗi Ending hồi sinh (end1..5.png)
└── ui/
    ├── common/          # Icon ứng dụng, nền vũ trụ, hành tinh, sao băng & bộ nút chung
    ├── menu/            # Nền và bộ nút riêng cho Menu chính
    ├── hud/             # Khung tài nguyên, khung Avatar & các nút HUD/Popup ô đất
    ├── gacha/           # Banner, thanh chọn, nút x1/x10, hạt giống, sách phép & bảng chi tiết
    ├── avatar_menu/     # Khung popup, thẻ nhân vật, sân khấu, thẻ thống kê & nút trang bị
    ├── saveload/        # Nền, tiêu đề Save/Load và thẻ slot có dữ liệu / trống
    └── features/        # 6 mức thanh Fever, popup Fever 10, hướng dẫn, Orb & 5 nút Nav đảo
```

---

## 3. Phân Tích Các Nguyên Lý OOP & Thiết Kế Áp Dụng

| Nguyên lý | Cách áp dụng trong Lumina | Dẫn chứng Class / Phương thức cụ thể |
| :--- | :--- | :--- |
| **Encapsulation** *(Đóng gói)* | Ẩn toàn bộ dữ liệu trạng thái dưới phạm vi `private`, chỉ cho phép thay đổi qua phương thức có kiểm tra hợp lệ (chống số âm, `NaN`, vượt biên mảng, phòng vệ `clone()` khi trả mảng). | `PlayerProgress` (`addEnergy`, `consumeEnergy`, `consumeSeeds`, `normalizeAvatarData`); `SaveData` (`getSeeds().clone()`, `readResolve()`); `Plant` (`upgrade`, `setLevelDirect`); `GamePanel` (`setZoom`, `clampCamera`). |
| **Abstraction** *(Trừu tượng hóa)* | Định nghĩa hợp đồng chung cho các màn hình game và các khu vực bản đồ mà không ràng buộc chi tiết triển khai cụ thể của từng lớp con. | `GameState` (`init`, `update`, `draw`, `mousePressed`, `mouseMoved`); `MapArea` (`loadImages`, `drawTiles`, `drawObjects`). |
| **Inheritance** *(Kế thừa)* | Tái sử dụng thuộc tính dùng chung (`gsm`, `islandId`, `isUnlocked`) và khung dựng tầng đảo theo mốc 5/10/15 cây từ lớp cha cho mọi màn hình và mọi hòn đảo. | `IntroState`, `MenuState`, `StoryState`, `PlayState`, `AvatarState`, `GachaState`, `SaveLoadState` kế thừa `GameState`; `TempleArea`, `FireArea`, `WaterArea`, `ThunderArea`, `WindArea` kế thừa `MapArea`; `GamePanel` kế thừa `JPanel`. |
| **Polymorphism** *(Đa hình)* | `GameStateManager` gọi thống nhất `currentState.update()/draw()/mousePressed()` bất kể màn hình nào đang mở; `PlayState` duyệt mảng `MapArea[]` để gọi `drawBaseLayer`, `drawStageLayer`, `isPlantable` cho từng đảo khác nhau. | `GameStateManager.update()` / `draw()`; `PlayState.drawFiveFloatingIslands()` duyệt `islandAreas[1..4]`; `ThunderArea` & `WindArea` ghi đè `drawOverlay()`, `FireArea` ghi đè `getBarrenDrawHeight()`, `WindArea` ghi đè `getTileRenderScale()`. |
| **Single Responsibility (SRP)** *(Đơn trách nhiệm)* | Mỗi lớp chỉ gánh đúng một nhóm nghiệp vụ rõ ràng thay vì dồn toàn bộ vào một "God Class" `PlayState`. | Tách `PlayState` thành: `PlayerProgress` (dữ liệu), `PlayHUD` (HUD), `TileActionPopup` (popup ô đất), `SettingsModal` (cài đặt), `IslandFogRenderer` (sương mù khóa đảo), `CutsceneRenderer` (cutscene), `LuminaFeaturesUI` (vũ trụ/Fever/Orb), `SaveManager` (đọc/ghi file). |
| **DRY** *(Don't Repeat Yourself)* | Tập trung hóa đường dẫn tài nguyên, bảng màu/font chữ/hàm ngắt dòng, bộ nhớ đệm ảnh và phép chiếu Isometric để loại bỏ mã nguồn trùng lặp. | `AssetPaths` (toàn bộ đường dẫn `res/`); `LuminaTheme` (`drawCenteredText`, `drawWrappedTextPlain`, `drawImageFit`, `drawShadowedText`); `ImageLoader` (`imageCache`, `trimmedCache`); `MapGeometry` (`getIslandIsoX/Y`, `findTileAtWorld`). |
| **Enum giàu hành vi** | Dùng Enum thay cho hằng số `int`/`String` rời rạc, gom cả metadata lẫn logic nghiệp vụ vào một chỗ duy nhất (Single Source of Truth). | `ElementType` (id, tên nguyên tố, tên đảo, thư mục, `getPrimaryColorById`, `getPlantImagePath`); `AvatarType` (`getEnergyMultiplierForElement`, `autoCollectsOrbs`, `UnlockType`); `SettingsModal.Action`. |

---

## 4. Hướng Dẫn Biên Dịch & Chạy Game

Yêu cầu: **JDK 17+** (khuyến nghị JDK 21/25, có sử dụng cú pháp `switch` expression chuẩn Java hiện đại).

```bash
# 1. Biên dịch toàn bộ mã nguồn vào thư mục bin/
javac -encoding UTF-8 -d bin src/util/*.java src/audio/*.java src/core/*.java src/data/*.java src/entity/*.java src/map/*.java src/state/*.java src/ui/*.java

# 2. Chạy game từ thư mục gốc dự án (để đường dẫn tương đối res/ và saves/ hoạt động chính xác)
java -cp bin core.Main
```

---


